#!/usr/bin/env sh
# Приводит репозиторий к целевой структуре: ml-service/ml-service/* -> ml-service/*, ml-service/docs/* -> docs/*
# Запускать из КОРНЯ репозитория. Ничего не удаляет, кроме кэшей __pycache__ и опустевших каталогов.
set -e

if [ ! -d ml-service/ml-service ]; then
  echo "Каталога ml-service/ml-service нет: структура уже в порядке."
  exit 0
fi

find ml-service -name "__pycache__" -type d -prune -exec rm -rf {} + 2>/dev/null || true

mkdir -p docs
if [ -d ml-service/docs ]; then
  for f in ml-service/docs/* ml-service/docs/.[!.]*; do
    [ -e "$f" ] || continue
    [ -e "docs/$(basename "$f")" ] && { echo "КОНФЛИКТ: docs/$(basename "$f") уже есть, пропускаю $f"; continue; }
    mv "$f" docs/
  done
  rmdir ml-service/docs 2>/dev/null || echo "ml-service/docs не пуст, проверьте вручную"
fi

for f in ml-service/ml-service/* ml-service/ml-service/.[!.]*; do
  [ -e "$f" ] || continue
  name=$(basename "$f")
  if [ -e "ml-service/$name" ]; then echo "КОНФЛИКТ: ml-service/$name уже есть, пропускаю $f"; continue; fi
  mv "$f" ml-service/
done
rmdir ml-service/ml-service 2>/dev/null || echo "ml-service/ml-service не пуст, проверьте вручную"

echo "Готово. Проверьте: git status   (переносы должны определиться как rename)"
