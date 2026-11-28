# Fraud Dashboard

Flutter web app for analysts: sign in, see totals and a 7-day chart, search flagged cases,
approve or reject them, and (admin only) create demo transactions. It uses the Transaction API.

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
