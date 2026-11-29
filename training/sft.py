#!/usr/bin/env python3
"""Supervised instruction tuning for an already pretrained YCAI checkpoint."""
import argparse
import torch
from torch.utils.data import DataLoader
from ycai.checkpoint import load_checkpoint, save_checkpoint
from ycai.sft_data import SFTDataset, collate_sft

def main():
    p = argparse.ArgumentParser(description="Instruction-tune a YCAI checkpoint")
    p.add_argument("--checkpoint", required=True)
    p.add_argument("--data", required=True, help="JSONL with instruction and response fields")
    p.add_argument("--out", default="checkpoints/ycai-instruct.pt")
    p.add_argument("--epochs", type=int, default=3)
    p.add_argument("--batch-size", type=int, default=4)
    p.add_argument("--lr", type=float, default=1e-4)
    p.add_argument("--device", default="cuda" if torch.cuda.is_available() else "cpu")
    args = p.parse_args()
    if args.epochs < 1 or args.batch_size < 1 or args.lr <= 0:
        p.error("epochs/batch-size must be positive and lr must be > 0")
    model, metadata = load_checkpoint(args.checkpoint, args.device)
    dataset = SFTDataset(args.data, model.config.max_seq_len)
    loader = DataLoader(dataset, batch_size=args.batch_size, shuffle=True,
                        collate_fn=collate_sft)
    optimizer = torch.optim.AdamW(model.parameters(), lr=args.lr)
    step = 0
    model.train()
    for epoch in range(args.epochs):
        total = 0.0
        for inputs, labels in loader:
            inputs, labels = inputs.to(args.device), labels.to(args.device)
            # Ignore padded prompt tokens; supervise only assistant responses.
            logits, _ = model(inputs)
            loss = torch.nn.functional.cross_entropy(
                logits[:, :-1, :].contiguous().view(-1, model.config.vocab_size),
                labels[:, 1:].contiguous().view(-1), ignore_index=-100)
            optimizer.zero_grad(set_to_none=True)
            loss.backward()
            torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
            optimizer.step()
            step += 1
            total += float(loss.item())
        mean = total / max(1, len(loader))
        print(f"epoch={epoch+1}/{args.epochs} step={step} response_loss={mean:.4f}")
        save_checkpoint(model, args.out, int(metadata["step"]) + step, optimizer, mean)
    print(f"Instruction-tuned checkpoint saved: {args.out}")

if __name__ == "__main__":
    main()
