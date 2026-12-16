# Compilación de la app Flutter para web, con el SDK oficial de la versión del proyecto
# El SDK de Flutter para Linux solo existe para x86_64; en Mac con Apple Silicon se emula.
FROM --platform=linux/amd64 debian:bookworm-slim AS build
ARG FLUTTER_VERSION=3.50.3
RUN apt-get update && apt-get install -y --no-install-recommends curl git xz-utils unzip ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && curl -fsSL https://storage.googleapis.com/flutter_infra_release/releases/stable/linux/flutter_linux_${FLUTTER_VERSION}-stable.tar.xz \
       | tar -xJ -C /opt \
    && git config --global --add safe.directory /opt/flutter
ENV PATH="/opt/flutter/bin:${PATH}"
RUN flutter config --no-analytics && flutter precache --web

WORKDIR /src
COPY pubspec.yaml pubspec.lock ./
RUN flutter pub get
COPY . .
# Flutter fija la URL del API al compilar.
ARG API_URL=http://localhost:8080
RUN flutter build web --release --no-web-resources-cdn --dart-define=API_URL=${API_URL}

# Servido con nginx
FROM nginx:1.29-alpine
COPY --from=build /src/build/web /usr/share/nginx/html
COPY docker-nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
