# Fraud Dashboard

Flutter case-review screen that scores demo transactions with the FastAPI `/score` endpoint.
It does not read from the Spring Boot transaction API.

## Run

Requires Flutter 3.27 or later. The platform folders are not committed, so generate them once:

```bash
cd fraud_dashboard
flutter create --platforms=web,android .
```

If this creates `test/widget_test.dart`, delete it (it tests the default counter app).

```bash
flutter pub get
flutter run -d chrome
```

To use a local scoring API:

```bash
flutter run -d chrome --dart-define=FRAUD_API_URL=http://localhost:8000
```

On an Android emulator, use `http://10.0.2.2:8000`. Plain HTTP and release builds need extra
Android manifest settings (`usesCleartextTraffic` for HTTP, the `INTERNET` permission for release).

A deployed API must be redeployed with the CORS change before the web build can call it.

## Test

```bash
flutter test
```
