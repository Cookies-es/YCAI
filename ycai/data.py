"""Text loading and next-token batches for YCAI training."""
from pathlib import Path
import torch
from .tokenizer import ByteTokenizer

def load_token_ids(path, tokenizer=None):
    path = Path(path)
    if not path.exists(): raise FileNotFoundError(f"Training text not found: {path}")
    text = path.read_text(encoding="utf-8")
    if not text.strip(): raise ValueError(f"Training text is empty: {path}")
    return torch.tensor((tokenizer or ByteTokenizer()).encode(text, add_bos=True, add_eos=True), dtype=torch.long)

def get_batch(tokens, batch_size, seq_len, device):
    if tokens.numel() <= seq_len: raise ValueError(f"Need more than {seq_len} tokens; dataset has {tokens.numel()}")
    starts = torch.randint(0, tokens.numel()-seq_len-1, (batch_size,))
    x = torch.stack([tokens[i:i+seq_len] for i in starts])
    y = torch.stack([tokens[i+1:i+seq_len+1] for i in starts])
    return x.to(device), y.to(device)
