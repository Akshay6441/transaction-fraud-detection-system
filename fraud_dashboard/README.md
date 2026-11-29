# Fraud Dashboard

Flutter web app: sign in, view the overview, review flagged cases with the reasons for each decision,
see or change fraud rules, and (admin only) create test payments. It uses the Transaction API.

## Run with Docker

From the repository root, `docker compose --profile apps up -d --build`, then open http://localhost:5000.

## Run for development

Requires Flutter 3.27 or later. Start the backend first.

```bash
cd fraud_dashboard
flutter create --platforms=web --project-name fraud_dashboard .
```

Delete the generated `test/widget_test.dart`, then:

```bash
flutter pub get
flutter run -d chrome --web-port 5000
```

Port 5000 matches the API's default allowed origin. Use `--dart-define=API_URL=...` for another API.

## Test

```bash
flutter test
```
