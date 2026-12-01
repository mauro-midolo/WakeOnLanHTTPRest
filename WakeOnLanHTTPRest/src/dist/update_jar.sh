#!/bin/bash
#
# Updates WakeOnLanHTTPRest to the latest GitHub release and restarts the systemd service.
# Usage: sudo ./update_jar.sh [installation directory] [service name]

set -euo pipefail

INSTALL_DIR=${1:-/opt/wol}
SERVICE=${2:-wakeonlan}
JAR_PATH="$INSTALL_DIR/WakeOnLanHTTPRest.jar"
DOWNLOAD_URL="https://github.com/mauro-midolo/WakeOnLanHTTPRest/releases/latest/download/WakeOnLanHTTPRest.jar"

TMP_FILE=$(mktemp)
trap 'rm -f "$TMP_FILE"' EXIT

echo "Downloading latest version..."
curl -fsSL -o "$TMP_FILE" "$DOWNLOAD_URL"

# The new jar is installed only if the download succeeded and the file is a valid archive
if ! unzip -tq "$TMP_FILE" > /dev/null 2>&1; then
    echo "The downloaded file is not a valid jar, update aborted"
    exit 1
fi

echo "Stopping service $SERVICE..."
systemctl stop "$SERVICE"

if [ -f "$JAR_PATH" ]; then
    cp -p "$JAR_PATH" "$JAR_PATH.bak"
fi
install -m 0644 -o "$(stat -c '%U' "$INSTALL_DIR")" -g "$(stat -c '%G' "$INSTALL_DIR")" "$TMP_FILE" "$JAR_PATH"

echo "Starting service $SERVICE..."
systemctl start "$SERVICE"
echo "Update completed (previous version saved as $JAR_PATH.bak)"
