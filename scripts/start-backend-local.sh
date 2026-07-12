#!/usr/bin/env zsh
set -euo pipefail

cd "$(dirname "$0")/../backend"

export DB_URL="${DB_URL:-jdbc:postgresql://localhost:5433/itinerary_builder}"
export DB_USERNAME="${DB_USERNAME:-itinerary}"
export DB_PASSWORD="${DB_PASSWORD:-itinerary}"
export JWT_SECRET="${JWT_SECRET:-change-this-development-secret-change-this-development-secret}"
export SUPER_ADMIN_EMAIL="${SUPER_ADMIN_EMAIL:-superadmin@itinerary.local}"
export SUPER_ADMIN_PASSWORD="${SUPER_ADMIN_PASSWORD:-ChangeMe123!}"
export MAIL_HOST="${MAIL_HOST:-localhost}"
export MAIL_PORT="${MAIL_PORT:-1025}"
export OPENSEARCH_ENABLED="${OPENSEARCH_ENABLED:-true}"
export OPENSEARCH_URL="${OPENSEARCH_URL:-http://localhost:9201}"

mvn spring-boot:run
