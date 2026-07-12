#!/usr/bin/env zsh
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
RUN_DIR="$ROOT_DIR/.run"
LOG_DIR="$ROOT_DIR/logs"
BACKEND_PID_FILE="$RUN_DIR/backend.pid"
FRONTEND_PID_FILE="$RUN_DIR/frontend.pid"
APP_URL="http://localhost:3000"
API_URL="http://localhost:9090/api"

usage() {
  cat <<'HELP'
Usage:
  ./run-app.sh            Start the full Docker app and open Chrome
  ./run-app.sh start      Start the full Docker app and open Chrome
  ./run-app.sh stop       Stop Docker backend/frontend
  ./run-app.sh restart    Restart Docker backend/frontend
  ./run-app.sh status     Show Docker service status
  ./run-app.sh logs       Follow Docker backend/frontend logs
  ./run-app.sh down       Stop all Docker services

The script runs one consistent local stack:
  - Angular/Nginx frontend on http://localhost:3000
  - Spring Boot backend on http://localhost:9090/api
  - PostgreSQL on localhost:5433
HELP
}

require_command() {
  local command_name="$1"
  if ! command -v "$command_name" >/dev/null 2>&1; then
    echo "Missing required command: $command_name"
    exit 1
  fi
}

is_running() {
  local pid_file="$1"
  [[ -f "$pid_file" ]] || return 1
  local pid
  pid="$(cat "$pid_file" 2>/dev/null || true)"
  [[ -n "$pid" ]] || return 1
  kill -0 "$pid" >/dev/null 2>&1
}

pid_value() {
  local pid_file="$1"
  [[ -f "$pid_file" ]] && cat "$pid_file" || true
}

port_in_use() {
  local port="$1"
  command -v lsof >/dev/null 2>&1 && lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null 2>&1
}

show_port_owner() {
  local port="$1"
  if command -v lsof >/dev/null 2>&1; then
    lsof -nP -iTCP:"$port" -sTCP:LISTEN || true
  fi
}

prepare_dirs() {
  mkdir -p "$RUN_DIR" "$LOG_DIR"
}

wait_for_url() {
  local label="$1"
  local url="$2"
  local timeout_seconds="${3:-120}"
  local start_time
  start_time="$(date +%s)"

  printf "Waiting for %s" "$label"
  while true; do
    if curl -sS "$url" >/dev/null 2>&1; then
      echo " ready"
      return
    fi

    if (( $(date +%s) - start_time > timeout_seconds )); then
      echo ""
      echo "$label did not respond at $url within ${timeout_seconds}s."
      echo "Run ./run-app.sh logs to inspect backend/frontend logs."
      exit 1
    fi

    printf "."
    sleep 2
  done
}

open_browser() {
  if command -v open >/dev/null 2>&1; then
    open -a "Google Chrome" "$APP_URL" >/dev/null 2>&1 || open "$APP_URL" >/dev/null 2>&1 || true
  else
    echo "Open this URL in Chrome: $APP_URL"
  fi
}

start_all() {
  require_command docker
  require_command curl
  prepare_dirs
  stop_local

  echo "Starting Itinerary Builder Docker stack..."
  docker compose up -d --build postgres opensearch mailhog backend frontend
  wait_for_url "backend" "http://localhost:9090/api/health" 120
  wait_for_url "frontend" "$APP_URL" 120
  open_browser

  echo ""
  echo "Itinerary Builder is running."
  echo "Frontend: $APP_URL"
  echo "Backend:  $API_URL"
  echo "MailHog:  http://localhost:8082"
  echo ""
  echo "Login:"
  echo "  agent1@itinerary.local / Agent123!"
  echo "  superadmin@itinerary.local / ChangeMe123!"
  echo ""
  echo "Useful commands:"
  echo "  ./run-app.sh stop"
  echo "  ./run-app.sh logs"
  echo "  ./run-app.sh status"
}

stop_process() {
  local pid_file="$1"
  local label="$2"

  if ! is_running "$pid_file"; then
    rm -f "$pid_file"
    echo "$label is not running."
    return
  fi

  local pid
  pid="$(pid_value "$pid_file")"
  echo "Stopping $label..."
  kill "$pid" >/dev/null 2>&1 || true

  for _ in {1..20}; do
    if ! kill -0 "$pid" >/dev/null 2>&1; then
      rm -f "$pid_file"
      echo "$label stopped."
      return
    fi
    sleep 1
  done

  kill -9 "$pid" >/dev/null 2>&1 || true
  rm -f "$pid_file"
  echo "$label stopped."
}

stop_local() {
  stop_process "$FRONTEND_PID_FILE" "Frontend"
  stop_process "$BACKEND_PID_FILE" "Backend"
}

stop_docker_app() {
  stop_local
  require_command docker
  echo "Stopping Docker backend/frontend..."
  docker compose stop backend frontend
}

down_all() {
  stop_local
  require_command docker
  echo "Stopping all Docker services..."
  docker compose stop backend frontend postgres opensearch mailhog
}

status() {
  echo "Expected ports:"
  echo "  Frontend: $APP_URL"
  echo "  Backend:  $API_URL"
  echo ""
  echo "Docker services:"
  docker compose ps
  echo ""
  echo "Port owners:"
  show_port_owner 3000
  show_port_owner 9090
}

follow_logs() {
  require_command docker
  docker compose logs -f backend frontend
}

case "${1:-start}" in
  start)
    start_all
    ;;
  stop)
    stop_docker_app
    ;;
  restart)
    stop_docker_app
    start_all
    ;;
  status)
    status
    ;;
  logs)
    follow_logs
    ;;
  down)
    down_all
    ;;
  -h|--help|help)
    usage
    ;;
  *)
    usage
    exit 1
    ;;
esac
