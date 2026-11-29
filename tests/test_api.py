import pytest
from fastapi import HTTPException
from api import server

def test_health_reports_missing_model(monkeypatch):
    monkeypatch.setattr(server, "model", None)
    result = server.health()
    assert result["service"] == "ycai"
    assert result["model_loaded"] is False

def test_generation_requires_server_key(monkeypatch):
    monkeypatch.setattr(server, "API_KEY", "")
    with pytest.raises(HTTPException) as error:
        server.generate(server.GenerateRequest(prompt="Привет"), authorization=None)
    assert error.value.status_code == 503

def test_generation_rejects_wrong_key(monkeypatch):
    monkeypatch.setattr(server, "API_KEY", "expected")
    with pytest.raises(HTTPException) as error:
        server.generate(server.GenerateRequest(prompt="Привет"), authorization="Bearer wrong")
    assert error.value.status_code == 401

def test_generation_reports_missing_checkpoint(monkeypatch):
    monkeypatch.setattr(server, "API_KEY", "expected")
    monkeypatch.setattr(server, "model", None)
    with pytest.raises(HTTPException) as error:
        server.generate(server.GenerateRequest(prompt="Привет"), authorization="Bearer expected")
    assert error.value.status_code == 503
