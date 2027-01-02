#!/usr/bin/env sh
set -eu
APP_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$APP_DIR"
LOCAL_TOOLS="$APP_DIR/../.archive/tools"
if [ -z "${JAVA_HOME:-}" ]; then
    for candidate in "$LOCAL_TOOLS"/jdk-21*; do
        if [ -x "$candidate/bin/java" ]; then JAVA_HOME="$candidate"; export JAVA_HOME; break; fi
    done
fi
MAVEN_CMD=mvn
for candidate in "$LOCAL_TOOLS"/apache-maven-*/bin/mvn; do
    if [ -x "$candidate" ]; then MAVEN_CMD="$candidate"; break; fi
done
if [ "$#" -eq 0 ]; then set -- package; fi
if [ -d "$LOCAL_TOOLS/m2" ]; then
    exec "$MAVEN_CMD" -B -ntp -Dmaven.repo.local="$LOCAL_TOOLS/m2" "$@"
fi
exec "$MAVEN_CMD" -B -ntp "$@"
