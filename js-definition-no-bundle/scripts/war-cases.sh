#!/usr/bin/env bash
#
# The Content Security Policy mode (vaadin/flow#28173) with
# VaadinSecurityConfigurer.contentSecurityPolicy() in a war deployed to an
# external Tomcat. In a war, Spring Security builds the filter chain before
# the Vaadin configuration exists, so the configurer reads the build info file
# and the override itself. This script checks that code path.
#
# Each run builds the war (profiles production, security, war), deploys it as
# ROOT.war to a new Tomcat base, and runs ModeIT against it: the mode Vaadin
# runs with, the build info value and the policy header of /mode. Spring
# Security sends the policy, so the header is report-only, or enforced in the
# strict mode. Runs:
#
#   w-default-none   built without the setting (off): report-only, and the
#                    configurer warns that the mode is off
#   w-warn-none      built warn: report-only
#   w-strict-none    built strict: enforced
#   w-warn-strict    built warn, -Dvaadin.contentSecurityPolicyOverride=strict
#                    in CATALINA_OPTS: enforced
#   w-warn-strict-ctx  built warn, the override as a context parameter in
#                    conf/Catalina/localhost/ROOT.xml: enforced
#   w-warn-strict-env  built warn, the override as the environment variable
#                    VAADIN_CONTENTSECURITYPOLICYOVERRIDE: enforced
#   w-strict-off     built strict, override off: Vaadin refuses to start, the
#                    deployment fails with the message
#   w-old-same       built strict, -Dvaadin.contentSecurityPolicy=strict: the
#                    same value as the build, enforced
#   w-old-default    built without the setting, -Dvaadin.contentSecurityPolicy=strict
#                    (a 25.4 setup): Vaadin refuses to start
#
# Install Flow with the change first (see README.md). From the
# js-definition-no-bundle folder:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2/repository" \
#       TOMCAT=/path/to/apache-tomcat-11.0.27 scripts/war-cases.sh [run...]
#
# Tomcat 11 is the version of Spring Boot 4.2 (tomcat.version 11.0.27). Logs
# are in cases-war/ (or $LOGS), which git ignores. Port 8080 must be free.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
VAADIN_VERSION=${VAADIN_VERSION:-25.5-SNAPSHOT}
V="-Dvaadin.version=$VAADIN_VERSION"
LOGS=${LOGS:-$ROOT/cases-war}
TOMCAT=${TOMCAT:?set TOMCAT to an unpacked Tomcat 11}
WAR=app/target/no-bundle-app-1.0-SNAPSHOT.war
O=vaadin.contentSecurityPolicyOverride
mkdir -p "$LOGS"

ALL_RUNS=(w-default-none w-warn-none w-strict-none w-warn-strict
    w-warn-strict-ctx w-warn-strict-env w-strict-off w-old-same w-old-default)
