#!/usr/bin/env python3
"""Measure next-token validation loss for a YCAI checkpoint."""
import argparse
import math
import torch
from ycai.checkpoint import load_checkpoint
from ycai.data import get_batch, load_token_ids

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--checkpoint", default="checkpoints/ycai-small.pt")
    parser.add_argument("--data", required=True, help="UTF-8 validation corpus")
    parser.add_argument("--batches", type=int, default=20)
    parser.add_argument("--batch-size", type=int, default=8)
    parser.add_argument("--device", default="cuda" if torch.cuda.is_available() else "cpu")
    args = parser.parse_args()
    if args.batches < 1 or args.batch_size < 1:
        parser.error("batches and batch-size must be positive")
    model, metadata = load_checkpoint(args.checkpoint, args.device)
    tokens = load_token_ids(args.data)
    if tokens.numel() <= model.config.max_seq_len:
        parser.error("Validation corpus is shorter than the model context length")
    losses = []
    model.eval()
    with torch.no_grad():
        for _ in range(args.batches):
            x, y = get_batch(tokens, args.batch_size, model.config.max_seq_len, args.device)
            _, loss = model(x, y)
            losses.append(float(loss.item()))
    mean_loss = sum(losses) / len(losses)
    print(f"checkpoint_step={metadata['step']}")
    print(f"validation_loss={mean_loss:.4f}")
    print(f"validation_perplexity={math.exp(min(mean_loss, 20)):.2f}")

if __name__ == "__main__":
    main()
