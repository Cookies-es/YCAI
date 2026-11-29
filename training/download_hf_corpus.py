#!/usr/bin/env python3
"""Stream a bounded, openly licensed Russian educational subset from Hugging Face."""
import argparse
import hashlib
import os
import sys
from pathlib import Path

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out-dir", default="datasets/processed")
    parser.add_argument("--max-bytes", type=int, default=12_000_000,
                        help="Maximum UTF-8 bytes collected before splitting")
    args = parser.parse_args()
    if args.max_bytes < 200_000:
        parser.error("--max-bytes must be at least 200000")
    try:
        from datasets import get_dataset_config_names, load_dataset
    except ImportError as exc:
        raise SystemExit("Install requirements-train.txt first") from exc

    configs = get_dataset_config_names("nyuuzyou/edutexts")
    config = "presentations" if "presentations" in configs else (configs[0] if configs else None)
    if not config:
        raise SystemExit("No dataset configurations were published by the source")
    print(f"Dataset=nyuuzyou/edutexts config={config} license=CC0-1.0", flush=True)
    stream = load_dataset("nyuuzyou/edutexts", name=config, split="train", streaming=True)

    out = Path(args.out_dir)
    out.mkdir(parents=True, exist_ok=True)
    train_path, valid_path = out / "corpus.txt", out / "validation.txt"
    seen, total, train_bytes, valid_bytes = set(), 0, 0, 0
    with train_path.open("w", encoding="utf-8") as train, valid_path.open("w", encoding="utf-8") as valid:
        for row in stream:
            title = str(row.get("title") or "").strip()
            body = row.get("slide_text", row.get("document_text", ""))
            if isinstance(body, list):
                body = "\\n".join(str(part) for part in body if part)
            text = (title + "\\n" + str(body)).strip()
            if len(text) < 300:
                continue
            digest = hashlib.sha256(text.encode("utf-8")).hexdigest()
            if digest in seen:
                continue
            seen.add(digest)
            encoded_size = len(text.encode("utf-8"))
            if total + encoded_size > args.max_bytes:
                break
            # Deterministic document-level split; same source document never enters both sets.
            if int(digest[:8], 16) % 20 == 0:
                valid.write(text + "\\n\\n")
                valid_bytes += encoded_size
            else:
                train.write(text + "\\n\\n")
                train_bytes += encoded_size
            total += encoded_size
        train.flush()
        valid.flush()

    if train_bytes < 100_000 or valid_bytes < 10_000:
        raise SystemExit(f"Insufficient split: train={train_bytes} validation={valid_bytes}; no training started")
    (out / "source.txt").write_text(
        "Source: https://huggingface.co/datasets/nyuuzyou/edutexts\\n"
        "Declared license: CC0-1.0 (dataset card)\\n"
        "Subset: streamed presentations config; deterministic document-level 95/5-style split\\n"
        f"Bytes: total={total}, train={train_bytes}, validation={valid_bytes}\\n",
        encoding="utf-8")
    print(f"Prepared bytes={total} train={train_bytes} validation={valid_bytes}", flush=True)

if __name__ == "__main__":
    main()
    # Hugging Face native background threads can crash CPython during interpreter
    # finalization after a successful stream. All files are flushed above; exit
    # without running unsafe native teardown. Errors still use normal exceptions.
    sys.stdout.flush()
    sys.stderr.flush()
    os._exit(0)
