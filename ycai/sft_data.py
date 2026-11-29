"""Validated instruction/response JSONL dataset utilities for YCAI."""
from __future__ import annotations
import json
from pathlib import Path
import torch
from torch.utils.data import Dataset
from .tokenizer import ByteTokenizer

class SFTDataset(Dataset):
    """Each JSONL row: {"instruction": "...", "response": "..."}."""
    def __init__(self, path: str, max_seq_len: int, tokenizer=None):
        self.path = Path(path)
        self.max_seq_len = max_seq_len
        self.tokenizer = tokenizer or ByteTokenizer()
        if max_seq_len < 8:
            raise ValueError("max_seq_len must be at least 8")
        if not self.path.is_file():
            raise FileNotFoundError(f"SFT dataset not found: {self.path}")
        self.examples = []
        for line_no, line in enumerate(self.path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            try:
                row = json.loads(line)
            except json.JSONDecodeError as exc:
                raise ValueError(f"Invalid JSON on line {line_no}") from exc
            instruction, response = row.get("instruction"), row.get("response")
            if not isinstance(instruction, str) or not instruction.strip():
                raise ValueError(f"Line {line_no}: instruction must be a non-empty string")
            if not isinstance(response, str) or not response.strip():
                raise ValueError(f"Line {line_no}: response must be a non-empty string")
            prompt_ids = self.tokenizer.encode("Пользователь: " + instruction.strip() + "\nYCAI: ")
            answer = self.tokenizer.encode(response.strip(), add_eos=True)
            # Always preserve BOS so the first response byte remains a supervised target.
            if len(answer) >= max_seq_len:
                answer = answer[:max_seq_len - 2] + [self.tokenizer.eos_id]
                prefix = [self.tokenizer.bos_id]
            else:
                room = max_seq_len - len(answer)
                tail_count = max(0, room - 1)
                prefix = [self.tokenizer.bos_id] + (prompt_ids[-tail_count:] if tail_count else [])
            ids = prefix + answer
            labels = [-100] * len(prefix) + answer
            self.examples.append((ids, labels))
        if not self.examples:
            raise ValueError("SFT dataset contains no examples")

    def __len__(self):
        return len(self.examples)

    def __getitem__(self, index):
        ids, labels = self.examples[index]
        return torch.tensor(ids, dtype=torch.long), torch.tensor(labels, dtype=torch.long)

def collate_sft(batch, pad_id=256):
    width = max(len(ids) for ids, _ in batch)
    inputs = torch.full((len(batch), width), pad_id, dtype=torch.long)
    labels = torch.full((len(batch), width), -100, dtype=torch.long)
    for i, (ids, target) in enumerate(batch):
        inputs[i, :len(ids)] = ids
        labels[i, :len(target)] = target
    return inputs, labels
