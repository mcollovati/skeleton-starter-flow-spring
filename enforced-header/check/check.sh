#!/usr/bin/env bash
# Runs the rows of README.md and checks each one against the behaviour
# expected since vaadin/flow#27766 (fix of #27764): an enforced header from
# the application is kept, and Vaadin logs a warning once that strict in
# production mode refuses the page because of it.
#
# From the enforced-header folder: check/check.sh
# MVN (default mvn) and MAVEN_ARGS are used for the builds. Port 8080 must be
# free. Logs are in target/check/.
set -u
cd "$(dirname "$0")/.." || exit 2
MVN=${MVN:-mvn}
LOGS=target/check
JAR=target/spring-skeleton-1.0-SNAPSHOT.jar
KEPT='The response already has a Content-Security-Policy header. Vaadin keeps it'
fail=0

wait_up() {
  for _ in $(seq 1 240); do
    code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/ 2>/dev/null)
    [ "$code" != "000" ] && return 0
    sleep 1
  done
  return 1
}

stop() { kill -- "-$1" 2>/dev/null; wait "$1" 2>/dev/null; sleep 2; }

# name, start command..., then the checks are done by row()
row() {
  local name=$1 expect_code=$2 header_re=$3 log_re=$4 nolog_re=$5
  shift 5
  local log=$LOGS/$name.log
  setsid "$@" > "$log" 2>&1 &
  local pid=$!
  if ! wait_up; then
    echo "FAIL $name: the application did not start ($log)"; fail=1; stop $pid; return
  fi
  local headers
  headers=$(curl -s -D - -o /dev/null http://localhost:8080/)
  # a second request: the warning must be logged once only
  curl -s -o /dev/null http://localhost:8080/
  sleep 2
  local code
  code=$(echo "$headers" | head -1 | awk '{print $2}')
  local csp
  csp=$(echo "$headers" | grep -i '^content-security-policy' | tr -d '\r' | tr '\n' ' ')
  local ok=1 why=()
  [ "$code" = "$expect_code" ] || { ok=0; why+=("status $code, expected $expect_code"); }
  if [ -n "$header_re" ] && ! echo "$csp" | grep -Eqi "$header_re"; then
    ok=0; why+=("headers do not match /$header_re/")
  fi
  # log_re: logged exactly once; with a leading *, at least once (an
  # exception that each refused request logs)
  if [ -n "$log_re" ]; then
    local n want=once
    if [ "${log_re#\*}" != "$log_re" ]; then log_re=${log_re#\*}; want=some; fi
    n=$(grep -cF "$log_re" "$log")
    if [ $want = once ]; then
      [ "$n" = 1 ] || { ok=0; why+=("log line '$log_re' found $n times, expected once"); }
    else
      [ "$n" -ge 1 ] || { ok=0; why+=("log line '$log_re' not found"); }
    fi
  fi
  if [ -n "$nolog_re" ] && grep -qF "$nolog_re" "$log"; then
    ok=0; why+=("unexpected log line '$nolog_re'")
  fi
  if [ $ok = 1 ]; then
    echo "PASS $name: $code | $csp"
  else
    echo "FAIL $name: $code | $csp | ${why[*]}"; fail=1
  fi
  stop $pid
}

echo "building the production jar"
# clean first: "clean package" would delete the log folder made before it
$MVN -B -q clean > /dev/null 2>&1
mkdir -p $LOGS
$MVN -B package -DskipTests > $LOGS/build.log 2>&1 || { echo "FAIL build ($LOGS/build.log)"; exit 1; }

row prod-warn-enforced 200 "^content-security-policy: frame-ancestors" "$KEPT" "" \
  java -jar $JAR --vaadin.contentSecurityPolicy=warn --repro.existing-header=enforced
row prod-strict-enforced 500 "" "*IllegalStateException: The response already has a Content-Security-Policy header" "$KEPT" \
  java -jar $JAR --vaadin.contentSecurityPolicy=strict --repro.existing-header=enforced
row prod-strict-none 200 "content-security-policy: .*script-src 'nonce-" "" "$KEPT" \
  java -jar $JAR --vaadin.contentSecurityPolicy=strict --repro.existing-header=none
row prod-warn-report-only 200 "content-security-policy-report-only: frame-ancestors" \
  "already has a Content-Security-Policy-Report-Only header, so Vaadin does not send" "$KEPT" \
  java -jar $JAR --vaadin.contentSecurityPolicy=warn --repro.existing-header=report-only

# Development mode: the production build info must not stay in target/classes
# keep the logs outside target, which clean deletes
KEEP=$(mktemp -d)
mv $LOGS "$KEEP/check"
$MVN -B -q clean > /dev/null 2>&1
mkdir -p target && mv "$KEEP/check" $LOGS && rmdir "$KEEP"
row dev-warn-enforced 200 "^content-security-policy: frame-ancestors" "$KEPT" "" \
  $MVN -B spring-boot:run "-Dspring-boot.run.arguments=--vaadin.contentSecurityPolicy=warn --repro.existing-header=enforced"
row dev-strict-enforced 200 "^content-security-policy: frame-ancestors" "$KEPT" "" \
  $MVN -B spring-boot:run "-Dspring-boot.run.arguments=--vaadin.contentSecurityPolicy=strict --repro.existing-header=enforced"

[ $fail = 0 ] && echo "enforced-header: all rows as expected" || echo "enforced-header: failures"
exit $fail
