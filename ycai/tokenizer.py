"""A deterministic UTF-8 byte tokenizer owned by YCAI."""
from __future__ import annotations
import json
PAD_ID, BOS_ID, EOS_ID, UNK_ID = 256, 257, 258, 259
VOCAB_SIZE = 260

class ByteTokenizer:
    vocab_size = VOCAB_SIZE
    pad_id, bos_id, eos_id, unk_id = PAD_ID, BOS_ID, EOS_ID, UNK_ID
    def encode(self, text: str, add_bos: bool = False, add_eos: bool = False) -> list[int]:
        ids = list(text.encode("utf-8"))
        if add_bos: ids.insert(0, BOS_ID)
        if add_eos: ids.append(EOS_ID)
        return ids
    def decode(self, ids, skip_special: bool = True) -> str:
        data = bytearray()
        for token_id in ids:
            token_id = int(token_id)
            if 0 <= token_id <= 255: data.append(token_id)
            elif not skip_special: data.extend(f"<{token_id}> ".encode("ascii"))
        return data.decode("utf-8", errors="replace")
    def save(self, path: str) -> None:
        with open(path, "w", encoding="utf-8") as file:
            json.dump({"type":"utf8-byte","vocab_size":VOCAB_SIZE,
                       "special_tokens":{"pad":PAD_ID,"bos":BOS_ID,"eos":EOS_ID,"unk":UNK_ID}}, file, indent=2)
    @classmethod
    def load(cls, path: str) -> "ByteTokenizer":
        with open(path, "r", encoding="utf-8") as file: metadata = json.load(file)
        if metadata.get("type") != "utf8-byte" or metadata.get("vocab_size") != VOCAB_SIZE:
            raise ValueError("Unsupported YCAI tokenizer format")
        return cls()
