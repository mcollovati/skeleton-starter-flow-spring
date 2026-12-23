#!/usr/bin/env bash
#
# Cases of vaadin/flow#28172 (the contentSecurityPolicyOverride runtime
# property) and vaadin/flow#28173 (the contentSecurityPolicy build setting).
# Each run starts the application with one setup and checks the /mode page
# (ModeIT: the mode, the build info value, the policy header, a JavaScript
# string), or checks that the startup stops with a message.
#
# Development mode (#28172):
#   md-default      no property: off, no header, the add-on's JavaScript is
#                   sent as strings (no dev bundle build), and the build info
#                   of development mode has no mode
#   md-strict       --vaadin.contentSecurityPolicyOverride=strict: strict,
#                   report-only header, the dev bundle is rebuilt for the
#                   add-on (the dev bundle check reads the override)
#   md-kebab        --vaadin.content-security-policy-override=warn (the
#                   Spring spelling): warn, and the dev bundle is rebuilt
#   md-upper        --vaadin.contentSecurityPolicyOverride=STRICT: strict
#   md-sysprop      -Dvaadin.contentSecurityPolicyOverride=warn (system
#                   property): warn, and the dev bundle is rebuilt
#   md-old-arg      --vaadin.contentSecurityPolicy=strict: ignored, runs with
#                   off, and a warning names contentSecurityPolicyOverride
#                   (the build setting is only a copy of the build value)
#   md-old-off      --vaadin.contentSecurityPolicy=off: ignored, warning
#   md-old-kebab    --vaadin.content-security-policy=warn: ignored, warning
#   md-old-sysprop  -Dvaadin.contentSecurityPolicy=strict: ignored, warning
#   md-old-override --vaadin.contentSecurityPolicy=off with the override
#                   strict: runs with strict, warning
#   md-bogus        --vaadin.contentSecurityPolicyOverride=bogus: stops, the
#                   message names the override and the value
#
# Production mode (#28173). mp-<build>-<override>: built with -Dbuild.csp
# (the contentSecurityPolicy setting of flow-maven-plugin, "default" = not
# set), started with that override ("none" = no override):
#   mp-default-none   off, no header; no production bundle build, so the
#                     add-on's JavaScript is sent as strings (NoBundleIT)
#   mp-default-off    off
#   mp-default-warn, mp-default-strict      stop: an off build allows only off
#   mp-warn-none      warn, report-only; the bundle has the JavaScript
#   mp-warn-off       off, no header
#   mp-warn-strict    strict, enforced header, strings refused
#   mp-strict-none    strict, enforced header; the bundle has the JavaScript
#   mp-strict-strict  strict
#   mp-strict-off, mp-strict-warn            stop: allows only strict
#   mp-old-arg        built strict, --vaadin.contentSecurityPolicy=strict:
#                     the same value as the build, runs with strict
#   mp-old-sysprop    the same with -Dvaadin.contentSecurityPolicy=strict
#   mp-old-kebab      the same with --vaadin.content-security-policy=STRICT
#   mp-old-mismatch   built strict, -Dvaadin.contentSecurityPolicy=off: stops,
#                     the message names the build value and the override
#   mp-old-default    built with the default (off),
#                     -Dvaadin.contentSecurityPolicy=strict (a 25.4 setup):
#                     stops, the message names the build setting
#   mp-bogus-build    -Dbuild.csp=bogus: the build fails with a message
#   mp-cli            -Dvaadin.contentSecurityPolicy=strict on the command line,
#                     without the plugin configuration: the build info gets
#                     strict (the user property of the parameter)
#   mp-control        built with the default, profile requires-bundle-control:
#                     RB0 (JavaScript that only works from the bundle, without
#                     requiresBundle) is sent as a string and fails. Before
#                     #28173 a production build always made a bundle
#   ms-default-none   profile security (VaadinSecurityConfigurer
#                     .contentSecurityPolicy()), default build: the policy of
#                     Spring Security is report-only and a warning names off
#   ms-strict-none    built strict: the policy of Spring Security is enforced
#   ms-warn-strict    built warn, override strict: enforced
#   ms-warn-none      built warn: report-only
#
# Install Flow with the change first (see README.md). From the
# js-definition-no-bundle folder:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2/repository" \
#       scripts/csp-mode-cases.sh [run...]
#
# Logs are in cases-csp-mode/ (or $LOGS), which git ignores. The application
# runs on port 8080, which must be free.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
VAADIN_VERSION=${VAADIN_VERSION:-25.5-SNAPSHOT}
V="-Dvaadin.version=$VAADIN_VERSION"
LOGS=${LOGS:-$ROOT/cases-csp-mode}
JAR=app/target/no-bundle-app-1.0-SNAPSHOT.jar
NONE=--repro.none=1
O=--vaadin.contentSecurityPolicyOverride

