#!/usr/bin/env bash
#
# Runs the cases of vaadin/flow#27568 (a @JsDefinitionImport module that the
# build can not find stops the build) and checks each result.
#
# Install Flow with the PR first (see README.md). Then, from the project root:
#
#   scripts/27568-cases.sh            # all cases
#   scripts/27568-cases.sh --list     # the case names
#   scripts/27568-cases.sh addon-missing-module-used class-in-app
#   scripts/27568-cases.sh -v addon-missing-module-used  # also show the Maven output
#
# Uses only Maven, grep and curl. Set MVN to use another Maven, and
# MAVEN_ARGS (Maven 3.9+) for extra flags, for example a private local
# repository:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/27568-cases.sh
#
# The Maven output of each case is in target/cases/<case>.log. The
# development mode cases start the application on port 8080, which must be
# free. At the end the add-on is installed again without profiles.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
LOGS="$ROOT/target/cases"
PORT=8080
FRONTEND=app/src/main/frontend
ADDON_FRONTEND=addon/src/main/resources/META-INF/frontend
GENERATED=$FRONTEND/generated/vaadin-js-definitions.js
BUILD=app/target/classes/META-INF/VAADIN/webapp/VAADIN/build

# Files a case adds, removed again on exit
TEMP_FILES=()
DEV_PID=
TAIL_PID=

ALL_CASES=(
    unreached-missing
    missing-module
    missing-module-rebuild
    missing-module-fixed
    module-missing
    missing-package
    addon-missing-module-unused
    addon-missing-module-used
    addon-missing-module-added
    class-in-app
    class-in-app-reached
    class-in-addon-unused
    class-in-addon-reached
    dev-missing-module
    dev-unreached-missing
    dev-addon-missing-module-unused
    dev-class-in-app
)

declare -A DESCRIPTION=(
    [unreached-missing]="U0, U6 work and the unreached U8 does not stop the production build (UnreachedMissingIT)"
    [missing-module]="U1-U5, U7: missing ./ files of the project stop the build before Vite"
    [missing-module-rebuild]="with a saved bundle, two builds in a row both ask for a build and fail"
    [missing-module-fixed]="after the missing files are added, the build passes"
    [module-missing]="U9: the module of a JsModuleInvokers definition is missing"
    [missing-package]="an npm package that is not installed: Vite stops the build (no change)"
    [addon-missing-module-unused]="J1: the add-on has BrokenBox, no route uses it: the production build passes"
    [addon-missing-module-used]="J2: a route uses BrokenBox, whose module is not in the jar: the build stops"
    [addon-missing-module-added]="J2 with the module added to the jar: the build passes"
    [class-in-app]="C1: @JsDefinitionImport on an unused class of the application: the production build passes"
    [class-in-app-reached]="C3: a route uses an application class with @JsDefinitionImport: the build stops"
    [class-in-addon-unused]="C2: @JsDefinitionImport on an unused add-on class: the production build passes"
    [class-in-addon-reached]="C4: a route uses the add-on class with @JsDefinitionImport: the build stops"
    [dev-missing-module]="development mode, missing-module: every page shows the error"
    [dev-unreached-missing]="development mode, unreached U8: every page shows the error"
    [dev-addon-missing-module-unused]="J3: development mode, BrokenBox not used: every page shows the error"
    [dev-class-in-app]="C5: development mode, unused application class with @JsDefinitionImport: every page shows the error"
)

PASSED=()
FAILED=()

