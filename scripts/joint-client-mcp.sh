#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
ARGS_FILE="$ROOT_DIR/client-desktop/build/joint-client-mcp.args"

if [[ ! -f "$ARGS_FILE" ]]; then
    echo "joint-client MCP is not prepared. Run: ./gradlew :client-desktop:prepareClientMcp" >&2
    exit 1
fi

exec java "$@" "@$ARGS_FILE"