ALL_RUNS=(md-default md-strict md-kebab md-upper md-sysprop md-old-arg
    md-old-off md-old-kebab md-old-sysprop md-old-override md-bogus
    mp-default-none mp-default-off mp-default-warn mp-default-strict
    mp-warn-none mp-warn-off mp-warn-strict
    mp-strict-none mp-strict-strict mp-strict-off mp-strict-warn
    mp-old-arg mp-old-sysprop mp-old-kebab mp-old-mismatch mp-old-default
    mp-bogus-build mp-cli mp-control
    ms-default-none ms-strict-none ms-warn-strict ms-warn-none)
RUNS=("$@")
[ ${#RUNS[@]} -eq 0 ] && RUNS=("${ALL_RUNS[@]}")

mkdir -p "$LOGS"
BUILT=-none-
declare -A RESULT

clean_frontend() {
    rm -rf app/src/main/bundles app/src/main/dev-bundle app/target/dev-bundle \
        app/src/main/frontend app/node_modules app/package.json \
        app/package-lock.json app/pnpm-lock.yaml app/tsconfig.json \
        app/types.d.ts app/vite.config.ts app/vite.generated.ts
}

# Builds the add-on and the application once per name. $1 a name, the rest
# Maven arguments. Returns the Maven exit code
build() {
    local name=$1
    shift
    [ "$BUILT" = "$name" ] && return 0
    echo "== build $name"
    clean_frontend
    BUILT=-none-
    $MVN -B clean install -DskipTests $V "$@" >"$LOGS/build-$name.log" 2>&1
    local status=$?
    [ $status -eq 0 ] && BUILT=$name
    return $status
}

bundle_line() {
    grep -hoE "A [a-z_ ]+ mode bundle build is (not )?needed|Frontend build requested\." \
        "$@" 2>/dev/null | sort -u | paste -sd ';' -
}

# The contentSecurityPolicy value of the build info in the jar or classes
build_info() {
    local info
    if [ -f "$JAR" ] && [ "${1:-jar}" = jar ]; then
        info=$(unzip -p "$JAR" '*META-INF/VAADIN/config/flow-build-info.json' 2>/dev/null)
    else
        info=$(cat app/target/classes/META-INF/VAADIN/config/flow-build-info.json 2>/dev/null)
    fi
    local value
    value=$(echo "$info" | grep -oE '"contentSecurityPolicy" *: *"[^"]*"' | sed -E 's/.*: *"([^"]*)"/\1/')
    echo "${value:-none}"
}

# Runs ModeIT (and NoBundleIT when $4 is true or false: the strings it
# expects). $1 run, $2 expectations of ModeIT, $3 the CSP argument, $4
# strings or "-", $5 JVM options, rest Maven arguments
run_it() {
    local run=$1 expect=$2 arg=$3 strings=$4 jvm=$5
    shift 5
    local tests=ModeIT
    [ "$strings" != - ] && tests=ModeIT,NoBundleIT
    rm -f app/target/server.log
    if [[ " $* " == *" -Pdevelopment "* ]]; then
        $MVN -B verify -pl app -Pit $V -Dmaven.main.skip=true -Dit.test=$tests \
            "-Dit.expect=$expect" "-Dit.cspArg=$arg" "-Dit.jvmArgs=$jvm" \
            "-Dit.strings=${strings/-/false}" "$@" >"$LOGS/$run.log" 2>&1
        cp app/target/server.log "$LOGS/$run-server.log" 2>/dev/null
    else
        # Production mode runs the jar, as target/classes has no build info
        # file after the build: only the jar has the mode of the build
        local log=app/target/server.log
        # shellcheck disable=SC2086
        setsid java -Dvaadin.launch-browser=false $jvm -jar "$JAR" \
            --server.port=8080 $arg >"$log" 2>&1 &
        local pid=$!
        for _ in $(seq 1 120); do
            kill -0 $pid 2>/dev/null || break
            grep -q "Started Application" "$log" && break
            sleep 1
        done
        (cd app && $MVN -B test-compile failsafe:integration-test failsafe:verify \
            -Pit $V -Dmaven.main.skip=true -Dit.test=$tests \
            "-Dit.expect=$expect" "-Dit.strings=${strings/-/false}" \
            "$@") >"$LOGS/$run.log" 2>&1
        kill -- -$pid 2>/dev/null
        wait $pid 2>/dev/null
        cp "$log" "$LOGS/$run-server.log"
    fi
    local result
    result=$(grep -E "^\[(ERROR|WARNING|INFO)\] Tests run:" "$LOGS/$run.log" \
        | tail -1 | sed 's/^\[[A-Z]*\] //')
    local failed
    failed=$(grep -E "^\[ERROR\]   [A-Za-z]+IT\." "$LOGS/$run.log" \
        | sed -E 's/^\[ERROR\]   ([A-Za-z]+IT\.[a-z0-9_]+).*/\1/' | sort -u | paste -sd ' ' -)
    local actual
    actual=$(grep -ho "ModeIT actual: .*" "$LOGS/$run.log" | head -1 | sed 's/ModeIT actual: //')
    RESULT[$run]="${result:-no tests run, see $LOGS/$run.log}${failed:+ FAILED: $failed} $actual"
}

# Starts the application and expects the startup to stop with a message.
# $1 run, $2 a pattern of the message (grep -E), $3 dev or prod, $4 the
# arguments, $5 JVM options
expect_refused() {
    local run=$1 pattern=$2 how=$3 args=$4 jvm=$5
    local log="$LOGS/$run-server.log"
    rm -f "$log"
    if [ "$how" = prod ]; then
        # shellcheck disable=SC2086
        setsid java -Dvaadin.launch-browser=false $jvm -jar "$JAR" \
            --server.port=8080 $args >"$log" 2>&1 &
    else
        setsid $MVN -B spring-boot:run -pl app $V \
            "-Dspring-boot.run.arguments=--server.port=8080 $args" \
            "-Dspring-boot.run.jvmArguments=-Dvaadin.launch-browser=false $jvm" \
            >"$log" 2>&1 &
    fi
    local pid=$! started=no
    for _ in $(seq 1 300); do
        kill -0 $pid 2>/dev/null || break
        if grep -q "Started Application" "$log"; then
            started=yes
            break
        fi
        sleep 1
    done
    if [ $started = yes ]; then
        # Does the first request fail instead?
        curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/mode >"$LOGS/$run-http.txt"
        sleep 2
    fi
    kill -- -$pid 2>/dev/null
    wait $pid 2>/dev/null
    local message
    message=$(grep -hoE "$pattern[^\"]*" "$log" | head -1 | cut -c1-400)
    if [ $started = no ] && [ -n "$message" ]; then
        RESULT[$run]="OK: startup stopped: $message"
    elif [ $started = yes ] && [ -n "$message" ]; then
        RESULT[$run]="FAILED: started, then (HTTP $(cat "$LOGS/$run-http.txt")): $message"
    elif [ $started = yes ]; then
        RESULT[$run]="FAILED: started, HTTP $(cat "$LOGS/$run-http.txt"), no message"
    else
        RESULT[$run]="FAILED: stopped without the message, see $log"
    fi
}

MISMATCH_MSG="The 'contentSecurityPolicy' property is set to .* at runtime, but the application was built with "
BUILD_MSG="but the application was built with the Content Security Policy mode"

# The warning for a runtime value of the build setting in development mode
old_warning() {
    local line
    line=$(grep -hoE "The 'contentSecurityPolicy' property is set to [^\"]*" \
        "$LOGS/$1-server.log" | head -1 | cut -c1-250)
    echo "[warning: ${line:-NONE}]"
}

for run in "${RUNS[@]}"; do
    echo "== $run"
    case $run in
        md-*)
            build dev || { RESULT[$run]="build failed"; continue; }
            clean_frontend
            ;;
    esac
    case $run in
        md-default)
            run_it "$run" "csp=off,build=none,header=none" "$NONE" true "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")] dev build info: $(build_info classes)"
            ;;
        md-strict)
            run_it "$run" "csp=strict,header=report-only" "$O=strict" false "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")]"
            ;;
        md-kebab)
            run_it "$run" "csp=warn,header=report-only" \
                "--vaadin.content-security-policy-override=warn" false "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")]"
            ;;
        md-upper)
            run_it "$run" "csp=strict,header=report-only" "$O=STRICT" false "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")]"
            ;;
        md-sysprop)
            run_it "$run" "csp=warn,header=report-only" "$NONE" false \
                "-Dvaadin.contentSecurityPolicyOverride=warn" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")]"
            ;;
        md-old-arg)
            run_it "$run" "csp=off,build=none,header=none" \
                "--vaadin.contentSecurityPolicy=strict" true "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} $(old_warning "$run")"
            ;;
        md-old-off)
            run_it "$run" "csp=off,build=none,header=none" \
                "--vaadin.contentSecurityPolicy=off" true "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} $(old_warning "$run")"
            ;;
        md-old-kebab)
            run_it "$run" "csp=off,build=none,header=none" \
                "--vaadin.content-security-policy=warn" true "" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} $(old_warning "$run")"
            ;;
        md-old-sysprop)
            run_it "$run" "csp=off,build=none,header=none" "$NONE" true \
                "-Dvaadin.contentSecurityPolicy=strict" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} $(old_warning "$run")"
            ;;
        md-old-override)
            run_it "$run" "csp=strict,header=report-only" "$O=strict" false \
                "-Dvaadin.contentSecurityPolicy=off" -Pdevelopment
            RESULT[$run]="${RESULT[$run]} $(old_warning "$run")"
            ;;
        md-bogus)
            expect_refused "$run" "[^ ]*contentSecurityPolicyOverride[^ ]* .*bogus" dev "$O=bogus" ""
            ;;
        mp-default-* | mp-warn-* | mp-strict-* | ms-*)
            rest=${run#m?-}
            built=${rest%%-*}
            override=${rest#*-}
            profiles=-Pproduction
            [[ $run == ms-* ]] && profiles=-Pproduction,security
            build_args=("$profiles")
            [ "$built" != default ] && build_args+=("-Dbuild.csp=$built")
            build "${run%-*}" "${build_args[@]}" || { RESULT[$run]="build failed"; continue; }
            info=$(build_info)
            bline=$(bundle_line "$LOGS/build-${run%-*}.log")
            mode=$built
            [ "$built" = default ] && mode=off
            arg=$NONE
            [ "$override" != none ] && arg="$O=$override"
            final=$mode
            [ "$override" != none ] && final=$override
            allowed=yes
            [ "$mode" != warn ] && [ "$override" != none ] && [ "$override" != "$mode" ] && allowed=no
            if [ $allowed = no ]; then
                expect_refused "$run" "$BUILD_MSG" prod "$arg" ""
            else
                header=none
                [ "$final" = warn ] && header=report-only
                [ "$final" = strict ] && header=enforced
                if [[ $run == ms-* ]]; then
                    # Spring Security sends its policy in every mode
                    header=report-only
                    [ "$final" = strict ] && header=enforced
                    run_it "$run" "csp=$final,build=$mode,header=$header" "$arg" - "" -Psecurity
                    warned=no
                    grep -q "used while the Content Security Policy mode is 'off'" \
                        "$LOGS/$run-server.log" && warned=yes
                    RESULT[$run]="${RESULT[$run]} off-warning=$warned"
                else
                    strings=false
                    [ "$mode" = off ] && [ "$final" = off ] && strings=true
                    run_it "$run" "csp=$final,build=$mode,header=$header" "$arg" "$strings" ""
                fi
            fi
            RESULT[$run]="${RESULT[$run]} [build: $bline; build info: $info]"
            ;;
        mp-old-arg)
            build mp-strict -Pproduction -Dbuild.csp=strict || { RESULT[$run]="build failed"; continue; }
            run_it "$run" "csp=strict,build=strict,header=enforced" \
                "--vaadin.contentSecurityPolicy=strict" false ""
            ;;
        mp-old-sysprop)
            build mp-strict -Pproduction -Dbuild.csp=strict || { RESULT[$run]="build failed"; continue; }
            run_it "$run" "csp=strict,build=strict,header=enforced" "$NONE" false \
                "-Dvaadin.contentSecurityPolicy=strict"
            ;;
        mp-old-kebab)
            build mp-strict -Pproduction -Dbuild.csp=strict || { RESULT[$run]="build failed"; continue; }
            run_it "$run" "csp=strict,build=strict,header=enforced" \
                "--vaadin.content-security-policy=STRICT" false ""
            ;;
        mp-old-mismatch)
            build mp-strict -Pproduction -Dbuild.csp=strict || { RESULT[$run]="build failed"; continue; }
            expect_refused "$run" "$MISMATCH_MSG'strict'" prod "" "-Dvaadin.contentSecurityPolicy=off"
            ;;
        mp-old-default)
            build mp-default -Pproduction || { RESULT[$run]="build failed"; continue; }
            expect_refused "$run" "$MISMATCH_MSG'off'" prod "" "-Dvaadin.contentSecurityPolicy=strict"
            ;;
        mp-bogus-build)
            if build "$run" -Pproduction -Dbuild.csp=bogus; then
                RESULT[$run]="FAILED: the build passed, build info: $(build_info)"
            else
                RESULT[$run]="OK: build failed: $(grep -hoE "The 'contentSecurityPolicy' build setting[^\"]*" "$LOGS/build-$run.log" | head -1 | cut -c1-200)"
            fi
            ;;
        mp-cli)
            build "$run" -Pproduction -Dvaadin.contentSecurityPolicy=strict || { RESULT[$run]="build failed"; continue; }
            RESULT[$run]="build info: $(build_info) [$(bundle_line "$LOGS/build-$run.log")]"
            ;;
        mp-control)
            build "$run" -Pproduction,requires-bundle-control || { RESULT[$run]="build failed"; continue; }
            # Before the run: verify repackages the jar from target/classes,
            # which has no build info file
            info=$(build_info)
            bline=$(bundle_line "$LOGS/build-$run.log")
            rm -f app/target/server.log
            $MVN -B verify -pl app -Pit,requires-bundle-control $V -Dmaven.main.skip=true \
                -Dit.test=RequiresBundleIT -Dit.strings=true "-Dit.cspArg=$NONE" \
                >"$LOGS/$run.log" 2>&1
            cp app/target/server.log "$LOGS/$run-server.log" 2>/dev/null
            RESULT[$run]="$(grep -E "Tests run:" "$LOGS/$run.log" | tail -1 | sed 's/^\[[A-Z]*\] //') (RB0 sent as a string and fails) [build: $bline; build info: $info]"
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
