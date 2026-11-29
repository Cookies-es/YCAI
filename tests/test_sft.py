import json
import pytest
from ycai.sft_data import SFTDataset, collate_sft
from ycai.tokenizer import BOS_ID, EOS_ID

def test_sft_masks_prompt_and_pads(tmp_path):
    path = tmp_path / "train.jsonl"
    path.write_text(json.dumps({"instruction":"Привет","response":"Здравствуйте"}, ensure_ascii=False)+"\n", encoding="utf-8")
    dataset = SFTDataset(str(path), max_seq_len=64)
    ids, labels = dataset[0]
    assert len(ids) == len(labels) and ids[0].item() == BOS_ID
    assert (labels == -100).any() and (labels != -100).any()
    assert labels[-1].item() == EOS_ID
    x, y = collate_sft([dataset[0], dataset[0]])
    assert x.shape == y.shape and x.shape[0] == 2

def test_sft_preserves_bos_and_eos_for_long_answer(tmp_path):
    path = tmp_path / "long.jsonl"
    path.write_text(json.dumps({"instruction":"x","response":"a" * 100}, ensure_ascii=False)+"\n", encoding="utf-8")
    ids, labels = SFTDataset(str(path), max_seq_len=32)[0]
    assert ids[0].item() == BOS_ID and labels[0].item() == -100
    assert labels[-1].item() == EOS_ID
    assert (labels[1:] != -100).all() and len(ids) == 32

def test_sft_near_context_limit_does_not_overflow(tmp_path):
    path = tmp_path / "edge.jsonl"
    path.write_text(json.dumps({"instruction":"x","response":"a" * 30}, ensure_ascii=False)+"\n", encoding="utf-8")
    ids, _ = SFTDataset(str(path), max_seq_len=32)[0]
    assert len(ids) <= 32

def test_sft_rejects_bad_jsonl(tmp_path):
    path = tmp_path / "bad.jsonl"
    path.write_text("{bad json}\n", encoding="utf-8")
    with pytest.raises(ValueError):
        SFTDataset(str(path), max_seq_len=64)

def test_sft_rejects_empty_data(tmp_path):
    path = tmp_path / "empty.jsonl"
    path.write_text("\n", encoding="utf-8")
    with pytest.raises(ValueError):
        SFTDataset(str(path), max_seq_len=64)