cleanup() {
    stop_dev
    if [[ -n $TAIL_PID ]]; then
        kill "$TAIL_PID" 2>/dev/null
    fi
    if ((${#TEMP_FILES[@]})); then
        rm -f "${TEMP_FILES[@]}"
    fi
}
trap cleanup EXIT
trap 'exit 130' INT TERM

# --- Helpers ---------------------------------------------------------------

# Runs Maven with the output in the log of the current case
mvn_log() {
    "$MVN" "$@" >>"$LOG" 2>&1
}

install_addon() {
    mvn_log clean install -DskipTests -pl addon "$@"
}

fresh_bundle() {
    rm -rf app/src/main/bundles
}

# Records why the current case failed; the case goes on, so that every
# problem is listed
problem() {
    PROBLEMS+=("$1")
}

expect_exit() {
    local expected=$1 actual=$2 what=$3
    if [[ $expected == pass && $actual -ne 0 ]]; then
        problem "$what failed (exit $actual), expected it to pass"
    elif [[ $expected == fail && $actual -eq 0 ]]; then
        problem "$what passed, expected it to fail"
    fi
}

expect_in_log() {
    local text
    for text in "$@"; do
        grep -qF -- "$text" "$LOG" || problem "the log has no: $text"
    done
}

expect_not_in_log() {
    local text
    for text in "$@"; do
        grep -qF -- "$text" "$LOG" && problem "the log has: $text"
    done
}

expect_not_in_bundle() {
    local text
    for text in "$@"; do
        if [[ -d $BUILD ]] && grep -rqF -- "$text" "$BUILD"; then
            problem "the bundle has: $text"
        fi
    done
}

add_temp_file() {
    local file=$1 content=$2
    printf '%s\n' "$content" >"$file"
    TEMP_FILES+=("$file")
}

remove_temp_file() {
    local file=$1 kept=() f
    rm -f "$file"
    for f in "${TEMP_FILES[@]}"; do
        [[ $f != "$file" ]] && kept+=("$f")
    done
    TEMP_FILES=("${kept[@]+"${kept[@]}"}")
}

port_in_use() {
    curl -s -o /dev/null --max-time 2 "http://localhost:$PORT/"
}

# Starts the application in development mode, in its own process group, and
# waits until the frontend build has ended either way
start_dev() {
    if port_in_use; then
        problem "port $PORT is in use; stop what runs there first"
        return 1
    fi
    fresh_bundle
    setsid "$MVN" clean spring-boot:run -pl app \
        -Dspring-boot.run.arguments=--vaadin.launch-browser=false "$@" \
        >>"$LOG" 2>&1 &
    DEV_PID=$!
    local waited=0
    until grep -qE "Started Application|BUILD FAILURE" "$LOG"; do
        sleep 2
        waited=$((waited + 2))
        if ((waited > 400)); then
            problem "the application did not start in 400 s"
            return 1
        fi
    done
    waited=0
    until grep -qE "node tasks failed|frontend bundle built|BUILD FAILURE" "$LOG"; do
        sleep 2
        waited=$((waited + 2))
        if ((waited > 300)); then
            problem "the frontend build did not end in 300 s"
            return 1
        fi
    done
}

stop_dev() {
    if [[ -n $DEV_PID ]]; then
        kill -TERM -- "-$DEV_PID" 2>/dev/null
        wait "$DEV_PID" 2>/dev/null
        DEV_PID=
        local waited=0
        while port_in_use && ((waited < 30)); do
            sleep 1
            waited=$((waited + 1))
        done
    fi
}

# The page every view shows when the dev bundle build stopped
expect_dev_error_page() {
    local page
    page=$(curl -s --max-time 30 "http://localhost:$PORT/")
    local text
    for text in "The Vite dev server failed to start" "$@"; do
        grep -qF -- "$text" <<<"$page" || problem "the page has no: $text"
    done
}

# --- Cases -----------------------------------------------------------------

case_unreached-missing() {
    install_addon
    fresh_bundle
    mvn_log clean -Pit,unreached-missing verify -pl app \
        -Dit.test=UnreachedMissingIT
    expect_exit pass $? "the build with UnreachedMissingIT"
    expect_in_log "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0"
    expect_not_in_log "Can not find the module"
}

MISSING_MODULE_ITEMS=(
    'org.vaadin.example.missingmodule.MissingModuleView$ChildMissingJs (method childCall)'
    'org.vaadin.example.missingmodule.MissingModuleView$MissingModuleJs (methods call, focus, show)'
    'org.vaadin.example.missingmodule.MissingModuleView$PageMissingJs (method shout)'
)

case_missing-module() {
    install_addon
    fresh_bundle
    mvn_log clean -Pmissing-module package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log "Can not find the modules that these JavaScript definitions import:" \
        "${MISSING_MODULE_ITEMS[@]}" \
        "'./acme-does-not-exist.js'" "'./acme-child-missing.js'" \
        "'./acme-page-missing.js'"
    # Stopped before Vite; the inherited method with a resolved import is
    # not listed
    expect_not_in_log "UNLOADABLE_DEPENDENCY" "Rolldown failed" "parentFormatted"
}

case_missing-module-rebuild() {
    install_addon
    fresh_bundle
    mvn_log clean -Punreached-missing package -DskipTests -pl app
    expect_exit pass $? "the build that saves the bundle"
    [[ -f app/src/main/bundles/prod.bundle ]] ||
        problem "no app/src/main/bundles/prod.bundle after the first build"
    local run
    for run in 1 2; do
        : >"$LOG.run"
        "$MVN" clean -Pmissing-module package -DskipTests -pl app \
            >"$LOG.run" 2>&1
        local status=$?
        cat "$LOG.run" >>"$LOG"
        expect_exit fail $status "missing-module build $run"
        grep -qF "A production mode bundle build is needed" "$LOG.run" ||
            problem "build $run did not ask for a bundle build"
        grep -qF "Can not find the modules" "$LOG.run" ||
            problem "build $run did not fail on the missing modules"
    done
    rm -f "$LOG.run"
    expect_not_in_log "A production mode bundle build is not needed"
}

case_missing-module-fixed() {
    install_addon
    add_temp_file "$FRONTEND/acme-does-not-exist.js" \
        'export default (text) => `missing:${text}`;'
    add_temp_file "$FRONTEND/acme-child-missing.js" \
        'export const child = (text) => `child:${text}`;'
    add_temp_file "$FRONTEND/acme-page-missing.js" \
        'export const shout = (text) => text.toUpperCase();'
    fresh_bundle
    mvn_log clean -Pmissing-module package -DskipTests -pl app
    expect_exit pass $? "the build with the files added"
    local module
    for module in acme-does-not-exist.js acme-child-missing.js acme-page-missing.js; do
        grep -qF "$module" "$GENERATED" ||
            problem "$GENERATED does not import $module"
    done
    remove_temp_file "$FRONTEND/acme-does-not-exist.js"
    remove_temp_file "$FRONTEND/acme-child-missing.js"
    remove_temp_file "$FRONTEND/acme-page-missing.js"
}

case_module-missing() {
    install_addon
    fresh_bundle
    mvn_log clean -Pmodule-missing package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log "Can not find the module that this JavaScript definition imports:" \
        'org.vaadin.example.modulemissing.ModuleMissingView$MissingModuleJs (method initLazy)' \
        "'./acme-module-does-not-exist.js'"
}

case_missing-package() {
    install_addon
    fresh_bundle
    mvn_log clean -Pmissing-package package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log 'Rolldown failed to resolve import "acme-not-installed-package"'
}

case_addon-missing-module-unused() {
    install_addon -Pmissing-jar-module
    fresh_bundle
    mvn_log clean package -DskipTests -pl app
    expect_exit pass $? "the build"
    expect_not_in_log "Can not find the module"
    expect_not_in_bundle "acme-broken-missing" "BrokenBox"
}

case_addon-missing-module-used() {
    install_addon -Pmissing-jar-module
    fresh_bundle
    mvn_log clean -Pmissing-jar-module package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log "Can not find the module that this JavaScript definition imports:" \
        'com.acme.addon.BrokenBox$BrokenBoxJs (method show)' \
        "'./acme-broken-missing.js'" \
        "is in META-INF/frontend or META-INF/resources/frontend of the class path"
}

case_addon-missing-module-added() {
    add_temp_file "$ADDON_FRONTEND/acme-broken-missing.js" \
        'export const paint = (element, text) => { element.textContent = `painted ${text}`; };'
    install_addon -Pmissing-jar-module
    fresh_bundle
    mvn_log clean -Pmissing-jar-module package -DskipTests -pl app
    expect_exit pass $? "the build with the module in the jar"
    grep -qF "jar-resources/acme-broken-missing.js" "$GENERATED" ||
        problem "$GENERATED does not import jar-resources/acme-broken-missing.js"
    remove_temp_file "$ADDON_FRONTEND/acme-broken-missing.js"
}

MISPLACED_HEADING="Can not use @JsDefinitionImport on this class"

case_class-in-app() {
    install_addon
    fresh_bundle
    mvn_log clean -Pimport-on-class package -DskipTests -pl app
    expect_exit pass $? "the build (nothing uses ImportOnClass)"
    expect_not_in_log "$MISPLACED_HEADING"
}

case_class-in-app-reached() {
    install_addon
    fresh_bundle
    mvn_log clean -Pimport-on-class-reached package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log "$MISPLACED_HEADING" \
        "org.vaadin.example.importonclassreached.ReachedImportOnClass"
}

case_class-in-addon-unused() {
    install_addon -Pimport-on-class
    fresh_bundle
    mvn_log clean package -DskipTests -pl app
    expect_exit pass $? "the build (nothing uses com.acme.addon.MisplacedImport)"
    expect_not_in_log "$MISPLACED_HEADING"
}

case_class-in-addon-reached() {
    install_addon -Pimport-on-class
    fresh_bundle
    mvn_log clean -Paddon-import-on-class-reached package -DskipTests -pl app
    expect_exit fail $? "the build"
    expect_in_log "$MISPLACED_HEADING" "com.acme.addon.MisplacedImport"
}

case_dev-missing-module() {
    install_addon
    start_dev -Pmissing-module && expect_dev_error_page \
        "Can not find the modules that these JavaScript definitions import:" \
        "${MISSING_MODULE_ITEMS[@]}"
    stop_dev
}

case_dev-unreached-missing() {
    install_addon
    start_dev -Punreached-missing && expect_dev_error_page \
        'org.vaadin.example.unreachedmissing.UnreachedMissing$UnreachedMissingJs (method call)'
    stop_dev
}

case_dev-addon-missing-module-unused() {
    install_addon -Pmissing-jar-module
    start_dev && expect_dev_error_page \
        'com.acme.addon.BrokenBox$BrokenBoxJs (method show)'
    stop_dev
}

case_dev-class-in-app() {
    install_addon
    start_dev -Pimport-on-class && expect_dev_error_page \
        "$MISPLACED_HEADING" "org.vaadin.example.importonclass.ImportOnClass"
    stop_dev
}

# --- Main ------------------------------------------------------------------

VERBOSE=0
while [[ ${1:-} == -* ]]; do
    case $1 in
    --list | -h | --help)
        for name in "${ALL_CASES[@]}"; do
            printf '%-33s %s\n' "$name" "${DESCRIPTION[$name]}"
        done
        exit 0
        ;;
    -v | --verbose)
        VERBOSE=1
        ;;
    *)
        echo "Unknown option: $1 (use -v, --list)" >&2
        exit 2
        ;;
    esac
    shift
