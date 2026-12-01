import os
import sys

import pytest
from fastapi.testclient import TestClient

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import app as app_module  # noqa: E402
from app import app  # noqa: E402

FEATURES = ["Time"] + [f"V{i}" for i in range(1, 29)] + ["Amount"]


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as c:  # runs startup, which loads the model
        yield c


def payload():
    return {name: 0.0 for name in FEATURES}


def test_health_reports_model_loaded(client):
    assert client.get("/health").json() == {"status": "ok", "model_loaded": True}


def test_score_returns_probability(client):
    response = client.post("/score", json=payload())
    assert response.status_code == 200
    body = response.json()
    assert 0.0 <= body["fraud_probability"] <= 1.0
    assert isinstance(body["is_fraud"], bool)


def test_score_rejects_missing_feature(client):
    data = payload()
    del data["V1"]
    assert client.post("/score", json=data).status_code == 422


def test_score_rejects_unknown_field(client):
    assert client.post("/score", json={**payload(), "Class": 1}).status_code == 422


def test_cors_preflight_is_allowed(client):
    response = client.options(
        "/score",
        headers={
            "Origin": "http://localhost:5000",
            "Access-Control-Request-Method": "POST",
        },
    )
    assert response.status_code == 200
    assert "access-control-allow-origin" in response.headers


def test_score_requires_api_key_when_configured(client, monkeypatch):
    monkeypatch.setattr(app_module, "API_KEY", "secret")
    assert client.post("/score", json=payload()).status_code == 401
    ok = client.post("/score", json=payload(), headers={"X-API-Key": "secret"})
    assert ok.status_code == 200


def payment(**changes):
    base = {"amount": 800, "hour": 14, "txns_last_10_min": 0, "amount_ratio": 1.0,
            "new_device": False, "foreign": False, "category": "GROCERY"}
    return {**base, **changes}


def test_payment_model_ranks_risky_above_normal(client):
    normal = client.post("/score/transaction", json=payment()).json()
    risky = client.post("/score/transaction", json=payment(
        amount=45000, hour=2, txns_last_10_min=5, amount_ratio=15,
        new_device=True, foreign=True, category="CRYPTO")).json()
    assert normal["fraud_probability"] < 0.1
    assert risky["fraud_probability"] > 0.5
    assert risky["reasons"]


def test_payment_rejects_unknown_category(client):
    assert client.post("/score/transaction", json=payment(category="X")).status_code == 422


def decisions(count, **fraud_changes):
    """Half genuine payments and half payments analysts rejected."""
    examples = []
    for i in range(count):
        if i % 2:
            examples.append(payment(amount=60000 + i, category="FASHION", is_fraud=True, **fraud_changes))
        else:
            examples.append(payment(amount=500 + i, is_fraud=False))
    return {"examples": examples}


def test_retraining_needs_enough_decisions(client):
    response = client.post("/retrain", json=decisions(10))
    assert response.status_code == 400
    assert "at least 20" in response.json()["detail"]
    one_sided = {"examples": [payment(is_fraud=False) for _ in range(30)]}
    assert client.post("/retrain", json=one_sided).status_code == 400


def test_retrain_then_reset(client, monkeypatch, tmp_path):
    monkeypatch.setattr(app_module, "MODEL_DIR", str(tmp_path))
    before = client.post("/score/transaction", json=payment(amount=60001, category="FASHION")).json()

    result = client.post("/retrain", json=decisions(60)).json()

    assert result["accepted"], result
    assert client.get("/model").json()["source"] == "retrained"
    after = client.post("/score/transaction", json=payment(amount=60001, category="FASHION")).json()
    assert after["fraud_probability"] > before["fraud_probability"]
    assert (tmp_path / "model_txn_retrained.json").exists()

    assert client.post("/model/reset").json()["source"] == "built-in"
    again = client.post("/score/transaction", json=payment(amount=60001, category="FASHION")).json()
    assert again == before
    assert not (tmp_path / "model_txn_retrained.json").exists()


def test_retrain_requires_api_key_when_configured(client, monkeypatch):
    monkeypatch.setattr(app_module, "API_KEY", "secret")
    assert client.post("/retrain", json=decisions(30)).status_code == 401
    assert client.post("/model/reset").status_code == 401
