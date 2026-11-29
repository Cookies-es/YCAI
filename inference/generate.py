#!/usr/bin/env python3
"""Generate text with a locally trained YCAI checkpoint."""
import argparse, torch
from ycai.checkpoint import load_checkpoint
from ycai.tokenizer import ByteTokenizer

def main():
    p=argparse.ArgumentParser(); p.add_argument("--checkpoint",default="checkpoints/ycai-small.pt")
    p.add_argument("--prompt",required=True); p.add_argument("--tokens",type=int,default=120)
    p.add_argument("--temperature",type=float,default=.8); p.add_argument("--top-k",type=int,default=40); a=p.parse_args()
    device="cuda" if torch.cuda.is_available() else "cpu"; model,_=load_checkpoint(a.checkpoint,device)
    tokenizer=ByteTokenizer(); ids=tokenizer.encode(a.prompt,add_bos=True); model.eval()
    with torch.no_grad():
        for _ in range(max(0,a.tokens)):
            context=torch.tensor([ids[-model.config.max_seq_len:]],device=device); logits,_=model(context)
            scores=logits[0,-1]/max(a.temperature,1e-5)
            if a.top_k>0:
                values,_=torch.topk(scores,min(a.top_k,scores.numel())); scores[scores<values[-1]]=-float("inf")
            next_id=int(torch.multinomial(torch.softmax(scores,dim=-1),1).item())
            if next_id==tokenizer.eos_id: break
            ids.append(next_id)
    print(tokenizer.decode(ids))

if __name__=="__main__": main()
