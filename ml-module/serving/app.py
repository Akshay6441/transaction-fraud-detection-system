import hmac
import os
from contextlib import asynccontextmanager

import xgboost as xgb
from fastapi import Depends, FastAPI, Header, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, ConfigDict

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


_model = xgb.XGBClassifier()
_model_loaded = False


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Load the XGBoost model once at startup; clean up (if needed) on shutdown."""
    global _model_loaded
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
