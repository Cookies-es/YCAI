import json
import pytest
from ycai.sft_data import SFTDataset, collate_sft

def test_sft_masks_prompt_and_pads(tmp_path):
    path = tmp_path / "train.jsonl"
    path.write_text(json.dumps({"instruction":"Привет","response":"Здравствуйте"}, ensure_ascii=False)+"\n", encoding="utf-8")
    dataset = SFTDataset(str(path), max_seq_len=64)
    ids, labels = dataset[0]
    assert len(ids) == len(labels)
    assert (labels == -100).any()
    assert (labels != -100).any()
    x, y = collate_sft([dataset[0], dataset[0]])
    assert x.shape == y.shape and x.shape[0] == 2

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
