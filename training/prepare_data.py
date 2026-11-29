#!/usr/bin/env python3
"""Validate and merge user-provided UTF-8 text files into a corpus."""
import argparse
from pathlib import Path

def main():
    p=argparse.ArgumentParser(); p.add_argument("inputs",nargs="+"); p.add_argument("--out",default="datasets/processed/corpus.txt"); a=p.parse_args()
    chunks=[]
    for item in a.inputs:
        value=Path(item).read_text(encoding="utf-8").strip()
        if value: chunks.append(value)
    if not chunks: raise SystemExit("No non-empty text was found")
    output=Path(a.out); output.parent.mkdir(parents=True,exist_ok=True)
    output.write_text("\n\n".join(chunks)+"\n",encoding="utf-8")
    print(f"Prepared {len(chunks)} files -> {output} ({output.stat().st_size:,} bytes)")

if __name__=="__main__": main()
