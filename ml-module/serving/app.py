import hmac
import os
from contextlib import asynccontextmanager
from typing import Literal

import numpy as np
import xgboost as xgb
from fastapi import Depends, FastAPI, Header, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, ConfigDict, Field

# Default to the model next to this file, so the app works from any directory.
MODEL_PATH = os.environ.get(
    "MODEL_PATH", os.path.join(os.path.dirname(os.path.abspath(__file__)), "model.json")
)
# Comma-separated list of browser origins allowed to call the API.
CORS_ALLOW_ORIGINS = [
    o.strip() for o in os.environ.get("CORS_ALLOW_ORIGINS", "http://localhost:5000").split(",") if o.strip()
]
FRAUD_THRESHOLD = float(os.environ.get("FRAUD_THRESHOLD", "0.5"))

# When set, /score requires this value in the X-API-Key header.
API_KEY = os.environ.get("API_KEY", "")


def require_api_key(x_api_key: str = Header(default="")):
    if API_KEY and not hmac.compare_digest(x_api_key.encode(), API_KEY.encode()):
        raise HTTPException(status_code=401, detail="Missing or invalid API key.")


TXN_MODEL_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "model_txn.json")
CATEGORIES = ["GROCERY", "FOOD", "FASHION", "OTHER", "TRAVEL", "ELECTRONICS", "GAMBLING", "CRYPTO"]
FEATURES = ["amount", "hour", "txns_last_10_min", "amount_ratio", "new_device", "foreign", "category"]

_txn_model = xgb.Booster()
_txn_model_loaded = False
_model = xgb.XGBClassifier()
_model_loaded = False


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Load the XGBoost model once at startup; clean up (if needed) on shutdown."""
    global _model_loaded, _txn_model_loaded
    if os.path.exists(TXN_MODEL_PATH):
        _txn_model.load_model(TXN_MODEL_PATH)
        _txn_model_loaded = True
    if os.path.exists(MODEL_PATH):
        _model.load_model(MODEL_PATH)
        _model_loaded = True
        print(f"Model loaded from {MODEL_PATH}")
    else:
        print(f"WARNING: model not found at {MODEL_PATH}. /score will return 503.")
    yield
    # Nothing to clean up for an in-process model, but the yield is required.


app = FastAPI(title="Fraud Detection Scoring API", lifespan=lifespan)

# Only needed if a browser app calls this API directly.
app.add_middleware(
    CORSMiddleware,
    allow_origins=CORS_ALLOW_ORIGINS,
    allow_methods=["GET", "POST"],
    allow_headers=["Content-Type", "X-API-Key"],
)


class Transaction(BaseModel):
    model_config = ConfigDict(extra="forbid")

    Time: float
    Amount: float
    V1: float
    V2: float
    V3: float
    V4: float
    V5: float
    V6: float
    V7: float
    V8: float
    V9: float
    V10: float
    V11: float
    V12: float
    V13: float
    V14: float
    V15: float
    V16: float
    V17: float
    V18: float
    V19: float
    V20: float
    V21: float
    V22: float
    V23: float
    V24: float
    V25: float
    V26: float
    V27: float
    V28: float


class ScoreResponse(BaseModel):
    fraud_probability: float
    is_fraud: bool
    threshold_used: float


@app.get("/health")
def health():
    return {"status": "ok", "model_loaded": _model_loaded}


@app.post("/score", response_model=ScoreResponse, dependencies=[Depends(require_api_key)])
def score(transaction: Transaction):
    if not _model_loaded:
        raise HTTPException(
            status_code=503,
            detail=f"Model not loaded. Expected model file at {MODEL_PATH}.",
        )

    # Feature order must match training: Time, V1-V28, Amount
    feature_order = ["Time"] + [f"V{i}" for i in range(1, 29)] + ["Amount"]
    row = [[getattr(transaction, f) for f in feature_order]]

    proba = float(_model.predict_proba(row)[0][1])
    return ScoreResponse(
        fraud_probability=round(proba, 4),
        is_fraud=proba >= FRAUD_THRESHOLD,
        threshold_used=FRAUD_THRESHOLD,
    )


class Payment(BaseModel):
    """Inputs of the application model (trained on synthetic data)."""
    model_config = ConfigDict(extra="forbid")

    amount: float = Field(gt=0)
    hour: int = Field(ge=0, le=23)
    txns_last_10_min: int = Field(ge=0)
    amount_ratio: float = Field(ge=0)
    new_device: bool
    foreign: bool
    category: Literal["GROCERY", "FOOD", "FASHION", "OTHER", "TRAVEL", "ELECTRONICS", "GAMBLING", "CRYPTO"]


class Factor(BaseModel):
    label: str
    impact: float


class PaymentScore(BaseModel):
    fraud_probability: float
    reasons: list[Factor]


def describe(feature: str, p: Payment) -> str:
    return {
        "amount": f"Payment amount of INR {p.amount:,.0f}",
        "hour": f"Time of day ({p.hour:02d}:00)",
        "txns_last_10_min": f"{p.txns_last_10_min} recent payments",
        "amount_ratio": f"Amount is {p.amount_ratio:.1f}x the customer average",
        "new_device": "New device",
        "foreign": "Foreign country",
        "category": f"Merchant category {p.category.title()}",
    }[feature]


@app.post("/score/transaction", response_model=PaymentScore, dependencies=[Depends(require_api_key)])
def score_payment(p: Payment):
    if not _txn_model_loaded:
        raise HTTPException(status_code=503, detail="Payment model not loaded.")
    row = np.array([[p.amount, p.hour, p.txns_last_10_min, p.amount_ratio,
                     p.new_device, p.foreign, CATEGORIES.index(p.category)]], dtype=float)
    data = xgb.DMatrix(row)
    probability = float(_txn_model.predict(data)[0])
    # Per-feature contributions in log-odds; the last column is the baseline.
    contributions = _txn_model.predict(data, pred_contribs=True)[0][:-1]
    top = sorted(zip(FEATURES, contributions), key=lambda item: item[1], reverse=True)[:3]
    return PaymentScore(
        fraud_probability=round(probability, 4),
        reasons=[Factor(label=describe(name, p), impact=round(float(value), 3))
                 for name, value in top if value > 0.1],
    )
