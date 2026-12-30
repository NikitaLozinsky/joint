#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
ARGS_FILE="$ROOT_DIR/client-desktop/build/joint-mcp.args"

if [[ ! -f "$ARGS_FILE" ]]; then
    echo "joint-test MCP is not prepared. Run: ./gradlew :client-desktop:prepareMcp" >&2
    exit 1
fi

unset DISPLAY WAYLAND_DISPLAY
exec java "$@" "@$ARGS_FILE"
