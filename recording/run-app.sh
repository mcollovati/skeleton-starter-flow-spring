#!/bin/bash
# Usage: run-app.sh dev|prod [port] [extra JVM/spring args...]
# Starts the demo app (../app, or $APP) in the background and waits until it
# is ready. Log: logs/app-<mode>-<port>.log
# M2LOCAL: optional Maven local repository (the default ~/.m2 stays the tail).
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
MODE=$1; PORT=${2:-8091}; shift; shift || true
APP=${APP:-$(cd "$HERE/../app" && pwd)}
M2=""; [ -n "$M2LOCAL" ] && M2="-Dmaven.repo.local=$M2LOCAL -Dmaven.repo.local.tail=$HOME/.m2/repository"
LOGDIR=$HERE/logs; mkdir -p "$LOGDIR"
LOG=$LOGDIR/app-$MODE-$PORT.log
# stop the app that runs from this folder (dev) or on this port (prod)
for p in $(pgrep -f "org.vaadin.example.Application|app-1.0-SNAPSHOT.jar|spring-boot:run" || true); do
  c=$(tr "\\0" " " < /proc/$p/cmdline 2>/dev/null || true); d=$(readlink /proc/$p/cwd 2>/dev/null || true)
  if [[ "$c" == *"--server.port=$PORT"* ]] || { [[ "$d" == "$APP" ]] && [[ "$c" != *"--server.port="* ]]; }; then kill $p; while kill -0 $p 2>/dev/null; do sleep 0.5; done; fi
done

cd "$APP"
if [ "$MODE" = dev ]; then
  PORT=$PORT nohup mvn -B spring-boot:run $M2 "$@" > "$LOG" 2>&1 &
  until grep -qE 'Started Application|APPLICATION FAILED|BUILD FAILURE' "$LOG" 2>/dev/null; do sleep 1; done
  # wait for the dev bundle when it is rebuilt
  if grep -q "Creating a new development mode bundle" "$LOG"; then
    until grep -qE "Development frontend bundle built|bundle build failed|Vite build failed" "$LOG"; do sleep 1; done
  fi
else
  JAR=$(ls target/app-*.jar | head -1)
  nohup java -jar "$JAR" --server.port=$PORT "$@" > "$LOG" 2>&1 &
  until grep -qE 'Started Application|APPLICATION FAILED' "$LOG" 2>/dev/null; do sleep 1; done
fi
grep -E 'Started Application|APPLICATION FAILED|BUILD FAILURE|bundle built' "$LOG" | cut -c1-200
