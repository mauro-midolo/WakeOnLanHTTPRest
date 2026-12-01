#!/bin/bash
#
# Starts/stops WakeOnLanHTTPRest in background.
# For a permanent installation prefer the systemd unit (wakeonlan.service).

SERVICE_NAME=WakeOnLanHTTPRest
JAR_FILE=WakeOnLanHTTPRest.jar
JAVA_OPTS=${JAVA_OPTS:--Xmx128M}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PATH_TO_JAR="$SCRIPT_DIR/$JAR_FILE"
PID_FILE="$SCRIPT_DIR/$SERVICE_NAME.pid"
LOG_FILE="$SCRIPT_DIR/$SERVICE_NAME.log"

current_pid() {
    if [ -f "$PID_FILE" ]; then
        local pid
        pid=$(cat "$PID_FILE")
        if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
            echo "$pid"
            return
        fi
        rm -f "$PID_FILE"
    fi
}

start() {
    if [ ! -f "$PATH_TO_JAR" ]; then
        echo "$PATH_TO_JAR does not exist!"
        exit 1
    fi
    if [ -n "$(current_pid)" ]; then
        echo "$SERVICE_NAME is already running with pid $(current_pid)"
        return
    fi
    # server.properties is read from the working directory
    cd "$SCRIPT_DIR" || exit 1
    # shellcheck disable=SC2086
    nohup java $JAVA_OPTS -jar "$PATH_TO_JAR" >> "$LOG_FILE" 2>&1 &
    echo $! > "$PID_FILE"
    echo "$SERVICE_NAME started with pid $! (log: $LOG_FILE)"
}

stop() {
    local pid
    pid=$(current_pid)
    if [ -z "$pid" ]; then
        echo "$SERVICE_NAME is not running"
        return
    fi
    kill "$pid"
    for _ in $(seq 1 30); do
        kill -0 "$pid" 2>/dev/null || break
        sleep 1
    done
    if kill -0 "$pid" 2>/dev/null; then
        echo "$SERVICE_NAME did not stop in 30 seconds, killing it"
        kill -9 "$pid"
    fi
    rm -f "$PID_FILE"
    echo "$SERVICE_NAME stopped"
}

case "$1" in
    start) start ;;
    stop) stop ;;
    restart)
        stop
        start
        ;;
    status)
        pid=$(current_pid)
        if [ -z "$pid" ]; then
            echo "$SERVICE_NAME is not running"
            exit 3
        fi
        echo "$SERVICE_NAME is running with pid $pid"
        ;;
    *)
        echo "Usage: ./$(basename "$0") {start|stop|restart|status}"
        exit 1
        ;;
esac
