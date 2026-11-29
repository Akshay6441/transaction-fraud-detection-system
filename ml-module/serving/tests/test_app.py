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
