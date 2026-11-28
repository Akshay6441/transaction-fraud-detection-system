# Transaction Fraud Detection System

A fraud case-management demo: Spring Boot services, Kafka, PostgreSQL, an XGBoost model served
with FastAPI, and a Flutter web dashboard for analysts.

## Architecture

```text
Flutter web ──REST + login──▶ Transaction API ──▶ PostgreSQL (transactions + outbox)
                                    │                         ▲
                                    ▼ outbox publisher        │ decision
                                  Kafka ───────────▶ Fraud Check Service ──▶ ML API (/score)
                                    ▲                         │
                                    └── transaction-events.DLT ◀── failed events
```

1. An admin submits a transaction. It is saved as `PENDING` together with an outbox event.
2. The publisher sends the event to Kafka, retrying until the broker confirms it.
3. The fraud service flags it if the amount is above 50,000 **or** the model marks it as fraud.
   The model is used only when `Time` and `V1`-`V28` are supplied; if it is unavailable, the rule applies.
4. An analyst approves or rejects flagged cases in the dashboard.

## Features

- Analyst and admin roles (HTTP Basic), restricted CORS and per-client rate limiting
- Search, filters, pagination, statistics, case history and one-time review decisions
- Transactional outbox, idempotent consumer, retries and a dead-letter topic
- Flyway migrations, health endpoints, metrics and Swagger UI
- Unit tests, an end-to-end test on real Kafka and PostgreSQL, and GitHub Actions

## Quick start

Requires Docker with Compose. The first build can take several minutes.

```bash
cp .env.example .env      # PowerShell: Copy-Item .env.example .env
```

Change the passwords in `.env`, then:

```bash
docker compose --profile apps up -d --build
```

| Service | Address |
|---|---|
| Dashboard | http://localhost:5000 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| API health | http://localhost:8080/actuator/health |
| ML API docs | http://localhost:8000/docs |

Sign in as `admin` or `analyst` with the passwords from `.env`.
Stop with `docker compose --profile apps down`.

## API

| Method and path | Role | Purpose |
|---|---|---|
| `GET /api/v1/auth/me` | any | Current user |
| `POST /api/v1/transactions` | admin | Create (optional `features`) |
| `GET /api/v1/transactions/search?status=&q=&page=&size=` | any | Search with pagination |
| `GET /api/v1/transactions/stats` | any | Dashboard totals |
| `GET /api/v1/transactions/{id}` | any | Case detail |
| `PATCH /api/v1/transactions/{id}/review` | any | `APPROVED` or `REJECTED`, optional `note` |
| `GET /actuator/metrics` | admin | Metrics |

```bash
curl -u admin:YOUR_PASSWORD -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{"cardHolderName":"Akshay","merchantName":"Diwali Bazaar","amount":75000,"currency":"INR"}'
```

## Run services without Docker images

Install Java 17 and Maven, run `docker compose up -d` for Kafka and PostgreSQL, then
`mvn spring-boot:run` in `transaction-api-service` and `fraud-check-service`.
Temporary passwords are logged if `APP_ADMIN_PASSWORD` and `APP_ANALYST_PASSWORD` are not set.
For the model, see [ml-module/README.md](ml-module/README.md).

## Tests

```bash
mvn test                          # in each Java service
pytest tests                      # in ml-module/serving
python scripts/e2e_test.py        # full stack running, APP_*_PASSWORD variables set
```

Run the end-to-end test only on a fresh database; it expects exact search counts.

## Machine Learning Module

The `ml-module` contains the machine learning pipeline used for fraud detection.

The model is trained using the **Credit Card Fraud Detection dataset from ULB/Kaggle**, containing more than **284K transactions** with a highly imbalanced fraud class.

Dataset:

https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud

Place the downloaded dataset at:

```text
ml-module/data/creditcard.csv
```

The dataset itself is not committed to the repository.

---

## ML Pipeline

```text
Credit Card Transactions
          │
          ▼
      Load Dataset
          │
          ▼
   Stratified Train/Test Split
          │
          ├───────────────┐
          ▼               ▼
Logistic Regression    XGBoost
   Baseline             Model
                          │
                          ▼
                Class Imbalance Handling
                  scale_pos_weight
                          │
                          ▼
                    Model Evaluation
                          │
          ┌───────────────┼───────────────┐
          ▼               ▼               ▼
        PR-AUC         Precision        Recall
          │               │               │
          └───────────────┼───────────────┘
                          ▼
                    SHAP Explainability
                          │
                          ▼
                    model.json
```

---

## Model Training

The training script is located at:

```text
ml-module/src/train_fraud_model.py
```

Run:

```bash
cd ml-module
pip install -r requirements.txt
python src/train_fraud_model.py --data data/creditcard.csv
```

The training pipeline:

1. Loads the transaction dataset using Pandas.
2. Separates the target `Class` column.
3. Performs a stratified 80/20 train-test split.
4. Trains a Logistic Regression baseline.
5. Trains the main XGBoost classifier.
6. Handles severe class imbalance using `scale_pos_weight`.
7. Calculates fraud-focused evaluation metrics.
8. Generates model evaluation plots.
9. Generates SHAP feature-importance visualizations.
10. Saves the trained XGBoost model as `model.json`.

---

## Model Evaluation

Because fraudulent transactions represent a very small fraction of the dataset, accuracy is not used as the primary performance metric.

The system evaluates:

* ROC-AUC
* **PR-AUC**
* Fraud precision
* Fraud recall
* Fraud F1-score
* Confusion matrix
* Precision-recall curve

PR-AUC is particularly useful for this problem because it focuses on the performance of the rare positive class.

The trained model can be evaluated against the Logistic Regression baseline to compare performance.

---

## Explainability

The project uses **SHAP** to provide model explainability.

A SHAP summary plot is generated to show which transaction features have the greatest influence on fraud predictions.

Generated artifacts include:

```text
outputs/
├── model.json
├── metrics.json
├── confusion_matrix.png
├── precision_recall_curve.png
└── shap_summary.png
```

The `outputs/` directory is intentionally excluded from version control.

## AWS Deployment

`ml-module/serving/Dockerfile` builds an AWS Lambda image (Mangum, Amazon ECR, API Gateway).
Set `API_KEY` on the function to protect `/score`.

## Limitations

- The model was designed for the ULB dataset's anonymised features (amounts in EUR). Supplying sample
  features with rupee amounts demonstrates integration, not real fraud detection.
- Two fixed users and HTTP Basic suit a demo. Production needs HTTPS and an identity provider.
- Rate limiting is per instance. The outbox publisher can send duplicates if several instances run.
- Both services share one database.
- A transaction whose event ends in the dead-letter topic stays `PENDING` until it is replayed.
