# ML Module

Trains the XGBoost fraud model and serves it with FastAPI. Use Python 3.11.

## Structure

- `data/` - gitignored; place `creditcard.csv` here
- `src/` - training script
- `outputs/` - gitignored; model, metrics and plots
- `serving/` - FastAPI app, Dockerfiles, tests and the served `model.json`

## Train

From `ml-module/`:

```bash
python -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate
pip install -r requirements.txt
python src/train_fraud_model.py --data data/creditcard.csv
```

To serve the new model, copy `outputs/model.json` to `serving/model.json`.

## Serve

From `ml-module/serving/`:

```bash
pip install -r requirements.txt
uvicorn app:app --port 8000
```

Interactive API docs: http://localhost:8000/docs

| Variable | Default | Purpose |
|---|---|---|
| `MODEL_PATH` | `model.json` next to `app.py` | Model file |
| `FRAUD_THRESHOLD` | `0.5` | Probability at which `is_fraud` is true |
| `CORS_ALLOW_ORIGINS` | `http://localhost:5000` | Comma-separated allowed browser origins |
| `API_KEY` | empty (open) | When set, `/score` requires the `X-API-Key` header |

## Test

```bash
pip install -r requirements-dev.txt
pytest tests
```

## Two models

| Model | Endpoint | Used by the app | Data |
|---|---|---|---|
| `model_txn.json` | `/score/transaction` | Yes | Synthetic payments (`src/train_transaction_model.py`) |
| `model.json` | `/score` | No | ULB card dataset (`src/train_fraud_model.py`) |

The synthetic model's metrics only show that it learned the data generator, not real-world accuracy.
