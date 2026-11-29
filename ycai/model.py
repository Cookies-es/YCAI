"""Decoder-only Transformer language model implemented specifically for YCAI."""
from __future__ import annotations
from dataclasses import asdict, dataclass
import torch
from torch import nn

@dataclass
class ModelConfig:
    vocab_size: int = 260
    max_seq_len: int = 256
    d_model: int = 128
    n_heads: int = 4
    n_layers: int = 4
    dropout: float = 0.1
    def validate(self) -> None:
        if self.vocab_size < 4 or self.max_seq_len < 2: raise ValueError("Invalid vocabulary or context length")
        if self.d_model <= 0 or self.n_heads <= 0 or self.d_model % self.n_heads: raise ValueError("d_model must be divisible by n_heads")
        if self.n_layers <= 0 or not 0 <= self.dropout < 1: raise ValueError("Invalid layers or dropout")

class YCAITransformer(nn.Module):
    """Small causal Transformer; all parameters start from random initialization."""
    def __init__(self, config: ModelConfig):
        super().__init__(); config.validate(); self.config = config
        self.token_embedding = nn.Embedding(config.vocab_size, config.d_model)
        self.position_embedding = nn.Embedding(config.max_seq_len, config.d_model)
        layer = nn.TransformerEncoderLayer(d_model=config.d_model, nhead=config.n_heads,
            dim_feedforward=4*config.d_model, dropout=config.dropout, activation="gelu",
            batch_first=True, norm_first=True)
        self.blocks = nn.TransformerEncoder(layer, num_layers=config.n_layers, enable_nested_tensor=False)
        self.final_norm = nn.LayerNorm(config.d_model)
        self.lm_head = nn.Linear(config.d_model, config.vocab_size, bias=False)
        self.lm_head.weight = self.token_embedding.weight
        self.apply(self._init_weights)
    @staticmethod
    def _init_weights(module: nn.Module) -> None:
        if isinstance(module, (nn.Linear, nn.Embedding)):
            nn.init.normal_(module.weight, mean=0.0, std=0.02)
            if isinstance(module, nn.Linear) and module.bias is not None: nn.init.zeros_(module.bias)
    def forward(self, input_ids: torch.Tensor, targets: torch.Tensor | None = None):
        if input_ids.ndim != 2: raise ValueError("input_ids must have shape [batch, sequence]")
        _, seq_len = input_ids.shape
        if seq_len > self.config.max_seq_len: raise ValueError("Sequence exceeds configured context length")
        positions = torch.arange(seq_len, device=input_ids.device).unsqueeze(0)
        x = self.token_embedding(input_ids) + self.position_embedding(positions)
        mask = torch.triu(torch.ones(seq_len, seq_len, device=input_ids.device, dtype=torch.bool), diagonal=1)
        x = self.blocks(x, mask=mask)
        logits = self.lm_head(self.final_norm(x)); loss = None
        if targets is not None:
            loss = nn.functional.cross_entropy(logits.reshape(-1, logits.size(-1)), targets.reshape(-1))
        return logits, loss
    def config_dict(self) -> dict: return asdict(self.config)
