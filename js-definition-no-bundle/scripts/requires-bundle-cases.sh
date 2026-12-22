#!/usr/bin/env bash
#
# Cases of vaadin/flow#28107: @JsExpression(requiresBundle = true), on the
# routes /requires-bundle (profile requires-bundle) and
# /requires-bundle-control (profile requires-bundle-control). The JavaScript
# reads VITE_ENABLED, which the build replaces with true: it works from the
# bundle and fails as a string (ReferenceError).
#
#   rb-dev-off      development mode, CSP off, no project bundle: the
#                   development bundle is rebuilt for BuildConstantJs and
#                   BuildConstantChildJs (RB1-RB3), which are not sent as
#                   strings, and every row works (RequiresBundleIT)
#   rb-dev-strict   the same with strict: rebuilt anyway, every row works
#   rb-control-off  the RB1 JavaScript without the attribute, CSP off: no
#                   rebuild, sent as a string, fails in the browser, in every
#                   Flow version. Shows what the attribute is for
#   rb-prod-off     production build, CSP off: in the bundle, every row works
#   rb-hotswap      the dev loop, CSP off: a change of the requiresBundle
#                   function H5 must restart (frontend imports changed) and
#                   rebuild the development bundle; then H5 shows the change
#   rb-hotswap-add  the dev loop, CSP off, nothing needs the bundle at start:
#                   requiresBundle added by hotswap to JavaScript that ran as
#                   a string (H6 on the definition, H7 in a parent interface
#                   without @JsDefinition, both with a plain apply: must
#                   restart; H9 as H7 with the interface in its own file;
#                   H8 with apply --no-restart: the server must warn; H10 as
#                   H8 in a parent interface in its own file)
#
# The attribute does not exist before #28107, so the application compiles
# only against #28107. To run the cases on an older Flow, set
# COMPILE_MAVEN_ARGS to the Maven arguments of a Flow with #28107 and
# MAVEN_ARGS to those of the older Flow: the classes are compiled with the
# first and run with the second, which ignores the attribute. rb-hotswap
# compiles in the dev loop, so it runs only on a Flow with #28107.
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2-pr -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/requires-bundle-cases.sh
#   COMPILE_MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2-pr -Dmaven.repo.local.tail=$HOME/.m2" \
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2-base -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/requires-bundle-cases.sh rb-dev-off rb-control-off
#
# Logs are in cases-requires-bundle/ (or $LOGS). The application runs on
# port 8080, which must be free.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
VAADIN_VERSION=${VAADIN_VERSION:-25.5-SNAPSHOT}
LOGS=${LOGS:-$ROOT/cases-requires-bundle}
RUN_ARGS=${MAVEN_ARGS:-}
COMPILE_ARGS=${COMPILE_MAVEN_ARGS:-$RUN_ARGS}
SPLIT=no
[ "$COMPILE_ARGS" != "$RUN_ARGS" ] && SPLIT=yes
V="-Dvaadin.version=$VAADIN_VERSION"

ALL_RUNS=(rb-dev-off rb-dev-strict rb-control-off rb-prod-off rb-hotswap
    rb-hotswap-add)
