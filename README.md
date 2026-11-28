# Transaction Fraud Detection System

An end-to-end transaction fraud detection platform combining **Spring Boot microservices, Apache Kafka, XGBoost machine learning, FastAPI, AWS Lambda, Docker, PostgreSQL, and Flutter**.

The system separates transaction ingestion from fraud analysis using an event-driven architecture. Transactions are persisted and published to Kafka, where a downstream fraud-check service processes them asynchronously. The ML module provides an XGBoost-based fraud prediction pipeline and exposes trained-model predictions through a FastAPI service.

---

## Architecture

```text
┌──────────────┐      REST       ┌──────────────────────────┐
│    Client    │ ──────────────▶ │  Transaction API Service │
└──────────────┘                 │      Spring Boot         │
                                 └────────────┬─────────────┘
                                              │
                              ┌───────────────┴───────────────┐
                              │                               │
                              ▼                               ▼
                       ┌─────────────┐                  ┌─────────────┐
                       │ PostgreSQL  │                  │    Kafka    │
                       │ Transactions│                  │ transaction │
                       └──────┬──────┘                  │    events   │
                              │                         └──────┬──────┘
                              │                                │
                              │                                ▼
                              │                  ┌────────────────────────┐
                              │                  │   Fraud Check Service  │
                              │                  │      Spring Boot       │
                              │                  └───────────┬────────────┘
                              │                              │
                              └──────────────┬───────────────┘
                                             ▼
                                      Transaction Status


                 ┌──────────────────────────────────────────┐
                 │              ML MODULE                   │
                 │                                          │
                 │  Credit Card Dataset                     │
                 │          ↓                               │
                 │  Data Preparation / Stratified Split     │
                 │          ↓                               │
                 │  Logistic Regression Baseline            │
                 │          ↓                               │
                 │  XGBoost Fraud Classifier                │
                 │          ↓                               │
                 │  PR-AUC / Precision / Recall / F1       │
                 │          ↓                               │
                 │  SHAP Explainability                     │
                 │          ↓                               │
                 │  FastAPI Prediction Service              │
                 │          ↓                               │
                 │  Docker → AWS Lambda / API Gateway       │
                 └──────────────────────────────────────────┘

  Flutter Dashboard ──▶ FastAPI /score (ML module)
```

---

## Key Features

* Event-driven transaction processing using **Apache Kafka**
* Independently deployable **Spring Boot microservices**
* PostgreSQL transaction persistence
* XGBoost-based fraud detection model
* Logistic Regression baseline for model comparison
* Class-imbalance handling using `scale_pos_weight`
* Evaluation using **PR-AUC, ROC-AUC, precision, recall, and F1-score**
* Precision-recall and confusion-matrix visualizations
* **SHAP**-based model explainability
* FastAPI REST API for real-time fraud scoring
* Dockerized ML serving application
* AWS Lambda deployment using Amazon ECR and API Gateway
* Flutter dashboard for reviewing flagged transactions and fraud scores

---

# Project Structure

```text
transaction-fraud-detection-system/
│
├── transaction-api-service/
│   └── Spring Boot REST API
│
├── fraud-check-service/
│   └── Spring Boot Kafka consumer
│
├── ml-module/
│   ├── src/
│   │   └── train_fraud_model.py
│   │
│   ├── serving/
│   │   ├── app.py
│   │   ├── lambda_handler.py
│   │   ├── Dockerfile
│   │   ├── model.json
│   │   └── requirements.txt
│   │
│   └── README.md
│
├── fraud_dashboard/
│   └── Flutter fraud review dashboard
│
├── docker-compose.yml
└── README.md
```

---

# 1. Transaction API Service

The `transaction-api-service` is the entry point for transaction requests.

### Responsibilities

* Expose REST endpoints for transactions
* Validate incoming transaction data
* Store transactions in PostgreSQL
* Initially mark transactions as `PENDING`
* Publish transaction events to Kafka
* Return a response without waiting for downstream fraud processing

### Technology

* Java 17
* Spring Boot
* Spring Data JPA
* PostgreSQL
* Apache Kafka
* Maven

---

# 2. Fraud Check Service

The `fraud-check-service` is an independently deployable Spring Boot application that consumes transaction events from Kafka.

### Responsibilities

* Consume transaction events
* Process transactions asynchronously
* Apply fraud-check logic
* Update the transaction status

In the current microservices demo, transactions above **₹50,000** are flagged for review.

This service does not expose REST endpoints and does not make direct HTTP calls to the transaction API service.

### Why Kafka?

The asynchronous design allows the transaction API to respond quickly without waiting for downstream fraud processing.

```text
Transaction API
      │
      │ publish event
      ▼
    Kafka
      │
      │ consume event
      ▼
Fraud Check Service
```

---

# 3. Machine Learning Module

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

# 4. Model Training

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

# 5. Model Evaluation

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

# 6. Explainability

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

---

# 7. FastAPI Prediction Service

The trained XGBoost model is served through FastAPI.

The serving application is located at:

```text
ml-module/serving/app.py
```

The API exposes:

```text
GET  /health
POST /score
```

### Health Check

```bash
curl http://localhost:8000/health
```

### Fraud Scoring

The `/score` endpoint accepts transaction features and returns a fraud probability and fraud decision.

Example:

```json
{
  "Time": 406,
  "Amount": 149.62,
  "V1": -1.3598,
  "V2": -0.0727,
  "V3": 2.5363
}
```

The complete request includes the dataset features required by the model, including `Time`, `Amount`, and `V1` through `V28`.

A response contains the model's fraud probability and prediction decision.

---

# 8. Docker

