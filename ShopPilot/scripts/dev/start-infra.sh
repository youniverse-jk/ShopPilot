#!/bin/sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
cd "${PROJECT_DIR}"

if [ ! -f .env ]; then
  echo "Missing .env. Run: cp .env.example .env, then replace placeholder secrets." >&2
  exit 1
fi

docker compose up -d mysql redis qdrant
docker compose ps