RUNS=("$@")
[ ${#RUNS[@]} -eq 0 ] && RUNS=("${ALL_RUNS[@]}")

mkdir -p "$LOGS"
declare -A RESULT

clean_frontend() {
    rm -rf app/src/main/bundles app/src/main/dev-bundle app/target/dev-bundle \
        app/src/main/frontend app/node_modules app/package.json \
        app/package-lock.json app/pnpm-lock.yaml app/tsconfig.json \
        app/types.d.ts app/vite.config.ts app/vite.generated.ts
}

# Builds the add-on and the application. $1 a name, the rest Maven
# arguments. With COMPILE_MAVEN_ARGS, compiles with that Flow first and then
# builds with the Flow under test without compiling the application
build() {
    local name=$1
    shift
    clean_frontend
    if [ $SPLIT = yes ]; then
        # Without the production profile, so that the Flow under test makes
        # the production bundle, not the Flow the classes are compiled with
        local compile_args=() arg
        for arg in "$@"; do
            compile_args+=("$(echo "$arg" | sed -E 's/^-Pproduction,/-P/; s/^-Pproduction$//')")
        done
        MAVEN_ARGS="$COMPILE_ARGS" $MVN -B clean install -DskipTests $V \
            "${compile_args[@]}" >"$LOGS/compile-$name.log" 2>&1 || return 1
        clean_frontend
        MAVEN_ARGS="$RUN_ARGS" $MVN -B install -DskipTests $V \
            -Dmaven.main.skip=true "$@" >"$LOGS/build-$name.log" 2>&1
    else
        MAVEN_ARGS="$RUN_ARGS" $MVN -B clean install -DskipTests $V "$@" \
            >"$LOGS/build-$name.log" 2>&1
    fi
}

# Runs RequiresBundleIT. $1 run, $2 CSP mode, $3 strings expected, rest
# Maven arguments
run_it() {
    local run=$1 csp=$2 strings=$3
    shift 3
    rm -f app/target/server.log
    MAVEN_ARGS="$RUN_ARGS" $MVN -B verify -pl app -Pit $V \
        -Dmaven.main.skip=true -Dit.test=RequiresBundleIT \
        -Dit.csp="$csp" -Dit.strings="$strings" "$@" \
        >"$LOGS/$run.log" 2>&1
    cp app/target/server.log "$LOGS/$run-server.log" 2>/dev/null
    local tests
    tests=$(grep -E "^\[(ERROR|WARNING|INFO)\] Tests run:" "$LOGS/$run.log" \
        | tail -1 | sed 's/^\[[A-Z]*\] //')
    grep -E "^\[ERROR\]   [A-Za-z]+IT\." "$LOGS/$run.log" \
        | sed -E 's/^\[ERROR\]   [A-Za-z]+IT\./   failed: /; s/:[0-9].*//' | sort -u
    RESULT[$run]="${tests:-no tests run, see $LOGS/$run.log}"
}

bundle_line() {
    grep -hoE "A [a-z_ ]+ mode bundle build is (not )?needed" "$@" 2>/dev/null \
        | sort -u | paste -sd ';' -
}

# Where the dev bundle check put each definition: "rebuilt" when the line of
# JavaScript the bundle does not carry names it, "string" when the line of
# JavaScript sent as a string does, or "-". $1 server log, rest names
placement() {
    local log=$1 out= name
    shift
    local needs strings
    needs=$(grep -h "Detected JavaScript that the bundle does not carry" "$log" | head -1)
    strings=$(grep -h "which is sent to the browser as a string" "$log" | head -1)
    for name in "$@"; do
        if [[ $needs == *"\$$name"* ]]; then
            out="$out $name=rebuilt"
        elif [[ $strings == *"\$$name"* ]]; then
            out="$out $name=string"
        else
            out="$out $name=-"
        fi
    done
    echo "${out# }"
}

# The dev loop (rb-hotswap), as in scripts/hotswap-cases.sh. The dev loop
# compiles only src/main/java, not the source folder a profile adds, so the
# view is copied there for the run and removed afterwards
SRC_VIEW=app/src/requires-bundle/java/org/vaadin/example/nobundle/requires/RequiresBundleView.java
VIEW=app/src/main/java/org/vaadin/example/nobundle/requires/RequiresBundleView.java
APPLOG=app/target/devloop/app.log
DEV=app/.vaadin/vaadin-dev
HOT_FAILED=0

loop() {
    timeout 900 "$DEV" "$@" >"$LOGS/last-loop.log" 2>&1
    grep -E "^(redefine|compiling|hot-reload|restart|restarting|error|ERR)" \
        "$LOGS/last-loop.log" | sed 's/^/   loop: /'
}

frontend() {
    local got=no
    grep -q "frontend imports changed" "$LOGS/last-loop.log" && got=yes
    if [ "$got" = "$1" ]; then
        echo "   frontend imports changed: $got (as expected)"
    else
        echo "   frontend imports changed: $got, expected $1: FAILED"
        HOT_FAILED=1
    fi
}

check() {
    if (cd app && MAVEN_ARGS="$RUN_ARGS" $MVN -B \
        failsafe:integration-test failsafe:verify -Dit.test=HotswapIT \
        -Dit.route="${ROUTE:-requires-bundle}" "-Dit.expect=$1" \
        >"$LOGS/last-it.log" 2>&1); then
        echo "   page: OK ($1)"
    else
        echo "   page: FAILED, expected $1"
        grep -E "unexpected value|Browser console|Expected|Received" \
            "$LOGS/last-it.log" | head -4 | sed 's/^/     /'
        HOT_FAILED=1
    fi
}

hotswap() {
    if [ $SPLIT = yes ]; then
        RESULT[rb-hotswap]="not run: the dev loop compiles with the Flow under test, which needs #28107"
        return
    fi
    local repo daemon
    repo=$(echo "$RUN_ARGS" | grep -oE -- '-Dmaven.repo.local=[^ ]+' | cut -d= -f2)
    daemon=${DAEMON_JAR:-$(ls "${repo:-$HOME/.m2/repository}"/com/vaadin/flow-devloop-daemon/"$VAADIN_VERSION"/flow-devloop-daemon-*.jar 2>/dev/null | grep -v sources | tail -1)}
    if [ -z "$daemon" ]; then
        RESULT[rb-hotswap]="not run: no flow-devloop-daemon jar, set DAEMON_JAR"
        return
    fi
    export VAADIN_DEV_DAEMON_OPTS="-Dvaadin.dev.daemonJar=$daemon -Dvaadin.dev.maven=$(command -v "$MVN") -Dvaadin.frontend.hotdeploy=false"
    export MAVEN_ARGS="$RUN_ARGS $V"
    mkdir -p "$(dirname "$VIEW")"
    cp "$SRC_VIEW" "$VIEW"
    trap '$DEV shutdown >/dev/null 2>&1; rm -rf "$(dirname "$VIEW")"' EXIT
    clean_frontend
    rm -rf app/target/devloop
    if ! { $MVN -B -q install -DskipTests -pl addon >"$LOGS/hot-setup.log" 2>&1 \
        && (cd app && $MVN -B -q test-compile >>"$LOGS/hot-setup.log" 2>&1) \
        && (cd app && $MVN -B -q com.vaadin:flow-maven-plugin:"$VAADIN_VERSION":install-dev-cli >>"$LOGS/hot-setup.log" 2>&1); }; then
        RESULT[rb-hotswap]="setup failed, see $LOGS/hot-setup.log"
        return
    fi
    echo "   start, CSP off"
    loop start --app app --jvm-args "-Dvaadin.contentSecurityPolicyOverride=off -Dvaadin.launch-browser=false"
    grep -hE "bundle build is|Detected JavaScript" "$APPLOG" | sed -E 's/^.*: /   app: /; s/org\.vaadin\.example\.nobundle\.//g' | cut -c1-300
    check "h5=H5:true:v1"
    echo "   H5 plain apply: v1 -> v2"
    sed -i "s|'H5:' + VITE_ENABLED + ':v1'|'H5:' + VITE_ENABLED + ':v2'|" "$VIEW"
    loop apply --app app
    frontend yes
    grep -hE "bundle build is|Detected JavaScript" "$APPLOG" | sed -E 's/^.*: /   app: /; s/org\.vaadin\.example\.nobundle\.//g' | cut -c1-300
    check "h5=H5:true:v2"
    $DEV shutdown >/dev/null 2>&1
    rm -rf "$(dirname "$VIEW")"
    trap - EXIT
    export MAVEN_ARGS="$RUN_ARGS"
    if [ $HOT_FAILED -eq 0 ]; then
        RESULT[rb-hotswap]="all steps as expected"
    else
        RESULT[rb-hotswap]="FAILED, see above"
    fi
}

# rb-hotswap-add: requiresBundle added by hotswap to JavaScript that ran as a
# string (RequiresBundleHotView). Nothing needs the bundle at startup, so the
# development bundle lacks H6-H8. After the attribute is added the server
# sends their function ids, so the change needs a restart that rebuilds it
HOT_SRC=app/src/requires-bundle-hot/java/org/vaadin/example/nobundle/requires
HOT_DIR=app/src/main/java/org/vaadin/example/nobundle/requires
HOT_VIEW=$HOT_DIR/RequiresBundleHotView.java
HOT_PARENT=$HOT_DIR/HotSeparateParent.java

# Adds requiresBundle to the expression that sets the given text. $2 the
# file, the view by default
add_attribute() {
    local file=${2:-$HOT_VIEW}
    sed -i "s|'$1';\")|'$1';\", requiresBundle = true)|" "$file"
    grep -qF "'$1';\", requiresBundle = true)" "$file" \
        || { echo "   edit failed for $1"; HOT_FAILED=1; }
}

# Checks whether the app logged a warning naming $1 since line $2 of its log.
# $3 yes or no
warned() {
    local got=no
    tail -n +"$(($2 + 1))" "$APPLOG" | grep -E " WARN " | grep -q "$1" && got=yes
    tail -n +"$(($2 + 1))" "$APPLOG" | grep -E " WARN " | grep "$1" \
        | sed -E 's/^.*WARN [0-9]+ --- \[[^]]*\] [^:]*: /   app: /' | cut -c1-300
    if [ "$got" = "$3" ]; then
        echo "   warning about $1: $got (as expected)"
    else
        echo "   warning about $1: $got, expected $3: FAILED"
        HOT_FAILED=1
    fi
}

# Checks that the last apply did not fail inside the dev loop: no internal
# error and no NullPointerException, whose message starts with
# "Cannot invoke" when it is shown as the reason of a restart
no_internal_error() {
    if grep -qE "kind=internal|NullPointerException|Cannot invoke" "$LOGS/last-loop.log"; then
        echo "   dev loop failed inside: FAILED"
        grep -hE "kind=internal|NullPointerException|Cannot invoke" "$LOGS/last-loop.log" \
            | head -2 | cut -c1-300 | sed 's/^/     /'
        HOT_FAILED=1
    else
        echo "   no internal error (as expected)"
    fi
}

hotswap_add() {
    if [ $SPLIT = yes ]; then
        RESULT[rb-hotswap-add]="not run: the dev loop compiles with the Flow under test, which needs #28107"
        return
    fi
    local repo daemon
    repo=$(echo "$RUN_ARGS" | grep -oE -- '-Dmaven.repo.local=[^ ]+' | cut -d= -f2)
    daemon=${DAEMON_JAR:-$(ls "${repo:-$HOME/.m2/repository}"/com/vaadin/flow-devloop-daemon/"$VAADIN_VERSION"/flow-devloop-daemon-*.jar 2>/dev/null | grep -v sources | tail -1)}
    if [ -z "$daemon" ]; then
        RESULT[rb-hotswap-add]="not run: no flow-devloop-daemon jar, set DAEMON_JAR"
        return
    fi
    HOT_FAILED=0
    export VAADIN_DEV_DAEMON_OPTS="-Dvaadin.dev.daemonJar=$daemon -Dvaadin.dev.maven=$(command -v "$MVN") -Dvaadin.frontend.hotdeploy=false"
    export MAVEN_ARGS="$RUN_ARGS $V"
    mkdir -p "$HOT_DIR"
    cp "$HOT_SRC"/*.java "$HOT_DIR"
    trap '$DEV shutdown >/dev/null 2>&1; rm -rf "$HOT_DIR"' EXIT
    clean_frontend
    rm -rf app/target/devloop
    if ! { $MVN -B -q install -DskipTests -pl addon >"$LOGS/hot-add-setup.log" 2>&1 \
        && (cd app && $MVN -B -q test-compile >>"$LOGS/hot-add-setup.log" 2>&1) \
        && (cd app && $MVN -B -q com.vaadin:flow-maven-plugin:"$VAADIN_VERSION":install-dev-cli >>"$LOGS/hot-add-setup.log" 2>&1); }; then
        RESULT[rb-hotswap-add]="setup failed, see $LOGS/hot-add-setup.log"
        return
    fi
    local from
    echo "   start, CSP off"
    loop start --app app --jvm-args "-Dvaadin.contentSecurityPolicyOverride=off -Dvaadin.launch-browser=false"
    grep -hE "bundle build is|Detected JavaScript" "$APPLOG" | sed -E 's/^.*: /   app: /; s/org\.vaadin\.example\.nobundle\.//g' | cut -c1-300
    ROUTE=requires-bundle-hot check "h6=H6:v1,h7=H7:v1,h8=H8:v1,h9=H9:v1,h10=H10:v1,h11=H11:ok,h12=H12:ok,h13=H13:ok"

    # Without a restart the call of H8 can not work: the server now sends
    # the function id, which the development bundle lacks. The server must
    # say so, as it does for the other changes that need a restart
    echo "   H8: add requiresBundle, apply --no-restart (as an IDE hotswap)"
    from=$(wc -l <"$APPLOG")
    add_attribute H8:v1
    loop apply --app app --no-restart
    warned HotIdeJs "$from" yes
    # Only what changed: not the definitions that did not
    warned HotAddedJs "$from" no
    ROUTE=requires-bundle-hot check "h8=Not run"

    echo "   H10: add requiresBundle in a parent interface in its own file, apply --no-restart"
    from=$(wc -l <"$APPLOG")
    add_attribute H10:v1 "$HOT_DIR/HotIdeParent.java"
    loop apply --app app --no-restart
    warned HotIdeChildJs "$from" yes
    warned HotSeparateChildJs "$from" no
    ROUTE=requires-bundle-hot check "h10=Not run"

    # A fallback whose JavaScript did not change needs no restart
    echo "   H11: change a constant of a @JsStringFallback definition, apply --no-restart"
    from=$(wc -l <"$APPLOG")
    sed -i 's|String VERSION = "H11-v1";|String VERSION = "H11-v2";|' "$HOT_VIEW"
    grep -q 'H11-v2' "$HOT_VIEW" || { echo "   edit failed for H11"; HOT_FAILED=1; }
    loop apply --app app --no-restart
    warned HotFallbackJs "$from" no
    ROUTE=requires-bundle-hot check "h11=H11:ok"

    # Before any restart, while the bundle lacks HotMissingImportJs: an
    # import of a module that does not exist is told by the error about the
    # module, which a restart stops on too, not as a change that needs one
    echo "   H13: add an import of a missing module, apply --no-restart"
    from=$(wc -l <"$APPLOG")
    sed -i 's|// H13-import|@JsDefinitionImport(from = "./h13-missing.js", namespace = "h13") // H13-import|' "$HOT_VIEW"
    grep -q 'h13-missing.js' "$HOT_VIEW" || { echo "   edit failed for H13"; HOT_FAILED=1; }
    loop apply --app app --no-restart
    if tail -n +"$((from + 1))" "$APPLOG" | grep -q "h13-missing.js"; then
        echo "   error about the module: yes (as expected)"
    else
        echo "   error about the module: no, expected yes: FAILED"
        HOT_FAILED=1
    fi
    warned HotMissingImportJs "$from" no
    # Removed before the restarts below, which would stop on it
    sed -i 's|@JsDefinitionImport(from = "./h13-missing.js", namespace = "h13") // H13-import|// H13-import|' "$HOT_VIEW"
    loop apply --app app --no-restart
    ROUTE=requires-bundle-hot check "h13=H13:ok"

    # Before H7: a restart rebuilds the bundle with every definition
    echo "   H9: add requiresBundle in a parent interface in its own file, plain apply"
    add_attribute H9:v1 "$HOT_PARENT"
    loop apply --app app
    frontend yes
    ROUTE=requires-bundle-hot check "h9=H9:v1"

    echo "   H7: add requiresBundle in the parent interface, plain apply"
    add_attribute H7:v1
    loop apply --app app
    frontend yes
    ROUTE=requires-bundle-hot check "h7=H7:v1"

    echo "   H6: add requiresBundle on the definition, plain apply"
    add_attribute H6:v1
    loop apply --app app
    frontend yes
    ROUTE=requires-bundle-hot check "h6=H6:v1"

    # A fallback interface can not have a method without @JsExpression. The
    # dev loop must report that like any other mistake, not fail inside, and
    # must apply the fix once the method is removed
    echo "   H12: add void blur(); to a @JsStringFallback interface, plain apply"
    sed -i 's|// H12-method|void blur(); // H12-method|' "$HOT_VIEW"
    grep -q 'void blur(); // H12-method' "$HOT_VIEW" || { echo "   edit failed for H12"; HOT_FAILED=1; }
    loop apply --app app
    no_internal_error
    echo "   H12: remove the method again, plain apply"
    sed -i 's|void blur(); // H12-method|// H12-method|' "$HOT_VIEW"
    loop apply --app app
    no_internal_error
    if grep -qE "^ERR" "$LOGS/last-loop.log"; then
        echo "   apply of the fix failed: FAILED"
        HOT_FAILED=1
    fi
    ROUTE=requires-bundle-hot check "h12=H12:ok"

    $DEV shutdown >/dev/null 2>&1
    rm -rf "$HOT_DIR"
    trap - EXIT
    export MAVEN_ARGS="$RUN_ARGS"
    if [ $HOT_FAILED -eq 0 ]; then
        RESULT[rb-hotswap-add]="all steps as expected"
    else
        RESULT[rb-hotswap-add]="FAILED, see above"
    fi
}

echo "Flow under test: ${RUN_ARGS:-default}; compiled with: $([ $SPLIT = yes ] && echo "$COMPILE_ARGS" || echo same)"
for run in "${RUNS[@]}"; do
    echo "== $run"
    case $run in
        rb-dev-off | rb-dev-strict)
            csp=${run#rb-dev-}
            build "$run" -Prequires-bundle || { RESULT[$run]="build failed, see $LOGS"; continue; }
            clean_frontend
            run_it "$run" "$csp" false -Pdevelopment,requires-bundle
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")] $(placement "$LOGS/$run-server.log" BuildConstantJs BuildConstantChildJs HotRequiresJs)"
            ;;
        rb-control-off)
            build "$run" -Prequires-bundle-control || { RESULT[$run]="build failed, see $LOGS"; continue; }
            clean_frontend
            run_it "$run" off true -Pdevelopment,requires-bundle-control
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")] $(placement "$LOGS/$run-server.log" UnmarkedConstantJs)"
            ;;
        rb-prod-off)
            build "$run" -Pproduction,requires-bundle || { RESULT[$run]="build failed, see $LOGS"; continue; }
            run_it "$run" off false -Prequires-bundle
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/build-$run.log")]"
            ;;
        rb-hotswap)
            hotswap
            ;;
        rb-hotswap-add)
            hotswap_add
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
    printf '  %-16s %s\n' "$run" "${RESULT[$run]:-not run}"
done