The FastAPI serving application can be containerized using Docker.

Build the image:

```bash
cd ml-module/serving

docker build -f Dockerfile.local -t fraud-detection-api .
```

Run the container:

```bash
docker run -p 8000:8000 fraud-detection-api
```

The API is then available at:

```text
http://localhost:8000
```

---

`Dockerfile.local` runs a normal web server. The default `Dockerfile` builds the AWS Lambda image.

---

# 9. AWS Deployment

The ML serving application includes an AWS Lambda handler using **Mangum**, allowing the FastAPI application to run in a serverless environment.

Deployment architecture:

```text
Client
  │
  ▼
API Gateway
  │
  ▼
AWS Lambda
  │
  ▼
FastAPI
  │
  ▼
XGBoost Model
```

The containerized application can be stored in **Amazon ECR** and deployed to AWS Lambda.

The Lambda handler is located at:

```text
ml-module/serving/lambda_handler.py
```

---

# 10. Flutter Fraud Dashboard

The repository also contains a Flutter-based fraud dashboard:

```text
fraud_dashboard/
```

The dashboard is designed as a fraud case-review interface for visualizing flagged transactions and fraud scores.

It sends demo cases to the FastAPI `/score` endpoint. It does not read from the Spring Boot transaction API. See `fraud_dashboard/README.md` for setup.

---

# 11. Running the Microservices

## Prerequisites

Install:

* Java 17
* Maven
* Docker Desktop

Verify:

```bash
java -version
mvn -version
docker --version
```

---

## Start Kafka and PostgreSQL

From the project root:

```bash
docker-compose up -d
```

Wait for Kafka and PostgreSQL to finish starting.

---

## Start Transaction API Service

Open a terminal:

```bash
cd transaction-api-service
mvn spring-boot:run
```

The API runs on:

```text
http://localhost:8080
```

---

## Start Fraud Check Service

Open a second terminal:

```bash
cd fraud-check-service
mvn spring-boot:run
```

The service runs as a Kafka consumer and processes transaction events in the background.

---

# 12. Test a Transaction

Send a transaction:

```bash
curl -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "cardHolderName": "Akshay",
    "merchantName": "Diwali Bazaar Store",
    "amount": 75000,
    "currency": "INR"
  }'
```

The transaction is initially stored as:

```text
PENDING
```

The API publishes a transaction event to Kafka.

The fraud-check service consumes the event and applies the fraud rule.

For the current demo:

```text
Amount > ₹50,000
        ↓
FLAGGED_FOR_REVIEW
```

Check the transaction:

```bash
curl http://localhost:8080/api/v1/transactions/{id}
```

## Review flagged transactions

List the cases waiting for review:

```bash
curl "http://localhost:8080/api/v1/transactions?status=FLAGGED_FOR_REVIEW"
```

Approve or reject one:

```bash
curl -X PATCH http://localhost:8080/api/v1/transactions/{id}/review \
  -H "Content-Type: application/json" \
  -d '{"decision": "APPROVED"}'
```

`decision` is `APPROVED` or `REJECTED`. A transaction that is not flagged returns `409 Conflict`.
This endpoint has no authentication yet, so do not expose it publicly.

---

# 13. Run Tests

Transaction API:

```bash
cd transaction-api-service
mvn test
```

Fraud Check Service:

```bash
cd fraud-check-service
mvn test
```

---

# 14. Stop the Infrastructure

Stop Kafka and PostgreSQL:

```bash
docker-compose down
```

Stop the Spring Boot services with:

```text
Ctrl + C
```

---

# Technology Stack

| Category         | Technologies                        |
| ---------------- | ----------------------------------- |
| Backend          | Java, Spring Boot, Python, FastAPI  |
| Machine Learning | XGBoost, Scikit-learn, SHAP         |
| Data Processing  | Pandas, NumPy                       |
| Messaging        | Apache Kafka                        |
| Database         | PostgreSQL                          |
| Frontend         | Flutter                             |
| Cloud            | AWS Lambda, Amazon ECR, API Gateway |
| DevOps           | Docker, Docker Compose              |
| Build Tools      | Maven                               |
| API              | REST                                |

---

# Design Decisions

## Why asynchronous processing?

Fraud checks can involve additional processing and should not necessarily block the initial transaction request.

Kafka allows the transaction API to publish an event and return quickly while the downstream fraud service processes the event asynchronously.

## Why is PostgreSQL shared?

For this demonstration, both services use the same PostgreSQL database to keep the implementation simple.

A stricter microservices architecture would give each service its own database and communicate through APIs or additional events.

This project intentionally keeps the shared database as a simplification while demonstrating the important event-driven communication pattern.

## Why use PR-AUC?

The dataset contains a very small percentage of fraudulent transactions.

A model that predicts almost every transaction as legitimate can achieve extremely high accuracy while still being poor at detecting fraud.

PR-AUC therefore provides a more meaningful measurement of performance on the minority fraud class.

## Why XGBoost?

XGBoost provides strong performance on structured/tabular data and supports class-imbalance handling through `scale_pos_weight`.

A Logistic Regression model is also trained as a baseline to provide a simpler reference point.

---

# Future Improvements

Potential improvements include:

* Replace the rule-based fraud-check service with the deployed ML scoring service.
* Give each microservice its own database.
* Introduce Avro or Protobuf schemas with a schema registry for Kafka events.
* Add authentication and authorization to the prediction API.
* Add model versioning and monitoring.
* Add automated ML retraining pipelines.
* Add Kafka dead-letter queues for failed events.
* Add Prometheus/Grafana monitoring for the microservices.
* Deploy the complete event-driven system to AWS.

---
