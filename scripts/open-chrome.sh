#!/usr/bin/env zsh
set -euo pipefail

URL="${1:-http://localhost:4200}"

if command -v open >/dev/null 2>&1; then
  open -a "Google Chrome" "$URL" || open "$URL"
else
  echo "Open this URL in Chrome: $URL"
fi
