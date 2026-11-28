# Builds the Flutter web app and serves it with nginx
FROM debian:bookworm-slim AS build
RUN apt-get update && apt-get install -y --no-install-recommends ca-certificates curl git unzip xz-utils \
    && rm -rf /var/lib/apt/lists/*
RUN git clone --depth 1 --branch stable https://github.com/flutter/flutter.git /opt/flutter
ENV PATH="/opt/flutter/bin:${PATH}"
WORKDIR /app
COPY pubspec.yaml ./
COPY lib ./lib
RUN flutter create --platforms=web --project-name fraud_dashboard . && flutter pub get
ARG API_URL=http://localhost:8080
RUN flutter build web --release --dart-define=API_URL=${API_URL}

FROM nginx:1.27-alpine
COPY --from=build /app/build/web /usr/share/nginx/html
