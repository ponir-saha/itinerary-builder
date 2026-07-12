#!/usr/bin/env zsh
set -euo pipefail

cd "$(dirname "$0")/.."

echo "Stopping Docker backend/frontend so IDEA can use ports 9090 and 4200..."
docker compose stop backend frontend >/dev/null 2>&1 || true

echo "Starting local dependencies: PostgreSQL, OpenSearch, MailHog..."
docker compose up -d postgres opensearch mailhog

echo ""
echo "Dependencies are ready for IDEA:"
echo "- PostgreSQL: localhost:5433"
echo "- OpenSearch: localhost:9201"
echo "- MailHog:    http://localhost:8082"
