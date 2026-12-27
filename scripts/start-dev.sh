#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
echo "==> Starting Smart Student Management System..."

echo "1/4 Starting PostgreSQL via Docker..."
(cd "$ROOT" && docker compose up -d postgres)

echo "2/4 Waiting for PostgreSQL to become healthy..."
for i in $(seq 1 30); do
  if docker exec ssms-postgres pg_isready -U "${POSTGRES_USER:-ssms_user}" -d "${POSTGRES_DB:-smart_student_management}" >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

echo "3/4 Installing frontend dependencies (if needed)..."
if [ ! -d "$ROOT/frontend/node_modules" ]; then
  (cd "$ROOT/frontend" && npm install)
fi

echo "4/4 Starting Spring Boot backend (port 8080) and Vite frontend (port 5173)..."
(cd "$ROOT/backend" && mvn spring-boot:run) &
BACK_PID=$!

(cd "$ROOT/frontend" && npm run dev) &
FRONT_PID=$!

trap 'echo ""; echo "Stopping dev servers..."; kill $BACK_PID $FRONT_PID 2>/dev/null || true' INT TERM

echo ""
echo "  Frontend : http://localhost:5173"
echo "  Backend  : http://localhost:8080/api/v1"
echo "  Swagger  : http://localhost:8080/swagger-ui.html"
echo "  Press Ctrl+C to stop both servers."
echo ""
wait
