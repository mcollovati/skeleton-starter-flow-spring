#!/usr/bin/env bash
# Runs every case of repro/csp-all: the root application (unit tests and
# Playwright ITs) and the folders addon-fallback, js-definition-reachability,
# spring-security-nonce, manual-overrides and enforced-header.
#
# From the root of the branch: scripts/run-all.sh
# Needs: Maven, Google Chrome, Node, and PW_CORE set to a playwright-core
# folder (for manual-overrides/check/check.mjs). Ports 8080 and 9001 must be
# free. MAVEN_ARGS is used for every build. Logs and SUMMARY.txt go to
# RUN_ALL_LOGS (default: a new temporary folder).
set -u
W=$(cd "$(dirname "$0")/.." && pwd)
# outside target, which the builds clean
OUT=${RUN_ALL_LOGS:-$(mktemp -d)}
echo "logs and SUMMARY.txt in $OUT"
: "${PW_CORE:?set PW_CORE to a playwright-core folder}"
export PW_CORE
SUMMARY=$OUT/SUMMARY.txt
mkdir -p $OUT
: > $SUMMARY

note() { echo "$*" | tee -a $SUMMARY; }

# Sums the failsafe/surefire XML reports of a directory and keeps a copy.
reports() { # name dir...
  local name=$1; shift
  mkdir -p $OUT/reports/$name
  local t=0 f=0 e=0 s=0
  for d in "$@"; do
    [ -d "$d" ] || continue
    cp "$d"/*.xml "$d"/*.txt $OUT/reports/$name/ 2>/dev/null
    for x in "$d"/TEST-*.xml; do
      [ -f "$x" ] || continue
      local line
      line=$(grep -m1 -o '<testsuite [^>]*>' "$x")
      t=$((t + $(echo "$line" | grep -o ' tests="[0-9]*"' | grep -o '[0-9]*')))
      f=$((f + $(echo "$line" | grep -o ' failures="[0-9]*"' | grep -o '[0-9]*')))
      e=$((e + $(echo "$line" | grep -o ' errors="[0-9]*"' | grep -o '[0-9]*')))
      s=$((s + $(echo "$line" | grep -o ' skipped="[0-9]*"' | grep -o '[0-9]*')))
    done
  done
  note "$name: tests=$t failures=$f errors=$e skipped=$s"
  for d in "$@"; do
    [ -d "$d" ] || continue
    grep -l '<failure\|<error' "$d"/TEST-*.xml 2>/dev/null | while read -r x; do
      grep -o '<testcase name="[^"]*" classname="[^"]*"[^>]*>\s*<\(failure\|error\)' "$x" >/dev/null
      awk '/<testcase /{tc=$0} /<failure|<error/{match(tc,/name="[^"]*"/); n=substr(tc,RSTART+6,RLENGTH-7); match(tc,/classname="[^"]*"/); c=substr(tc,RSTART+11,RLENGTH-12); sub(/.*\./,"",c); print "    FAILED " c "#" n}' "$x" | sort -u | tee -a $SUMMARY
    done
  done
}

wait_up() { # url
  for _ in $(seq 1 300); do
    code=$(curl -s -o /dev/null -w '%{http_code}' "$1" 2>/dev/null)
    case $code in 000) sleep 2 ;; *) return 0 ;; esac
  done
  return 1
}
stop_group() { kill -- "-$1" 2>/dev/null; wait "$1" 2>/dev/null; sleep 3; }

mvnlog() { # name args...
  local name=$1; shift
  mvn -B "$@" > $OUT/$name.log 2>&1
  local rc=$?
  note "  ($name: mvn exit $rc, log $OUT/$name.log)"
  return $rc
}

note "=== $(date -u +%FT%TZ) start"

# ---------------------------------------------------------------- root app
cd $W
note "=== root: unit and browserless tests"
mvnlog root-unit clean test
reports root-unit target/surefire-reports
note "=== root: Playwright ITs, production mode, strict"
mvnlog root-it -Pit clean verify -Dvaadin.force.production.build=true -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false
reports root-it target/failsafe-reports
mvn -B -q clean > /dev/null 2>&1

# ---------------------------------------------------------- addon-fallback
cd $W/addon-fallback
note "=== addon-fallback: ACME cases + ecosystem add-ons, production, strict"
rm -rf app/src/main/bundles
mvnlog addon-fallback-it clean -Pit verify
reports addon-fallback-it app/target/failsafe-reports
mvn -B -q clean > /dev/null 2>&1

# ------------------------------------------------ js-definition-reachability
cd $W/js-definition-reachability
R=reach
run_reach() { # name addonProfiles appProfiles
  local name=$1 ap=$2 pp=$3
  note "=== $name (add-on: ${ap:-none}, app: $pp)"
  rm -rf app/src/main/bundles
  if [ -n "$ap" ]; then
    mvn -B clean install -DskipTests -pl addon -P"$ap" > $OUT/$name-addon.log 2>&1 || note "  add-on install failed"
  else
    mvn -B clean install -DskipTests -pl addon > $OUT/$name-addon.log 2>&1 || note "  add-on install failed"
  fi
  mvnlog $name clean -P"$pp" verify -pl app
  reports $name app/target/failsafe-reports
}
run_reach $R-default "" it
run_reach $R-uses-fix "" it,uses-fix
run_reach $R-module-invokers module-invokers it,module-invokers
run_reach $R-uses-fix-module-invokers module-invokers it,uses-fix,module-invokers
run_reach $R-unreached-missing-module-invokers module-invokers it,unreached-missing,module-invokers
run_reach $R-name-clash "" it,name-clash
run_reach $R-rebuild-query "" it,rebuild-query
run_reach $R-rebuild-no-extension "" it,rebuild-no-extension
run_reach $R-rebuild-jar-query "" it,rebuild-jar-query

note "=== $R: development mode, ModuleCallsIT (module-invokers)"
rm -rf app/src/main/bundles
mvn -B clean install -DskipTests -pl addon -Pmodule-invokers > $OUT/$R-dev-modules-addon.log 2>&1
setsid mvn -B clean spring-boot:run -pl app -Pmodule-invokers > $OUT/$R-dev-modules-server.log 2>&1 &
pid=$!
if wait_up http://localhost:8080/; then
  curl -s -o /dev/null --max-time 300 http://localhost:8080/
  mvnlog $R-dev-modules -Pit,module-invokers failsafe:integration-test -pl app -Dit.test=ModuleCallsIT -Dit.devMode=true
  reports $R-dev-modules app/target/failsafe-reports
else
  note "  dev server did not start"
fi
stop_group $pid

note "=== $R: development mode, SnippetImportIT"
rm -rf app/src/main/bundles
mvn -B clean install -DskipTests -pl addon > $OUT/$R-dev-snippets-addon.log 2>&1
setsid mvn -B clean spring-boot:run -pl app > $OUT/$R-dev-snippets-server.log 2>&1 &
pid=$!
if wait_up http://localhost:8080/; then
  curl -s -o /dev/null --max-time 300 http://localhost:8080/
  mvnlog $R-dev-snippets -Pit failsafe:integration-test -pl app -Dit.test=SnippetImportIT -Dit.devMode=true
  reports $R-dev-snippets app/target/failsafe-reports
else
  note "  dev server did not start"
fi
stop_group $pid

note "=== $R: scripts/27568-cases.sh (build failure cases)"
rm -rf app/src/main/bundles
scripts/27568-cases.sh > $OUT/$R-27568-cases.log 2>&1
note "  (exit $?, log $OUT/$R-27568-cases.log)"
grep -E '^(PASS|FAIL|ok|not ok)|passed|failed' $OUT/$R-27568-cases.log | tail -25 | sed 's/^/    /' | tee -a $SUMMARY
mvn -B -q clean > /dev/null 2>&1
rm -rf app/src/main/bundles

# --------------------------------------------------- spring-security-nonce
cd $W/spring-security-nonce
note "=== spring-security-nonce: production mode, CspCaseIT per case"
mvnlog nonce-package clean package -DskipTests
JAR=target/spring-skeleton-1.0-SNAPSHOT.jar
for c in vaadin-only two-chains configurer configurer-matcher configurer-and-headers configurer-headers-disabled configurer-custom headers-nonce configurer-report-only configurer-warn-report-only configurer-warn configurer-off warn-vaadin-only warn-report-uri warn-existing-enforced warn-existing-report-only off-vaadin-only headers-legacy headers-frame-ancestors; do
  rm -rf target/failsafe-reports
  setsid java -jar $JAR --spring.profiles.active=$c > $OUT/nonce-prod-$c-server.log 2>&1 &
  pid=$!
  if wait_up http://localhost:8080/; then
    mvn -B -Pit failsafe:integration-test -Dit.test=CspCaseIT -Dcsp.case=$c > $OUT/nonce-prod-$c.log 2>&1
    reports nonce-prod-$c target/failsafe-reports
  else
    note "nonce-prod-$c: server did not start"
  fi
  stop_group $pid
done

note "=== spring-security-nonce: development mode, CspDevModeIT per case"
for c in vaadin-only warn-vaadin-only warn-report-uri strict-report-uri warn-existing-report-only strict-existing-report-only warn-existing-enforced strict-existing-enforced off-vaadin-only configurer configurer-warn configurer-off configurer-report-only configurer-warn-report-only; do
  mvn -B -q clean > /dev/null 2>&1
  rm -rf src/main/bundles/prod.bundle
  setsid mvn -B spring-boot:run -Dcsp.case=$c > $OUT/nonce-dev-$c-server.log 2>&1 &
  pid=$!
  if wait_up http://localhost:8080/; then
    curl -s -o /dev/null --max-time 300 http://localhost:8080/
    mvn -B -Pit failsafe:integration-test -Dit.test=CspDevModeIT -Dit.devMode=true -Dcsp.case=$c > $OUT/nonce-dev-$c.log 2>&1
    reports nonce-dev-$c target/failsafe-reports
  else
    note "nonce-dev-$c: server did not start"
  fi
  stop_group $pid
done
mvn -B -q clean > /dev/null 2>&1

# -------------------------------------------------------- manual-overrides
cd $W/manual-overrides
note "=== manual-overrides: production jar, strict"
mvnlog overrides-package clean package -DskipTests
JAR=target/spring-skeleton-1.0-SNAPSHOT.jar
for m in overrides baseline; do
  extra=""
  [ $m = baseline ] && extra="-Drepro.no-overrides=true"
  setsid java -Dvaadin.contentSecurityPolicy=strict $extra -jar $JAR > $OUT/overrides-$m-server.log 2>&1 &
  pid=$!
  if wait_up http://localhost:8080/; then
    node check/check.mjs $m > $OUT/overrides-$m.log 2>&1
    note "manual-overrides $m: exit $?"
    sed 's/^/    /' $OUT/overrides-$m.log | tee -a $SUMMARY
  else
    note "manual-overrides $m: server did not start"
  fi
  stop_group $pid
done
mvn -B -q clean > /dev/null 2>&1

# --------------------------------------------------------- enforced-header
cd $W/enforced-header
note "=== enforced-header: check/check.sh"
check/check.sh > $OUT/enforced-header.log 2>&1
note "  (exit $?)"
sed 's/^/    /' $OUT/enforced-header.log | tee -a $SUMMARY
cp -r target/check $OUT/enforced-header-logs 2>/dev/null
mvn -B -q clean > /dev/null 2>&1

note "=== $(date -u +%FT%TZ) done"
