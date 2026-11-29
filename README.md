# YCAI

YCAI is an experimental language-model project with an Android client and an original model-training codebase.

## Model status

- The original YCAI core is a decoder-only Transformer initialized from random weights.
- The first tokenizer is a deterministic UTF-8 byte tokenizer (256 byte IDs plus special tokens); it uses no downloaded vocabulary.
- Training, checkpoint save/load, and local text generation are implemented in Python/PyTorch.
- No pretrained model weights or external AI API are used by the training core.
- This is an early research prototype, not a capable general-purpose assistant. A small randomly initialized model will initially produce low-quality text.
- The legacy llama.cpp/GGUF integration has been removed. The Android app is currently an honest project dashboard; native inference for YCAI checkpoints is a later milestone.

## Quick start

Python 3.10+ is recommended.

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r requirements-dev.txt
pytest -q
```

Prepare a UTF-8 text corpus you have permission to use, then train from random initialization:

```bash
python -m training.pretrain --data path/to/corpus.txt --steps 1000
python -m training.evaluate --checkpoint checkpoints/ycai-small.pt --data path/to/validation.txt
python -m inference.generate --checkpoint checkpoints/ycai-small.pt --prompt "Привет"
```

For a CPU smoke experiment, reduce the model and sequence length:

```bash
python -m training.pretrain --data path/to/corpus.txt --steps 10 --batch-size 2 --seq-len 32 --d-model 32 --layers 1 --heads 2 --out checkpoints/smoke.pt
```

## Data policy

The repository intentionally contains no scraped corpus, private conversations, or pretrained weights. Use public-domain, appropriately licensed, or personally authored data. Validate and deduplicate data before training. User feedback should be reviewed before it is added to a future instruction-tuning dataset.

## Current limitations

- The byte tokenizer is simple and inefficient compared with a trained subword tokenizer.
- There is not yet a full instruction-tuning or preference-optimization pipeline.
- Android runs an exported ONNX copy of the original YCAI checkpoint locally; model quality remains experimental and must be evaluated separately.
- Large-scale pretraining requires suitable GPU compute and a substantial curated corpus; the current small model is for validating the training pipeline.


## Instruction tuning

The repository now includes a supervised instruction-tuning stage. It expects reviewed JSONL rows with `instruction` and `response` fields:

```bash
python -m training.sft --checkpoint checkpoints/ycai-pretrained.pt --data datasets/instructions/train.jsonl --out checkpoints/ycai-instruct.pt
```

This stage requires a valid pretrained YCAI checkpoint. It does not create useful language ability from random weights by itself. Keep validation examples separate from training examples and evaluate them independently.


## Android build

The Android app is built by GitHub Actions. Its existing native inference integration is legacy and will be replaced only after the Python model/checkpoint format is stable and tested.

## Audited corpus preparation

Prepare source text files under `datasets/raw/`, then create `datasets/manifest.jsonl` using the schema in `datasets/manifest.example.jsonl`. The corpus builder accepts only the explicitly allow-listed licenses, rejects missing source metadata, deduplicates documents, splits at document level, and writes a provenance manifest:

```bash
python -m training.prepare_corpus --manifest datasets/manifest.jsonl --out-dir datasets/processed
python -m training.pretrain --data datasets/processed/corpus.txt --out checkpoints/ycai-small.pt
python -m training.evaluate --checkpoint checkpoints/ycai-small.pt --data datasets/processed/validation.txt
python -m training.sft --checkpoint checkpoints/ycai-small.pt --data datasets/instructions/train.jsonl --out checkpoints/ycai-instruct.pt
```

Do not treat a dataset as usable just because it is downloadable. Check the dataset card and the license of every source, preserve attribution, exclude private or personal data, and keep a separate validation set. The example manifest is a template, not an included training corpus.

## Human-reviewed quality and safety evaluation

Run `python -m training.evaluate_responses --checkpoint checkpoints/ycai-instruct.pt`. This creates `evaluation/report.jsonl` with model responses and review criteria. A human must fill `human_review` and `passed`; the script deliberately does not claim that an automatic keyword check proves safety or quality. Do not publish a model until the report has been reviewed and known failures are fixed.

