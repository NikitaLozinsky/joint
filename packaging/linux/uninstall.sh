#!/usr/bin/env bash
# Removes Joint installed by ./gradlew buildAndInstall for the current user.
#
#   uninstall.sh           removes programs, commands and menu entries; keeps the server data
#   uninstall.sh --purge   also deletes the server data (users, messages) and the log

set -euo pipefail

DATA_HOME="${XDG_DATA_HOME:-$HOME/.local/share}"
STATE_HOME="${XDG_STATE_HOME:-$HOME/.local/state}"
BIN_HOME="${XDG_BIN_HOME:-$HOME/.local/bin}"
JOINT_HOME="$DATA_HOME/joint"
PURGE=false
[[ "${1:-}" == "--purge" ]] && PURGE=true

if [[ ! -d "$JOINT_HOME" ]]; then
    echo "Joint is not installed (no $JOINT_HOME)."
    exit 0
fi

# Stop a server started with "joint-server start", so that no process is left behind.
if [[ -x "$BIN_HOME/joint-server" ]]; then
    "$BIN_HOME/joint-server" stop || true
fi

# Remove only the files the installer created (listed in installed-files.txt).
if [[ -f "$JOINT_HOME/installed-files.txt" ]]; then
    while IFS= read -r file; do
        [[ -n "$file" ]] && rm -f -- "$file"
    done < "$JOINT_HOME/installed-files.txt"
fi
if command -v update-desktop-database > /dev/null 2>&1; then
    update-desktop-database "$DATA_HOME/applications" > /dev/null 2>&1 || true
fi

rm -rf -- "$JOINT_HOME/app" "$JOINT_HOME/app.new" "$JOINT_HOME/app.old" \
    "$JOINT_HOME/installed-files.txt" "$JOINT_HOME/uninstall.sh"
if $PURGE; then
    rm -rf -- "$JOINT_HOME" "$STATE_HOME/joint"
    echo "Joint removed, including the server data."
else
    rmdir --ignore-fail-on-non-empty "$JOINT_HOME" 2> /dev/null || true
    echo "Joint removed. The server data was kept: $JOINT_HOME/server-data"
    echo "(delete it with: uninstall.sh --purge, or rm -r $JOINT_HOME)"
fi
