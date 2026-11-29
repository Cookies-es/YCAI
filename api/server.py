"""Minimal authenticated inference API for a trained YCAI checkpoint."""
from __future__ import annotations
import os
import secrets
from pathlib import Path
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field
import torch
from ycai.checkpoint import load_checkpoint
from ycai.tokenizer import ByteTokenizer

app = FastAPI(title="YCAI Inference API", version="0.1.0")
MODEL_PATH = os.getenv("YCAI_CHECKPOINT", "checkpoints/ycai-instruct.pt")
API_KEY = os.getenv("YCAI_API_KEY", "")
model = None
tokenizer = ByteTokenizer()
device = "cuda" if torch.cuda.is_available() else "cpu"

class GenerateRequest(BaseModel):
    prompt: str = Field(min_length=1, max_length=2000)
    max_new_tokens: int = Field(default=160, ge=1, le=256)
    temperature: float = Field(default=0.8, gt=0.0, le=2.0)
    top_k: int = Field(default=40, ge=0, le=260)

@app.on_event("startup")
def load_model():
    global model
    if Path(MODEL_PATH).is_file():
        model, _ = load_checkpoint(MODEL_PATH, device)

@app.get("/health")
def health():
    return {"service": "ycai", "model_loaded": model is not None, "device": device}

@app.post("/v1/generate")
def generate(body: GenerateRequest, authorization: str | None = Header(default=None)):
    if not API_KEY:
        raise HTTPException(status_code=503, detail="Server API key is not configured")
    supplied = authorization.removeprefix("Bearer ").strip() if authorization else ""
    if not secrets.compare_digest(supplied, API_KEY):
        raise HTTPException(status_code=401, detail="Invalid API key")
    if model is None:
        raise HTTPException(status_code=503, detail="No trained YCAI checkpoint is installed")
    prompt = "Пользователь: " + body.prompt.strip() + "\nYCAI: "
    ids = tokenizer.encode(prompt, add_bos=True)
    model.eval()
    with torch.inference_mode():
        for _ in range(body.max_new_tokens):
            context = torch.tensor([ids[-model.config.max_seq_len:]], device=device)
            logits, _ = model(context)
            scores = logits[0, -1, :] / body.temperature
            if body.top_k:
                values, _ = torch.topk(scores, min(body.top_k, scores.numel()))
                scores[scores < values[-1]] = -float("inf")
            next_id = int(torch.multinomial(torch.softmax(scores, dim=-1), 1).item())
            if next_id == tokenizer.eos_id:
                break
            ids.append(next_id)
    answer_ids = ids[len(tokenizer.encode(prompt, add_bos=True)):]
    return {"model": "YCAI", "text": tokenizer.decode(answer_ids).strip()}
