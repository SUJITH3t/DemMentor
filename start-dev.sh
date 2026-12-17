#!/usr/bin/env bash
set -e

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "Checking PostgreSQL on localhost:5432..."
pg_isready -h localhost -p 5432 >/dev/null 2>&1 || {
  echo "PostgreSQL is not running on port 5432. Start it first (e.g., brew services start postgresql@15)."
  exit 1
}

cleanup() {
  echo ""
  echo "Stopping Den Mentor services..."
  kill $(jobs -p) 2>/dev/null || true
}
trap cleanup EXIT INT TERM

echo "Starting Backend API on http://localhost:8080 ..."
(
  cd "$ROOT_DIR/backend"
  SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/den_mentor" \
  SPRING_DATASOURCE_USERNAME="den_mentor_user" \
  SPRING_DATASOURCE_PASSWORD="den_mentor_pass" \
  mvn spring-boot:run
) &

echo "Starting Doctor Sales Website on http://localhost:5173 ..."
(cd "$ROOT_DIR/sales-website" && npm run dev) &

echo "Starting Doctor Dashboard & Super Admin on http://localhost:5174 ..."
(cd "$ROOT_DIR/doctor-dashboard" && npm run dev) &

echo ""
echo "=================================================="
echo "Den Mentor is starting up!"
echo "  Sales Website:    http://localhost:5173"
echo "  Doctor Dashboard: http://localhost:5174"
echo "  Backend Swagger:  http://localhost:8080/swagger-ui.html"
echo "  Super Admin:      admin@denmentor.com / ChangeMeSuperAdmin!123"
echo "Press Ctrl+C to stop all services."
echo "=================================================="

wait