done

CASES=("$@")
((${#CASES[@]})) || CASES=("${ALL_CASES[@]}")
for name in "${CASES[@]}"; do
    if [[ -z ${DESCRIPTION[$name]+set} ]]; then
        echo "Unknown case: $name (see --list)" >&2
        exit 2
    fi
done

mkdir -p "$LOGS"
"$MVN" -q -N install >"$LOGS/parent.log" 2>&1 || {
    echo "Could not install the parent POM, see $LOGS/parent.log" >&2
    exit 2
}

for name in "${CASES[@]}"; do
    LOG="$LOGS/$name.log"
    : >"$LOG"
    PROBLEMS=()
    if ((VERBOSE)); then
        # Shows the log while the case runs, then the result under it
        printf '\n===== %s: %s\n' "$name" "${DESCRIPTION[$name]}"
        tail -n +1 -f "$LOG" &
        TAIL_PID=$!
        "case_$name"
        sleep 1
        kill "$TAIL_PID" 2>/dev/null
        wait "$TAIL_PID" 2>/dev/null
        TAIL_PID=
        printf '===== %-33s ... ' "$name"
    else
        printf '%-33s ... ' "$name"
        "case_$name"
    fi
    if ((${#PROBLEMS[@]})); then
        echo "FAIL"
        printf '    - %s\n' "${PROBLEMS[@]}"
        FAILED+=("$name")
    else
        echo "ok"
        PASSED+=("$name")
    fi
    echo "    log: $LOG"
done

printf '\nRestoring the add-on without profiles ... '
"$MVN" clean install -DskipTests -pl addon >"$LOGS/restore-addon.log" 2>&1 &&
    echo "done" || echo "FAILED, see $LOGS/restore-addon.log"

echo
echo "${#PASSED[@]} passed, ${#FAILED[@]} failed${FAILED[*]:+: ${FAILED[*]}}"
((${#FAILED[@]} == 0))
