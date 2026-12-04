#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")"
if [[ ! -f .env ]]; then echo "ОШИБКА: файл .env не найден"; exit 1; fi
echo "Запускаю ToxicComment Analyzer..."
docker compose up -d
echo ""
echo "Состояние контейнеров:"
docker compose ps
echo ""
echo "Открой Ports → 3000 → Open in Browser"
