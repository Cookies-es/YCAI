# YCAI

YCAI is an experimental language-model project with an Android client and an original model-training codebase.

## What is implemented

- An original decoder-only Transformer written in PyTorch; its parameters are initialized from random weights.
- A deterministic UTF-8 byte tokenizer (256 byte IDs plus BOS, EOS, PAD and UNK tokens).
- Corpus preparation, pretraining, supervised fine-tuning data handling, checkpoint save/load and evaluation scripts.
- ONNX export for the YCAI checkpoint.
- Android app integration using ONNX Runtime. The app loads `app/src/main/assets/ycai-small.onnx` and performs generation locally; no API key, VPS, external inference server or downloaded third-party model is required at runtime.
- GitHub Actions workflow `YCAI small from-scratch training` prepares a bounded CC0 corpus, trains the model, evaluates it, exports ONNX and builds an APK containing that exact model.

## Model quality — read before using

The first small checkpoint is a pipeline smoke-test, not a capable assistant. It was trained for only a few hundred steps on a small text corpus and produces low-quality, often incoherent output. Successful training, ONNX export and APK compilation prove that the pipeline works; they do **not** prove useful conversational ability.

Do not describe this checkpoint as release-ready. Meaningful chat quality requires a much larger, carefully licensed corpus, a better tokenizer, longer training, reviewed instruction-tuning data, and human evaluation.

## Quick start

Python 3.10+ is recommended.

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements-dev.txt
pytest -q
```

Train a model from text you have permission to use:

```bash
python -m training.pretrain --data path/to/corpus.txt --steps 1000
python -m training.evaluate --checkpoint checkpoints/ycai-small.pt --data path/to/validation.txt
python -m inference.generate --checkpoint checkpoints/ycai-small.pt --prompt "Привет"
python -m inference.export_onnx --checkpoint checkpoints/ycai-small.pt --out app/src/main/assets/ycai-small.onnx
```

## Android

The Android app expects the exported file at `app/src/main/assets/ycai-small.onnx`. Do not copy the raw PyTorch `.pt` checkpoint into Android assets: it must first be exported to ONNX.

The training workflow performs this conversion and builds the offline APK automatically. Its artifact contains the APK, ONNX model, PyTorch checkpoint, tokenizer metadata and corpus source manifest. The ordinary Android CI job compiles the app, but only the training workflow produces a complete APK bundled with a trained model.

## Data policy

Use public-domain, appropriately licensed, or personally authored data. Keep source metadata and license information, deduplicate documents, and preserve a separate validation set. Do not train on private conversations or personal data without explicit permission.

## Instruction tuning

The supervised fine-tuning stage expects reviewed JSONL rows with `instruction` and `response` fields:

```bash
python -m training.sft --checkpoint checkpoints/ycai-pretrained.pt --data datasets/instructions/train.jsonl --out checkpoints/ycai-instruct.pt
```

This stage requires a valid pretrained YCAI checkpoint. It does not create useful language ability from random weights by itself. Keep validation examples separate from training examples and evaluate them independently.

## Human-reviewed quality and safety evaluation

Run `python -m training.evaluate_responses --checkpoint checkpoints/ycai-instruct.pt`. This creates `evaluation/report.jsonl` with model responses and review criteria. A human must fill `human_review` and `passed`; the script deliberately does not claim that automatic keyword checks prove safety or quality.
