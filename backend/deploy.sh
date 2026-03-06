#!/bin/bash
# Запуск backend на VPS. Запускать на сервере в каталоге backend (где лежит docker-compose.yml).
set -e
cd "$(dirname "$0")"
echo "Build and start on port 7878..."
docker compose up -d --build
echo "Check: curl -s http://127.0.0.1:7878/health"
curl -s http://127.0.0.1:7878/health && echo "" || true