RUNS=("$@")
[ ${#RUNS[@]} -eq 0 ] && RUNS=("${ALL_RUNS[@]}")

declare -A RESULT
BUILT=-none-

clean_frontend() {
    rm -rf app/src/main/bundles app/src/main/dev-bundle app/target/dev-bundle \
        app/src/main/frontend app/node_modules app/package.json \
        app/package-lock.json app/pnpm-lock.yaml app/tsconfig.json \
        app/types.d.ts app/vite.config.ts app/vite.generated.ts
}

# $1 the build mode, or default
build() {
    local name=$1
    [ "$BUILT" = "$name" ] && return 0
    echo "== build $name"
    clean_frontend
    BUILT=-none-
    local args=(-Pproduction,security,war)
    [ "$name" != default ] && args+=("-Dbuild.csp=$name")
    $MVN -B clean install -DskipTests $V "${args[@]}" >"$LOGS/build-$name.log" 2>&1
    local status=$?
    [ $status -eq 0 ] && BUILT=$name
    return $status
}

build_info() {
    local value
    value=$(unzip -p "$WAR" '*META-INF/VAADIN/config/flow-build-info.json' 2>/dev/null \
        | grep -oE '"contentSecurityPolicy" *: *"[^"]*"' | sed -E 's/.*: *"([^"]*)"/\1/')
    echo "${value:-none}"
}

# Starts Tomcat with the war in a new base. $1 run, $2 CATALINA_OPTS,
# $3 a context parameter value of the override (or empty), $4 an environment
# variable value of the override (or empty). Sets UP to yes or no.
start_tomcat() {
    local run=$1 opts=$2 ctx=$3 env=$4
    BASE="$LOGS/base-$run"
    rm -rf "$BASE"
    mkdir -p "$BASE"/{logs,temp,webapps,work,conf/Catalina/localhost}
    cp -r "$TOMCAT"/conf/. "$BASE/conf/"
    cp "$WAR" "$BASE/webapps/ROOT.war"
    if [ -n "$ctx" ]; then
        cat >"$BASE/conf/Catalina/localhost/ROOT.xml" <<EOF
<Context>
    <Parameter name="contentSecurityPolicyOverride" value="$ctx" override="false"/>
</Context>
EOF
    fi
    LOG="$LOGS/$run-server.log"
    local envs=(CATALINA_HOME="$TOMCAT" CATALINA_BASE="$BASE"
        CATALINA_OPTS="-Dvaadin.launch-browser=false -Dlogging.level.com.vaadin.flow.spring.security.VaadinSecurityConfigurer=DEBUG $opts")
    [ -n "$env" ] && envs+=(VAADIN_CONTENTSECURITYPOLICYOVERRIDE="$env")
    env "${envs[@]}" setsid "$TOMCAT/bin/catalina.sh" run >"$LOG" 2>&1 &
    PID=$!
    UP=no
    for _ in $(seq 1 180); do
        kill -0 $PID 2>/dev/null || break
        if grep -q "Server startup in" "$LOG"; then
            UP=yes
            break
        fi
        sleep 1
    done
}

stop_tomcat() {
    kill -- -$PID 2>/dev/null
    wait $PID 2>/dev/null
}

# Did the deployment of the war fail?
deploy_failed() {
    grep -qE "Context \[\] startup failed|One or more listeners failed to start|Error deploying web application archive" "$LOG"
}

# $1 run, $2 the ModeIT expectation
run_it() {
    local run=$1 expect=$2
    (cd app && $MVN -B test-compile failsafe:integration-test failsafe:verify \
        -Pit $V -Dmaven.main.skip=true -Dit.test=ModeIT \
        "-Dit.expect=$expect" -Dit.strings=false) >"$LOGS/$run.log" 2>&1
    local result failed actual
    result=$(grep -E "^\[(ERROR|WARNING|INFO)\] Tests run:" "$LOGS/$run.log" \
        | tail -1 | sed 's/^\[[A-Z]*\] //')
    failed=$(grep -E "^\[ERROR\]   [A-Za-z]+IT\." "$LOGS/$run.log" \
        | sed -E 's/^\[ERROR\]   ([A-Za-z]+IT\.[a-z0-9_]+).*/\1/' | sort -u | paste -sd ' ' -)
    actual=$(grep -ho "ModeIT actual: .*" "$LOGS/$run.log" | head -1 | sed 's/ModeIT actual: //')
    RESULT[$run]="${result:-no tests run, see $LOGS/$run.log}${failed:+ FAILED: $failed} $actual"
}

# Which code path of the configurer ran: in a war, the Vaadin configuration
# does not exist yet when the filter chain is built
config_path() {
    grep -q "The Vaadin configuration is not created yet" "$LOG" \
        && echo "war (configuration not created yet)" || echo "configuration"
}

off_warning() {
    grep -q "used while the Content Security Policy mode is 'off'" "$LOG" \
        && echo yes || echo no
}

# $1 run, $2 build, $3 CATALINA_OPTS, $4 context parameter, $5 environment
# variable, $6 expected mode
expect_runs() {
    local run=$1 built=$2 opts=$3 ctx=$4 env=$5 mode=$6
    build "$built" || { RESULT[$run]="build failed, see $LOGS/build-$built.log"; return; }
    local info header=report-only
    info=$(build_info)
    [ "$mode" = strict ] && header=enforced
    start_tomcat "$run" "$opts" "$ctx" "$env"
    if [ $UP = no ] || deploy_failed; then
        RESULT[$run]="FAILED: the war did not start, see $LOG"
    else
        run_it "$run" "csp=$mode,build=$info,header=$header"
        RESULT[$run]="${RESULT[$run]} off-warning=$(off_warning) path=$(config_path)"
    fi
    stop_tomcat
    RESULT[$run]="${RESULT[$run]} [build info: $info]"
}

# $1 run, $2 build, $3 CATALINA_OPTS, $4 a pattern of the message
expect_refused() {
    local run=$1 built=$2 opts=$3 pattern=$4
    build "$built" || { RESULT[$run]="build failed, see $LOGS/build-$built.log"; return; }
    start_tomcat "$run" "$opts" "" ""
    local status message
    status=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/mode)
    message=$(grep -hoE "$pattern[^\"]*" "$LOG" | head -1 | cut -c1-300)
    if deploy_failed && [ -n "$message" ]; then
        RESULT[$run]="OK: the deployment failed (HTTP $status): $message"
    elif [ -n "$message" ]; then
        RESULT[$run]="FAILED: the message, but the deployment did not fail (HTTP $status): $message"
    else
        RESULT[$run]="FAILED: no message (HTTP $status), see $LOG"
    fi
    stop_tomcat
}

for run in "${RUNS[@]}"; do
    echo "== $run"
    case $run in
        w-default-none) expect_runs "$run" default "" "" "" off ;;
        w-warn-none) expect_runs "$run" warn "" "" "" warn ;;
        w-strict-none) expect_runs "$run" strict "" "" "" strict ;;
        w-warn-strict) expect_runs "$run" warn "-D$O=strict" "" "" strict ;;
        w-warn-strict-ctx) expect_runs "$run" warn "" strict "" strict ;;
        w-warn-strict-env) expect_runs "$run" warn "" "" strict strict ;;
        w-old-same) expect_runs "$run" strict "-Dvaadin.contentSecurityPolicy=strict" "" "" strict ;;
        w-strict-off)
            expect_refused "$run" strict "-D$O=off" \
                "but the application was built with the Content Security Policy mode"
            ;;
        w-old-default)
            expect_refused "$run" default "-Dvaadin.contentSecurityPolicy=strict" \
                "The 'contentSecurityPolicy' property is set to"
            ;;
        *)
            echo "unknown run: $run (one of ${ALL_RUNS[*]})"
            exit 2
            ;;
    esac
done

clean_frontend

echo
echo "Summary"
for run in "${RUNS[@]}"; do
    printf '  %-18s %s\n' "$run" "${RESULT[$run]:-not run}"
done
