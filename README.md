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
3. The fraud service compares the payment with the customer's history, scores it with the model and
   applies the configured rules. Any triggered rule flags it, with the reasons saved. If the model is
   unavailable, the other rules still apply.
4. An analyst approves or rejects flagged cases in the dashboard.

## Fraud rules (editable in the dashboard)

| Rule | Default | Flags when |
|---|---|---|
| High amount | 50,000 | Amount is above the limit (INR) |
| Rapid payments | 3 | Customer already made that many payments in 10 minutes |
| Unusual amount | 5x | Amount exceeds that multiple of the average (3+ approved payments) |
| New device | 10,000 | Unrecognised device and amount above the limit |
| Foreign payment | 5,000 | Country is not IN and amount above the limit |
| Model risk score | 0.25 | Model probability reaches the limit |

The application model is trained on **synthetic data** (ROC-AUC 0.918, PR-AUC 0.452; at 0.25 precision
0.47 and recall 0.46; at 0.5 precision 0.69 and recall 0.24). These show it learned the data generator,
not real-world accuracy. Rebuild the built-in model with `python src/train_transaction_model.py` in `ml-module`.
The sections about the ULB dataset below describe the separate `/score` model.

## Features

- User accounts stored with BCrypt hashes, admin and analyst roles (HTTP Basic)
- Optional single sign-on with any OpenID Connect provider (see below)
- Model retraining from analyst decisions, with a safety check and a way back to the built-in model
- Allow and block lists for customers, devices and merchants (block wins), applied before the rules
- Custom rules built in the dashboard, which can send a payment to review or reject it
- In-app alerts for flagged and rejected payments
- Instant decisions, with the Kafka queue as the fallback
- Case assignment, and evidence files (PDF, PNG, JPG, TXT, CSV) that cannot be changed or deleted
- Name screening against an editable list. The starting names are invented; this is **not** an official
  sanctions list
- Local email, phone and IP checks (throwaway email domains, invented-looking numbers, details shared
  between customers). No outside data provider is used
- Case notes that cannot be edited or deleted
- Rule replay: preview a new limit against the last 30 days (up to the latest 5,000 payments)
- Audit log of payments, reviews, rule and user changes, and failed sign-ins
- Restricted CORS and per-client rate limiting
- Search, filters, pagination, statistics, case history and one-time review decisions
- Transactional outbox, idempotent consumer, retries and a dead-letter topic
- Flyway migrations, health endpoints, metrics and Swagger UI
- Unit tests, an end-to-end test on real Kafka and PostgreSQL, and GitHub Actions

## Learning from analyst decisions

Every scored payment keeps the inputs the model saw. When an analyst approves or rejects a case, that
becomes a labelled example. On the **Model** page an admin can retrain once there are at least 20
reviewed payments (5 or more of each kind).

The new model is trained on the synthetic data plus three quarters of the reviewed payments. It is used
only if it predicts the held-back quarter better than the current model **and** stays close to the
built-in model on synthetic data. "Use built-in model" undoes it.

Limits: analysts mostly see flagged payments, so the examples are not a fair sample of all payments, and
a few dozen examples prove very little. Real use needs far more data and proper model validation.

## Single sign-on (optional)

The API signs users in through any OpenID Connect provider. A demo [Keycloak](https://www.keycloak.org)
server is included for local use.

1. Add to `.env`, with your own values:

   ```text
   SSO_ENABLED=true
   SSO_CLIENT_SECRET=a-long-random-secret
   SSO_DEMO_PASSWORD=a-password-for-the-demo-users
   KEYCLOAK_ADMIN_PASSWORD=a-password-for-keycloak
   ```

2. Run `docker compose --profile apps --profile sso up -d --build` and wait about a minute.
3. Open http://localhost:5000, choose **Sign in with company account**, and use `sso-admin` or
   `sso-analyst` with the `SSO_DEMO_PASSWORD`.

The demo realm is imported only when the Keycloak container is first created. After changing its
passwords or secret, recreate it:
`docker compose --profile sso up -d --force-recreate keycloak`.

The provider decides the role: `fraud-admin` or `fraud-analyst` in a `roles` claim of the ID token.
An outside account can never take over a local account with the same name. For another provider, set the
`SSO_*` values shown in `docker-compose.yml`. Sessions last 8 hours and end when the API restarts.
Signing out of Fraud Desk does not sign you out of the identity provider.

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

Sign in as `admin` or `analyst` with the passwords from `.env`. These create the accounts on first
start; later changes are made in the dashboard (key icon, or the Users page). If the admin password is
lost, set `APP_RESET_ADMIN_PASSWORD=true` in `.env`, restart once, then remove it.
Stop with `docker compose --profile apps down`.

## API

| Method and path | Role | Purpose |
|---|---|---|
| `GET /api/v1/auth/me` | any | Current user |
| `POST /api/v1/transactions` | admin | Create (optional `customerId`, `merchantCategory`, `deviceId`, `country`) |
| `GET /api/v1/rules` | any | List fraud rules |
| `PUT /api/v1/rules/{code}` | admin | Enable or disable a rule, change its limit |
| `GET /api/v1/rules/{code}/preview?threshold=` | any | Estimate how many recent payments a limit would flag |
| `POST /api/v1/decisions` | admin | Create a payment and return the decision in the same request (202 if queued) |
| `GET`, `POST /api/v1/custom-rules` | any / admin | Your own rules (all conditions must match) |
| `PATCH`, `DELETE /api/v1/custom-rules/{id}` | admin | Enable, disable or delete |
| `GET /api/v1/alerts?all=` | any | Alerts for flagged and rejected payments |
| `POST /api/v1/alerts/{id}/acknowledge`, `/acknowledge-all` | any | Mark alerts read |
| `PUT /api/v1/transactions/{id}/assignee` | any | Assign or unassign a case |
| `GET`, `POST /api/v1/transactions/{id}/evidence` | any | List or add evidence files (JSON, base64; 2 MB, 5 files) |
| `GET /api/v1/transactions/{id}/evidence/{evidenceId}` | any | Download a file |
| `GET`, `POST /api/v1/sanctions`, `DELETE /api/v1/sanctions/{id}` | any / admin | Screening list |
| `GET /api/v1/model`, `POST /api/v1/model/retrain`, `POST /api/v1/model/reset` | any / admin / admin | Model in use and retraining |
| `GET /api/v1/auth/sso`, `GET /sso/start`, `POST`, `DELETE /api/v1/auth/sso/session` | public / signed in to end | Single sign-on |
| `PUT /api/v1/auth/password` | any | Change your own password |
| `GET`, `POST /api/v1/users` | admin | List or add users |
| `PATCH /api/v1/users/{username}` | admin | Disable, change role or reset password |
| `GET /api/v1/lists` | any | Allow and block lists |
| `POST /api/v1/lists`, `DELETE /api/v1/lists/{id}` | admin | Add or remove a list entry |
| `GET`, `POST /api/v1/transactions/{id}/notes` | any | Case notes |
| `GET /api/v1/audit` | admin | Who did what, newest first |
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

- Both models are demonstrations. Real use needs real, authorised data and validation.
- Only INR is supported. Country and device are supplied by the caller and are not verified.
- Two fixed users and HTTP Basic suit a demo. Production needs HTTPS and an identity provider.
- Rate limiting is per instance. The outbox publisher can send duplicates if several instances run.
- Both services share one database.
- A transaction whose event ends in the dead-letter topic stays `PENDING` until it is replayed.
