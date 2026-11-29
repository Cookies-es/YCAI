#!/usr/bin/env python3
"""Train YCAI from random initialization on a UTF-8 text corpus."""
import argparse, math
from pathlib import Path
import torch
from ycai.checkpoint import save_checkpoint
from ycai.data import get_batch, load_token_ids
from ycai.model import ModelConfig, YCAITransformer
from ycai.tokenizer import ByteTokenizer

def main():
    p=argparse.ArgumentParser(description="Pretrain the original YCAI Transformer")
    p.add_argument("--data",default="datasets/raw/corpus.txt"); p.add_argument("--out",default="checkpoints/ycai-small.pt")
    p.add_argument("--steps",type=int,default=1000); p.add_argument("--batch-size",type=int,default=16)
    p.add_argument("--seq-len",type=int,default=128); p.add_argument("--d-model",type=int,default=128)
    p.add_argument("--layers",type=int,default=4); p.add_argument("--heads",type=int,default=4)
    p.add_argument("--lr",type=float,default=3e-4); p.add_argument("--save-every",type=int,default=250)
    p.add_argument("--seed",type=int,default=42); p.add_argument("--device",default="cuda" if torch.cuda.is_available() else "cpu")
    a=p.parse_args()
    if min(a.steps,a.batch_size,a.seq_len) < 1 or a.seq_len < 2: p.error("steps/batch-size must be positive; seq-len >= 2")
    torch.manual_seed(a.seed); device=torch.device(a.device); tokenizer=ByteTokenizer()
    tokens=load_token_ids(a.data,tokenizer)
    config=ModelConfig(max_seq_len=a.seq_len,d_model=a.d_model,n_heads=a.heads,n_layers=a.layers)
    model=YCAITransformer(config).to(device); optimizer=torch.optim.AdamW(model.parameters(),lr=a.lr)
    count=sum(p.numel() for p in model.parameters())
    print(f"YCAI from-scratch | params={count:,} | tokens={tokens.numel():,} | device={device}")
    model.train()
    for step in range(1,a.steps+1):
        x,y=get_batch(tokens,a.batch_size,a.seq_len,device); optimizer.zero_grad(set_to_none=True)
        _,loss=model(x,y); loss.backward(); torch.nn.utils.clip_grad_norm_(model.parameters(),1.0); optimizer.step()
        if step==1 or step%25==0: print(f"step={step}/{a.steps} loss={loss.item():.4f} perplexity={math.exp(min(loss.item(),20)):.2f}")
        if step%a.save_every==0 or step==a.steps:
            save_checkpoint(model,a.out,step,optimizer,float(loss.item())); print(f"checkpoint saved: {a.out}")
    tokenizer.save(str(Path(a.out).with_suffix(".tokenizer.json")))

if __name__=="__main__": main()
