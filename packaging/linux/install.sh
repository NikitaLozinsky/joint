#!/usr/bin/env bash
# Installs Joint for the current user only (no sudo; nothing in /usr or /etc), following the
# XDG Base Directory specification. Normally called by: ./gradlew buildAndInstall
#
#   ~/.local/share/joint/app/{desktop,tui,server}   the programs          ($XDG_DATA_HOME)
#   ~/.local/share/joint/server-data/               the local server's database (kept on update)
#   ~/.local/share/joint/uninstall.sh               removes everything installed here
#   ~/.local/bin/{joint,joint-tui,joint-server}     commands              ($XDG_BIN_HOME)
#   ~/.local/share/applications/joint*.desktop      application menu entries
#   ~/.local/share/icons/hicolor/256x256/apps/joint.png
#   ~/.local/state/joint/server.log                 log of "joint-server start" ($XDG_STATE_HOME)
#
# Running it again updates the programs; the server data is kept.
#
# Usage: install.sh --desktop DIR --tui DIR --server-jar FILE --java-home DIR --icon FILE

set -euo pipefail

while (($# > 0)); do
    case "$1" in
        --desktop) DESKTOP_SRC="$2"; shift 2 ;;
        --tui) TUI_SRC="$2"; shift 2 ;;
        --server-jar) SERVER_JAR_SRC="$2"; shift 2 ;;
        --java-home) JAVA_HOME_DIR="$2"; shift 2 ;;
        --icon) ICON_SRC="$2"; shift 2 ;;
        *) echo "install.sh: unknown option $1" >&2; exit 2 ;;
    esac
done
for var in DESKTOP_SRC TUI_SRC SERVER_JAR_SRC JAVA_HOME_DIR ICON_SRC; do
    [[ -n "${!var:-}" ]] || { echo "install.sh: missing option for $var" >&2; exit 2; }
done
[[ -x "$JAVA_HOME_DIR/bin/java" ]] || { echo "install.sh: no Java at $JAVA_HOME_DIR" >&2; exit 2; }

DATA_HOME="${XDG_DATA_HOME:-$HOME/.local/share}"
STATE_HOME="${XDG_STATE_HOME:-$HOME/.local/state}"
BIN_HOME="${XDG_BIN_HOME:-$HOME/.local/bin}"
JOINT_HOME="$DATA_HOME/joint"
APPS_DIR="$DATA_HOME/applications"
ICON_DIR="$DATA_HOME/icons/hicolor/256x256/apps"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

mkdir -p "$JOINT_HOME" "$BIN_HOME" "$APPS_DIR" "$ICON_DIR" "$STATE_HOME/joint"

# 1. Programs: copy into a new directory first, then swap, so that an update never leaves a
#    half-copied installation behind.
NEW_APP="$JOINT_HOME/app.new"
rm -rf "$NEW_APP"
mkdir -p "$NEW_APP/server"
cp -R "$DESKTOP_SRC" "$NEW_APP/desktop"
cp -R "$TUI_SRC" "$NEW_APP/tui"
cp "$SERVER_JAR_SRC" "$NEW_APP/server/joint-server.jar"
chmod -R u+rwX,go+rX "$NEW_APP"
rm -rf "$JOINT_HOME/app.old"
[[ -d "$JOINT_HOME/app" ]] && mv "$JOINT_HOME/app" "$JOINT_HOME/app.old"
mv "$NEW_APP" "$JOINT_HOME/app"
rm -rf "$JOINT_HOME/app.old"
mkdir -p "$JOINT_HOME/server-data"

# 2. Commands in ~/.local/bin. They use the JDK 21 that built Joint (recorded below), so the
#    menu entry works even when the desktop session has no JAVA_HOME; if that JDK is gone
#    (e.g. removed), the "java" on the PATH is used.
write_launcher() { # name target
    cat > "$BIN_HOME/$1" <<LAUNCHER
#!/bin/sh
# $1: installed by Joint's ./gradlew buildAndInstall (see $JOINT_HOME/uninstall.sh)
JAVA_HOME="\${JOINT_JAVA_HOME:-$JAVA_HOME_DIR}"
if [ -x "\$JAVA_HOME/bin/java" ]; then export JAVA_HOME; else unset JAVA_HOME; fi
exec "$2" "\$@"
LAUNCHER
    chmod 755 "$BIN_HOME/$1"
}
write_launcher joint "$JOINT_HOME/app/desktop/bin/joint-desktop"
write_launcher joint-tui "$JOINT_HOME/app/tui/bin/joint-tui"
sed -e "s|@JAVA_HOME@|$JAVA_HOME_DIR|g" -e "s|@JOINT_HOME@|$JOINT_HOME|g" -e "s|@STATE_DIR@|$STATE_HOME/joint|g" \
    "$SCRIPT_DIR/joint-server.sh" > "$BIN_HOME/joint-server"
chmod 755 "$BIN_HOME/joint-server"

# 3. Application menu entries and icon. Remove the SVG installed by older Joint versions.
cp "$ICON_SRC" "$ICON_DIR/joint.png"
rm -f -- "$DATA_HOME/icons/hicolor/scalable/apps/joint.svg"
cat > "$APPS_DIR/joint.desktop" <<ENTRY
[Desktop Entry]
Type=Application
Name=Joint
GenericName=Team chat
Comment=Chat with your team in the local network
Exec=$BIN_HOME/joint
Icon=joint
Terminal=false
Categories=Network;Chat;
ENTRY
cat > "$APPS_DIR/joint-server.desktop" <<ENTRY
[Desktop Entry]
Type=Application
Name=Joint Server (local)
Comment=Run a Joint server on this computer; close the window to stop it
Exec=$BIN_HOME/joint-server run
Icon=joint
Terminal=true
Categories=Network;
ENTRY
# Refresh the menu cache if the tool is installed (most desktops notice new entries anyway).
if command -v update-desktop-database > /dev/null 2>&1; then
    update-desktop-database "$APPS_DIR" > /dev/null 2>&1 || true
fi

# 4. Uninstaller, and the list of files outside $JOINT_HOME that it removes.
cp "$SCRIPT_DIR/uninstall.sh" "$JOINT_HOME/uninstall.sh"
chmod 755 "$JOINT_HOME/uninstall.sh"
cat > "$JOINT_HOME/installed-files.txt" <<FILES
$BIN_HOME/joint
$BIN_HOME/joint-tui
$BIN_HOME/joint-server
$APPS_DIR/joint.desktop
$APPS_DIR/joint-server.desktop
$ICON_DIR/joint.png
FILES

echo "Joint installed for $(id -un):"
echo "  programs     $JOINT_HOME/app"
echo "  commands     $BIN_HOME/joint  $BIN_HOME/joint-tui  $BIN_HOME/joint-server"
echo "  menu         'Joint' and 'Joint Server (local)' in the application menu"
echo "  Java         $JAVA_HOME_DIR"
echo "  server data  $JOINT_HOME/server-data (kept on update and uninstall)"
echo "  uninstall    $JOINT_HOME/uninstall.sh   (or ./gradlew uninstallJoint)"
case ":$PATH:" in
    *":$BIN_HOME:"*) ;;
    *) echo
       echo "Note: $BIN_HOME is not in your PATH, so 'joint-tui' etc. are not found by name."
       echo "      Add it in your shell's startup file, e.g. for bash (~/.bashrc):"
       echo "          export PATH=\"$BIN_HOME:\$PATH\""
       echo "      or for fish: fish_add_path $BIN_HOME" ;;
esac
