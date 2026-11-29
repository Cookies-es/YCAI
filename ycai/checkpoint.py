"""Versioned YCAI checkpoint helpers."""
from pathlib import Path
import torch
from .model import ModelConfig, YCAITransformer
CHECKPOINT_FORMAT = "ycai-transformer-v1"

def save_checkpoint(model, path, step, optimizer=None, loss=None):
    path = Path(path); path.parent.mkdir(parents=True, exist_ok=True)
    payload = {"format":CHECKPOINT_FORMAT,"step":int(step),"config":model.config_dict(),
               "model_state":model.state_dict(),"loss":loss}
    if optimizer is not None: payload["optimizer_state"] = optimizer.state_dict()
    torch.save(payload, path)

def load_checkpoint(path, device="cpu"):
    try: payload = torch.load(path, map_location=device, weights_only=True)
    except TypeError: payload = torch.load(path, map_location=device)
    if payload.get("format") != CHECKPOINT_FORMAT: raise ValueError("Not a supported YCAI checkpoint")
    model = YCAITransformer(ModelConfig(**payload["config"])).to(device)
    model.load_state_dict(payload["model_state"]); model.eval()
    return model, payload
