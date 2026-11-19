#!/usr/bin/env bash
# Build of one iteration: after every finished card (or on request) builds and tests Joint,
# installs it for the current user (~/.local, no sudo) and prints which build is now installed.
# The owner then starts it as usual: joint (desktop), joint-tui, joint-server start.
#
#   scripts/iteration-build.sh          full build with all tests, then install
#   scripts/iteration-build.sh --gui    also the desktop UI test (headless, ~30 s more)
#
# An agent in the sandbox sets the Gradle home of pitfall E1 first, e.g.
#   JOINT_GRADLE_ARGS="--project-cache-dir $HOME/.cache/joint-agent/project-cache --max-workers=2" \
#   GRADLE_USER_HOME=$HOME/.cache/joint-agent/gradle-home scripts/iteration-build.sh
#
# A running server is not stopped: it keeps the old build until `joint-server stop` and
# `joint-server start`. The script says so when it finds one.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

TASKS=(build)
for arg in "$@"; do
    case "$arg" in
        --gui) TASKS+=(:client-desktop:guiTest) ;;
        -h|--help) sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "iteration-build: unknown option '$arg' (try --gui, --help)" >&2; exit 2 ;;
    esac
done

# shellcheck disable=SC2206 # the extra arguments are meant to be split into words
EXTRA=(${JOINT_GRADLE_ARGS:-})

echo "== Building and testing: ${TASKS[*]}"
./gradlew "${EXTRA[@]}" --console=plain "${TASKS[@]}"

echo "== Installing for $(id -un) (~/.local)"
./gradlew "${EXTRA[@]}" --console=plain :packaging-linux:buildAndInstall

BIN="${XDG_BIN_HOME:-$HOME/.local/bin}"
echo
echo "== Installed build"
echo "  desktop  $("$BIN/joint" --version 2>/dev/null || echo '?')"
echo "  tui      $("$BIN/joint-tui" --version 2>/dev/null || echo '?')"
echo "  server   $("$BIN/joint-server" version 2>/dev/null || echo '?')"
if "$BIN/joint-server" status >/dev/null 2>&1; then
    echo
    echo "A Joint server is running with the build it was started with."
    echo "To run the new one: joint-server stop && joint-server start"
fi
echo
echo "Start: joint (desktop) | joint-tui | joint-server start"
