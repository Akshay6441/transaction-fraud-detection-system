# Amex Transaction System — Two-Service Microservices Demo

Two independently deployable Spring Boot services that communicate **only
through Kafka** — no direct HTTP calls between them, no shared code at
runtime. This is the pattern used in real payments systems: an API service
that responds fast, and a separate downstream service that does slower
processing asynchronously.

```
                          ┌────────────────────────┐
   Client ──POST──▶       │  transaction-api-service │──save──▶ PostgreSQL
                          │       (port 8080)        │           (transactions)
                          └────────────┬─────────────┘               ▲
                                       │ publish                     │
                                       ▼                             │
                              Kafka topic:                           │
                            "transaction-events"                     │
                                       │                             │
                                       ▼                             │
                          ┌────────────────────────┐                 │
                          │   fraud-check-service    │──update status─┘
                          │       (port 8081)        │
                          └────────────────────────┘
```

- **transaction-api-service** — owns the REST API and the database schema.
  Accepts a transaction, saves it as `PENDING`, publishes an event, and
  returns immediately.
- **fraud-check-service** — a completely separate Spring Boot app. It only
  knows how to: consume from Kafka, apply a fraud rule, and update the
  transaction's status. It has no REST endpoints and no idea the API
  service exists — it just listens to the topic.

They share one PostgreSQL database in this demo (simplest way to avoid
building a second API just to update a status field), but they never call
each other directly. That shared-DB choice is a deliberate trade-off worth
being able to explain in an interview: the "purer" microservices version
would give fraud-check-service its own database and have it call back to
the API service over REST/gRPC to update status — more correct, but more
moving parts than this demo needs.

## Prerequisites (install these once)

1. **Java 17** — check with `java -version`
2. **Maven** — check with `mvn -version` (or use the included `mvnw` wrapper if present, otherwise install Maven)
3. **Docker Desktop** — needed to run Kafka + Postgres locally

## How to run it, step by step

**1. Unzip the project** and open a terminal in the `amex-transaction-system` folder.

**2. Start Kafka + Postgres** (from the top-level folder, where `docker-compose.yml` lives):

```bash
docker-compose up -d
```

Wait ~15-20 seconds for Kafka to finish starting on first run.

**3. Start the API service** — open a terminal in `transaction-api-service/`:

```bash
cd transaction-api-service
mvn spring-boot:run
```

Leave this running. It listens on `http://localhost:8080`.

**4. Start the fraud-check service** — open a **second, separate terminal** in `fraud-check-service/`:

```bash
cd fraud-check-service
mvn spring-boot:run
```

Leave this running too. It listens on `http://localhost:8081` (though it has
no endpoints — it's purely a Kafka consumer working in the background).

You now have two independent JVM processes running side by side, talking
only through Kafka. This is the part worth screen-recording or screenshotting
for your portfolio/README — two terminals, two services, one event stream.

**5. Test it** — from a third terminal:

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

Copy the `id` from the response, then check its status a moment later:

```bash
curl http://localhost:8080/api/v1/transactions/{id}
```

You should see it flip from `PENDING` to `FLAGGED_FOR_REVIEW` (amounts over
50,000 are flagged) — and you'll see log lines in the **fraud-check-service**
terminal showing it consumed the event and made the decision, completely
separately from the API service.

**6. Run the tests for each service:**

```bash
cd transaction-api-service && mvn test
cd ../fraud-check-service && mvn test
```

**7. Stop everything when done:**

```bash
docker-compose down
```

(Ctrl+C in each service's terminal to stop the Spring Boot apps.)

## Pushing to GitHub

Push the whole `amex-transaction-system` folder as one repo with this README
at the root — it reads clearly as "two services, one event contract,"
which is the story you want to tell in an interview.

## Talking points for interviews

- Why async: the API responds immediately instead of blocking on fraud
  checks — same reasoning real payment systems use to keep checkout fast.
- Why one shared DB here (a deliberate simplification) vs. the "correct"
  version (separate DB per service + a callback API) — be ready to describe
  both and why you chose the simpler one for this demo.
- The event contract (`TransactionEvent`) is duplicated in both services on
  purpose — in production this would be a shared schema (Avro/Protobuf +
  schema registry) so both sides can't drift out of sync silently.
