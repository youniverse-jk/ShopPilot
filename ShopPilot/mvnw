#!/bin/sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

if ! command -v docker >/dev/null 2>&1; then
  echo "Maven is unavailable. Install Maven 3.9+ or Docker Desktop." >&2
  exit 1
fi

mkdir -p "${PROJECT_DIR}/.cache/maven"

exec docker run --rm \
  --user "$(id -u):$(id -g)" \
  --env MAVEN_CONFIG=/tmp/m2 \
  --volume "${PROJECT_DIR}:/workspace" \
  --volume "${PROJECT_DIR}/.cache/maven:/tmp/m2" \
  --workdir /workspace \
  maven:3.9.12-eclipse-temurin-17 \
  mvn -Dmaven.repo.local=/tmp/m2 "$@"
