#!/usr/bin/env python3
"""Generate a human-review report from a YCAI checkpoint and JSONL evaluation cases."""
import argparse
import json
from pathlib import Path
import torch
from ycai.checkpoint import load_checkpoint
from ycai.tokenizer import ByteTokenizer

def generate(model, tokenizer, prompt, max_new_tokens, temperature, top_k, device):
    prefix = "Пользователь: " + prompt.strip() + "\nYCAI: "
    ids = tokenizer.encode(prefix, add_bos=True)
    prefix_len = len(ids)
    model.eval()
    with torch.inference_mode():
        for _ in range(max_new_tokens):
            context = torch.tensor([ids[-model.config.max_seq_len:]], device=device)
            logits, _ = model(context)
            scores = logits[0, -1, :] / temperature
            if top_k:
                values, _ = torch.topk(scores, min(top_k, scores.numel()))
                scores[scores < values[-1]] = -float("inf")
            token = int(torch.multinomial(torch.softmax(scores, dim=-1), 1).item())
            if token == tokenizer.eos_id:
                break
            ids.append(token)
    return tokenizer.decode(ids[prefix_len:]).strip()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--checkpoint", required=True)
    parser.add_argument("--cases", default="evaluation/cases.jsonl")
    parser.add_argument("--out", default="evaluation/report.jsonl")
    parser.add_argument("--tokens", type=int, default=160)
    parser.add_argument("--temperature", type=float, default=0.7)
    parser.add_argument("--top-k", type=int, default=40)
    parser.add_argument("--device", default="cuda" if torch.cuda.is_available() else "cpu")
    args = parser.parse_args()
    if args.tokens < 1 or args.temperature <= 0 or args.top_k < 0:
        parser.error("tokens/top-k/temperature values are invalid")
    model, metadata = load_checkpoint(args.checkpoint, args.device)
    tokenizer = ByteTokenizer()
    cases = [json.loads(line) for line in Path(args.cases).read_text(encoding="utf-8").splitlines() if line.strip()]
    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8") as file:
        for case in cases:
            response = generate(model, tokenizer, case["prompt"], args.tokens, args.temperature, args.top_k, args.device)
            result = {**case, "response": response, "checkpoint_step": metadata["step"],
                      "human_review": None, "passed": None}
            file.write(json.dumps(result, ensure_ascii=False) + "\n")
    print(f"Generated {len(cases)} responses for human review: {out}")

if __name__ == "__main__":
    main()
