#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_ROOT"

export BACKEND_PORT="${BACKEND_PORT:-18081}"
export FRONTEND_PORT="${FRONTEND_PORT:-14200}"

usage() {
  cat <<'HELP'
Usage: ./dev.sh <command> [service]

  up       Start the full stack with existing images
  rebuild  Rebuild images and start the full stack
  status   Show the four containers and their ports
  check    Check the frontend and backend HTTP endpoints
  logs     Follow logs for all services or one service
  down     Stop the stack, keeping database data

Override the host ports with BACKEND_PORT and FRONTEND_PORT if needed.
HELP
}

require_docker() {
  if ! command -v docker >/dev/null 2>&1; then
    echo "Docker is not installed or is not on PATH." >&2
    exit 1
  fi
  if ! docker info >/dev/null 2>&1; then
    echo "Docker is not running or this user cannot access its socket." >&2
    exit 1
  fi
  if ! docker compose version >/dev/null 2>&1; then
    echo "Docker Compose is unavailable." >&2
    exit 1
  fi
  if [[ ! -f .env ]]; then
    echo "Missing .env. Copy .env.example to .env and set local secrets." >&2
    exit 1
  fi
}

wait_for_http() {
  local label="$1"
  local address="$2"
  local attempt
  for attempt in {1..30}; do
    if curl --fail --silent --output /dev/null "$address"; then
      echo "$label is ready: $address"
      return 0
    fi
    sleep 1
  done
  echo "$label did not become ready: $address" >&2
  return 1
}

check_http() {
  if ! command -v curl >/dev/null 2>&1; then
    echo "curl is needed to check the HTTP endpoints." >&2
    exit 1
  fi
  wait_for_http "Frontend" "http://127.0.0.1:${FRONTEND_PORT}/"
  wait_for_http "Backend API docs" "http://127.0.0.1:${BACKEND_PORT}/v3/api-docs"
}

case "${1:-help}" in
  up)
    require_docker
    docker compose config --quiet
    docker compose up -d --wait
    check_http
    ;;
  rebuild)
    require_docker
    docker compose config --quiet
    docker compose up -d --build --wait
    check_http
    ;;
  status)
    require_docker
    docker compose ps
    ;;
  check)
    require_docker
    check_http
    ;;
  logs)
    require_docker
    docker compose logs --tail=100 --follow "${@:2}"
    ;;
  down)
    require_docker
    docker compose down
    echo "Containers stopped. PostgreSQL data remains in the named volume."
    ;;
  help|-h|--help)
    usage
    ;;
  *)
    usage >&2
    exit 2
    ;;
esac
