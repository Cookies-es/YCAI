import torch
from ycai.model import ModelConfig,YCAITransformer
from ycai.tokenizer import ByteTokenizer,BOS_ID,EOS_ID
from ycai.checkpoint import save_checkpoint,load_checkpoint

def test_byte_tokenizer_round_trip():
    t=ByteTokenizer(); value="Привет, YCAI! 🧠"; ids=t.encode(value,add_bos=True,add_eos=True)
    assert ids[0]==BOS_ID and ids[-1]==EOS_ID and t.decode(ids)==value

def test_transformer_forward_and_loss():
    c=ModelConfig(max_seq_len=16,d_model=32,n_heads=4,n_layers=2,dropout=0.0); m=YCAITransformer(c)
    x=torch.randint(0,c.vocab_size,(2,8)); logits,loss=m(x,x)
    assert logits.shape==(2,8,c.vocab_size) and loss is not None and torch.isfinite(loss)

def test_checkpoint_round_trip(tmp_path):
    c=ModelConfig(max_seq_len=8,d_model=16,n_heads=2,n_layers=1); m=YCAITransformer(c); path=tmp_path/"test.pt"
    save_checkpoint(m,path,step=7); restored,meta=load_checkpoint(path)
    assert meta["step"]==7 and restored.config.max_seq_len==8
    for left,right in zip(m.parameters(),restored.parameters()): assert torch.equal(left,right)
