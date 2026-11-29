#!/usr/bin/env python3
"""Build reproducible YCAI train/validation corpora from an audited JSONL manifest.

Manifest rows: {"path":"texts/book.txt","license":"CC0-1.0","source":"...","attribution":"..."}
Only permissive licenses are accepted by default. Keep the original source and attribution.
"""
import argparse
import hashlib
import json
import re
from pathlib import Path

ALLOWED = {"CC0-1.0", "Public-Domain", "Apache-2.0", "MIT", "CC-BY-4.0"}

def normalize(text):
    return re.sub(r"\s+", " ", text).strip()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--manifest", default="datasets/manifest.jsonl")
    parser.add_argument("--out-dir", default="datasets/processed")
    parser.add_argument("--validation-percent", type=int, default=2)
    parser.add_argument("--min-chars", type=int, default=200)
    args = parser.parse_args()
    if not 1 <= args.validation_percent <= 20:
        parser.error("validation-percent must be between 1 and 20")
    manifest = Path(args.manifest)
    if not manifest.is_file():
        parser.error(f"Manifest not found: {manifest}")
    output = Path(args.out_dir)
    output.mkdir(parents=True, exist_ok=True)
    seen, train, valid, provenance = set(), [], [], []
    for line_no, line in enumerate(manifest.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip():
            continue
        try:
            row = json.loads(line)
        except json.JSONDecodeError as exc:
            raise SystemExit(f"Invalid manifest JSON at line {line_no}") from exc
        for field in ("path", "license", "source"):
            if not isinstance(row.get(field), str) or not row[field].strip():
                raise SystemExit(f"Manifest line {line_no}: missing {field}")
        if row["license"] not in ALLOWED:
            raise SystemExit(f"Manifest line {line_no}: license {row['license']!r} is not allow-listed")
        path = Path(row["path"])
        if not path.is_file():
            raise SystemExit(f"Manifest line {line_no}: file not found: {path}")
        raw = path.read_text(encoding="utf-8", errors="strict")
        text = normalize(raw)
        if len(text) < args.min_chars:
            continue
        digest = hashlib.sha256(text.encode("utf-8")).hexdigest()
        if digest in seen:
            continue
        seen.add(digest)
        record = {"sha256": digest, "path": str(path), "license": row["license"],
                  "source": row["source"], "attribution": row.get("attribution", "")}
        provenance.append(record)
        # Stable document-level split prevents near-identical chunks leaking across sets.
        bucket = int(digest[:8], 16) % 100
        (valid if bucket < args.validation_percent else train).append(text)
    if not train or not valid:
        raise SystemExit("Need at least one train and one validation document; add more audited source files.")
    (output / "corpus.txt").write_text("\n\n".join(train), encoding="utf-8")
    (output / "validation.txt").write_text("\n\n".join(valid), encoding="utf-8")
    (output / "provenance.json").write_text(json.dumps(provenance, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"documents={len(provenance)} train={len(train)} validation={len(valid)}")
    print(f"train_chars={sum(map(len, train))} validation_chars={sum(map(len, valid))}")
    print(f"output={output.resolve()}")

if __name__ == "__main__":
    main()
