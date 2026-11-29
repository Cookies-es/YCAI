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
- Android inference using the native YCAI checkpoint format is not implemented yet.
- Large-scale pretraining requires suitable GPU compute and a substantial curated corpus; the current small model is for validating the training pipeline.


## Instruction tuning

The repository now includes a supervised instruction-tuning stage. It expects reviewed JSONL rows with `instruction` and `response` fields:

```bash
python -m training.sft --checkpoint checkpoints/ycai-pretrained.pt --data datasets/instructions/train.jsonl --out checkpoints/ycai-instruct.pt
```

This stage requires a valid pretrained YCAI checkpoint. It does not create useful language ability from random weights by itself. Keep validation examples separate from training examples and evaluate them independently.

## Inference API (deployment scaffold)

Install `requirements-server.txt`, place a trained checkpoint at `checkpoints/ycai-instruct.pt`, and configure a long random secret as `YCAI_API_KEY`:

```bash
pip install -r requirements-server.txt
YCAI_CHECKPOINT=checkpoints/ycai-instruct.pt YCAI_API_KEY='replace-with-a-long-random-secret' uvicorn api.server:app --host 0.0.0.0 --port 8000
```

- `GET /health` reports whether a checkpoint loaded.
- `POST /v1/generate` requires `Authorization: Bearer <key>`.
- The API deliberately returns HTTP 503 when no trained checkpoint or API key is configured.
- Do not expose this service publicly without HTTPS termination, secret management, request limits, monitoring, and an abuse-response plan.

A Dockerfile is included as a starting point. The repository does not contain trained weights, a training corpus, hosting credentials, or a deployed public endpoint. Therefore this is not yet a publicly usable AI service.

## Android build

The Android app is built by GitHub Actions. Its existing native inference integration is legacy and will be replaced only after the Python model/checkpoint format is stable and tested.
