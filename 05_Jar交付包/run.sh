#!/usr/bin/env sh
set -eu
APP_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
JAVA_CMD=java
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    for candidate in "$APP_DIR"/tools/jdk-21*/bin/java; do
        if [ -x "$candidate" ]; then JAVA_CMD="$candidate"; break; fi
    done
fi
JAVA_VERSION=$("$JAVA_CMD" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)
if [ "${JAVA_VERSION:-0}" -lt 21 ]; then
    echo '需要 Java 21 或更高版本，请设置 JAVA_HOME。' >&2
    exit 1
fi
RUN_DIR="$APP_DIR"
if [ ! -f "$RUN_DIR/lowcarbon-system.jar" ]; then RUN_DIR="$APP_DIR/target/dist"; fi
if [ ! -f "$RUN_DIR/lowcarbon-system.jar" ]; then
    echo '未找到交付包，请先执行 mvn package 或 ./scripts/build.sh。' >&2
    exit 1
fi
cd "$RUN_DIR"
exec "$JAVA_CMD" -jar lowcarbon-system.jar
