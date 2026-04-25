#!/bin/bash
set -e

echo "==> Testes do order-service..."
cd order-service
./gradlew test --no-daemon
cd ..

echo "==> Testes do notification-service..."
cd notification-service
./gradlew test --no-daemon
cd ..

echo "==> Todos os testes passaram. A subir containers..."
docker-compose up --build "$@"
