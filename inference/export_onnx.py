#!/usr/bin/env python3
"""Export a trained YCAI checkpoint to ONNX for offline Android inference."""
import argparse
from pathlib import Path
import torch
from torch import nn
from ycai.checkpoint import load_checkpoint

class LogitsOnly(nn.Module):
    def __init__(self, model):
        super().__init__()
        self.model = model
    def forward(self, input_ids):
        logits, _ = self.model(input_ids)
        return logits

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--checkpoint", required=True)
    parser.add_argument("--out", default="app/src/main/assets/ycai-small.onnx")
    args = parser.parse_args()
    model, payload = load_checkpoint(args.checkpoint, "cpu")
    model.eval()
    # Force the decomposed attention path; the fused native fast path is not exportable.
    torch.backends.mha.set_fastpath_enabled(False)
    output = Path(args.out)
    output.parent.mkdir(parents=True, exist_ok=True)
    sample = torch.ones((1, min(8, model.config.max_seq_len)), dtype=torch.long)
    torch.onnx.export(
        LogitsOnly(model), sample, str(output),
        input_names=["input_ids"], output_names=["logits"],
        dynamic_axes={"input_ids": {1: "sequence"}, "logits": {1: "sequence"}},
        opset_version=17, do_constant_folding=True, dynamo=False,
    )
    print(f"Exported YCAI step={payload['step']} to {output} ({output.stat().st_size} bytes)")

if __name__ == "__main__":
    main()
