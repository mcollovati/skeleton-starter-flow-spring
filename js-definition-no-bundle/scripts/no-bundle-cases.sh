#!/usr/bin/env bash
#
# Runs the scenarios of vaadin/flow#27884 for an application whose only
# JavaScript comes from add-on definitions that need no bundle (see
# README.md):
#
#   dev-off          development mode, CSP off: no dev bundle build, the
#                    JavaScript is sent as strings
#   dev-warn, dev-strict
#                    development mode, CSP warn or strict: a dev bundle is
#                    built and has the functions (vaadin/flow#28105 reads the
#                    mode in the dev bundle check)
#   dev-hotdeploy-off, dev-hotdeploy-strict
#                    development mode with the frontend development server:
#                    nothing is sent as a string
#   bundled-import-forms
#                    a project dev bundle with P1-P8 (a dev-strict run makes
#                    it), then the import-forms profile with CSP off: the
#                    startup log must list each F* definition as a reason to
#                    rebuild and each S* one as sent as a string
#   bundled-fallback-off, bundled-fallback-warn, bundled-fallback-strict
#                    the same project dev bundle, then the string-fallback
#                    profile (a @JsStringFallback interface it lacks): kept
#                    with off, rebuilt with warn and strict; the string call
#                    works in all three (StringFallbackIT)
#   dev-project-off  development mode, CSP off, with a dev bundle that a seed
#                    run (-Pseed, without the add-on) made with this Flow: no
#                    new build, the JavaScript is sent as strings. Not run by
#                    default: the nightly pre-compiled dev bundle now matches
#                    this Flow, so the seed run builds nothing (dev-off covers
#                    the case)
#   prod-off         production build for CSP off (vaadin/flow#28173): no
#                    bundle build, the JavaScript is sent as strings
#   prod-strict      production build for CSP strict: a bundle is built
#   The reuse-* runs are for the prototype
#   vaadin/flow#27889 and are not run by default:
#   reuse-off        built with vaadin.reuse.production.bundle, CSP off: no
#                    bundle build, the JavaScript is sent as strings
#   reuse-project-off  the same, but the build reuses a bundle of the
#                    project that a seed build (-Pseed, without the add-on)
#                    made with this Flow. Needed while the pre-compiled
#                    bundle has a client older than this Flow
#   reuse-warn       the same build, CSP warn: the application must not start
#   reuse-strict     the same build, CSP strict: the application must not start
#   reuse-force      vaadin.reuse.production.bundle with
#                    vaadin.force.production.build: the build must fail
#   reuse-needs-import, reuse-needs-requires-bundle,
#   reuse-needs-relative-import, reuse-needs-package-import
#                    vaadin.reuse.production.bundle with a route that needs a
#                    bundle (profile of the same name without "reuse-"): the
#                    build must fail
#   needs-import, needs-requires-bundle, needs-relative-import,
#   needs-package-import
#                    the same routes in a default production build: the build
#                    must pass, so the failures above come from the setting
#
# Install Flow with the change first (see README.md). Then, from the project
# root:
#
#   scripts/no-bundle-cases.sh                 # all runs
#   scripts/no-bundle-cases.sh dev-off reuse-off
#   VAADIN_VERSION=25.5-SNAPSHOT scripts/no-bundle-cases.sh
#
# FLOW_VERSION sets Flow apart from the platform, for example Flow with the
# change on a released platform, whose components and pre-compiled bundles
# match each other (nightly snapshots of them often do not):
#
#   VAADIN_VERSION=25.4.0-rc5 FLOW_VERSION=25.5-SNAPSHOT scripts/no-bundle-cases.sh
#
# Uses only Maven and java. Set MVN to use another Maven, and MAVEN_ARGS
# (Maven 3.9+) for extra flags, for example a private local repository:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/no-bundle-cases.sh
#
# The Maven output and server log of each run are in cases-no-bundle/ (git
# ignores it). The application runs on port 8080, which must be free.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
LOGS="$ROOT/cases-no-bundle"
VERSION_ARG=()
if [ -n "${VAADIN_VERSION:-}" ]; then
    VERSION_ARG=("-Dvaadin.version=$VAADIN_VERSION")
fi
if [ -n "${FLOW_VERSION:-}" ]; then
    VERSION_ARG+=("-Dflow.version=$FLOW_VERSION")
fi
REUSE=-Dvaadin.reuse.production.bundle=true
FORCE=-Dvaadin.force.production.build=true
JAR=app/target/no-bundle-app-1.0-SNAPSHOT.jar

# The runs without arguments. The reuse-* runs are for the prototype
# vaadin/flow#27889; name them to run them
ALL_RUNS=(dev-off dev-warn dev-strict dev-hotdeploy-off dev-hotdeploy-strict
    bundled-import-forms bundled-fallback-off bundled-fallback-warn
    bundled-fallback-strict prod-off prod-strict needs-import
    needs-relative-import needs-package-import needs-requires-bundle)
RUNS=("$@")
if [ ${#RUNS[@]} -eq 0 ]; then
    RUNS=("${ALL_RUNS[@]}")
fi

mkdir -p "$LOGS"
# The project dev bundle of the bundled-* runs, made once per invocation
SEED="$LOGS/seed-bundles"
rm -rf "$SEED"
BUILT=-none-
declare -A RESULT

# Removes what a build or a development mode run leaves in the project, so
# that no run reuses a bundle of another one
clean_frontend() {
    rm -rf app/src/main/bundles app/src/main/dev-bundle app/target/dev-bundle \
        app/src/main/frontend \
        app/node_modules app/package.json app/package-lock.json \
        app/pnpm-lock.yaml app/tsconfig.json app/types.d.ts \
        app/vite.config.ts app/vite.generated.ts
}

# Builds the add-on and the application. $1 is a name for the build, the
# rest are Maven arguments. Returns the Maven exit code
build() {
    local name=$1
    shift
    if [ "$BUILT" = "$name" ]; then
        return 0
    fi
    echo "== build $name"
    # KEEP_BUNDLES=1 keeps a bundle that a seed run saved
    [ "${KEEP_BUNDLES:-}" = 1 ] || clean_frontend
    BUILT=-none-
    $MVN -B clean install -DskipTests "${VERSION_ARG[@]}" "$@" \
        >"$LOGS/build-$name.log" 2>&1
    local status=$?
    [ $status -eq 0 ] && BUILT=$name
    return $status
}

# What the build log says about the bundle
bundle_line() {
    grep -hoE "A [a-z_ ]+ mode bundle build is (not )?needed|Frontend build requested\.|reuse the existing one with 'reuseProductionBundle'|can not both be set" \
        "$@" 2>/dev/null | sort -u | paste -sd ';' -
}

# Runs NoBundleIT. $1 run name, $2 CSP mode, $3 strings expected, rest extra
# Maven arguments
run_it() {
    local run=$1 csp=$2 strings=$3
    shift 3
    rm -f app/target/server.log
    $MVN -B verify -pl app -Pit "${VERSION_ARG[@]}" -Dit.test="${IT:-NoBundleIT}" \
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

# Makes the project dev bundle of the bundled-* runs: a development mode run
# with the CSP mode strict, which builds a dev bundle with P1-P8 and saves it
# in app/src/main/bundles. A later profile adds definitions that it lacks.
# (The pre-compiled dev bundle of the nightly platform matches this Flow, so
# a run without the add-on builds nothing and can not seed one.)
seed_bundled() {
    [ -f "$SEED/dev.bundle" ] && return 0
    build dev || return 1
    clean_frontend
    run_it seed-bundled strict false -Pdevelopment
    [ -f app/src/main/bundles/dev.bundle ] || return 1
    cp -r app/src/main/bundles "$SEED"
}

# Puts the seeded project dev bundle back after a build cleaned it
restore_seed() {
    rm -rf app/src/main/bundles app/target/dev-bundle
    cp -r "$SEED" app/src/main/bundles
}

# The startup lines of the dev bundle check: what it rebuilds for, and what
# it sends as strings
needs_line() {
    grep -h "Detected JavaScript that the bundle does not carry" "$1" | head -1
}
strings_line() {
    grep -h "which is sent to the browser as a string" "$1" | head -1
}

# Checks the import-forms classification in a server log: each F* must be in
# the "does not carry" line, each S* in the strings line and not the other
forms_check() {
    local log=$1 needs strings wrong=
    needs=$(needs_line "$log")
    strings=$(strings_line "$log")
    for f in F1 F2 F3 F4 F5 F6 F7; do
        [[ $needs == *"ImportFormsView\$$f"* ]] || wrong="$wrong $f-not-rebuilt"
    done
    # Event types are named by their class
    [[ $needs == *"ImportFormsView\$F8Event"* ]] || wrong="$wrong F8-not-rebuilt"
    # F7 mixes both kinds of method, so it is in both lines
    [[ $strings == *"ImportFormsView\$F7MixedJs"* ]] || wrong="$wrong F7-plain-not-string"
    for s in S1 S2 S3 S4 S5; do
        [[ $strings == *"ImportFormsView\$$s"* ]] || wrong="$wrong $s-not-string"
        [[ $needs == *"ImportFormsView\$$s"* ]] && wrong="$wrong $s-rebuilt"
    done
    echo "${wrong:- all forms as expected}"
}

# Starts the jar with a CSP mode and expects it to refuse to start
expect_refused() {
    local run=$1 csp=$2
    timeout 120 java -Dvaadin.launch-browser=false -jar "$JAR" \
        --server.port=8080 --vaadin.contentSecurityPolicyOverride="$csp" \
        >"$LOGS/$run-server.log" 2>&1 &
    local pid=$!
    local refused=
    for _ in $(seq 1 120); do
        if ! kill -0 $pid 2>/dev/null; then
            break
        fi
        if grep -q "Started Application" "$LOGS/$run-server.log"; then
            break
        fi
        sleep 1
    done
    if grep -q "was built with 'vaadin.reuse.production.bundle'" \
        "$LOGS/$run-server.log"; then
        refused=yes
    fi
    kill $pid 2>/dev/null
    wait $pid 2>/dev/null
    if [ -n "$refused" ]; then
        RESULT[$run]="OK: refused to start"
    elif grep -q "Started Application" "$LOGS/$run-server.log"; then
        RESULT[$run]="FAILED: started"
    else
        RESULT[$run]="FAILED: no refusal message, see $LOGS/$run-server.log"
    fi
}

for run in "${RUNS[@]}"; do
    echo "== $run"
    case $run in
        dev-hotdeploy-off | dev-hotdeploy-strict)
            # The frontend development server serves every function
            csp=${run#dev-hotdeploy-}
            build dev || { RESULT[$run]="build failed"; continue; }
            clean_frontend
            run_it "$run" "$csp" false -Pdevelopment -Dit.hotdeploy=true
            bundle=$(bundle_line "$LOGS/$run-server.log")
            grep -q "Starting Vite" "$LOGS/$run-server.log" && bundle="$bundle; Vite started"
            RESULT[$run]="${RESULT[$run]} [${bundle:-no bundle message}]"
            clean_frontend
            ;;
        bundled-import-forms)
            # A project dev bundle with P1-P8, then the import-forms profile
            # with CSP off: the F* definitions make it rebuild, the S* ones
            # are sent as strings
            seed_bundled || { RESULT[$run]="seeding failed, see $LOGS/seed-bundled.log"; continue; }
            build import-forms -Pimport-forms || { RESULT[$run]="build failed"; continue; }
            restore_seed
            run_it "$run" off false -Pdevelopment,import-forms
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")] forms:$(forms_check "$LOGS/$run-server.log")"
            ;;
        bundled-fallback-off | bundled-fallback-warn | bundled-fallback-strict)
            # A project dev bundle with P1-P8, then a @JsStringFallback
            # interface it lacks: kept with off (the string is sent), rebuilt
            # with warn and strict (the fallback id is sent)
            csp=${run#bundled-fallback-}
            seed_bundled || { RESULT[$run]="seeding failed, see $LOGS/seed-bundled.log"; continue; }
            build string-fallback -Pstring-fallback || { RESULT[$run]="build failed"; continue; }
            restore_seed
            IT=StringFallbackIT run_it "$run" "$csp" false -Pdevelopment,string-fallback
            fallback=kept
            [[ $(needs_line "$LOGS/$run-server.log") == *FallbackJs* ]] && fallback=rebuilt-for-it
            [[ $(strings_line "$LOGS/$run-server.log") == *FallbackJs* ]] && fallback="$fallback; listed-as-string"
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/$run-server.log")] fallback:$fallback"
            ;;
        dev-off | dev-warn | dev-strict)
            csp=${run#dev-}
            build dev || { RESULT[$run]="build failed"; continue; }
            clean_frontend
            if [ "$csp" = off ]; then strings=true; else strings=false; fi
            run_it "$run" "$csp" "$strings" -Pdevelopment
            bundle=$(bundle_line "$LOGS/$run-server.log")
            [ -d app/target/dev-bundle ] && bundle="$bundle; dev bundle written"
            grep -q "Starting Vite" "$LOGS/$run-server.log" && bundle="$bundle; Vite started"
            RESULT[$run]="${RESULT[$run]} [${bundle:-no bundle message}]"
            ;;
        prod-off | prod-strict)
            csp=${run#prod-}
            # Built for the mode (vaadin/flow#28173). Built with off, no
            # bundle is made, so the JavaScript is sent as strings
            build "prod-$csp" -Pproduction -Dbuild.csp="$csp" || { RESULT[$run]="build failed"; continue; }
            if [ "$csp" = off ]; then strings=true; else strings=false; fi
            run_it "$run" "$csp" "$strings"
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/build-prod-$csp.log")]"
            ;;
        dev-project-off)
            # A dev bundle of this Flow without the add-on, then a run with
            # the add-on that should reuse it
            build seed -Pseed || { RESULT[$run]="seed build failed"; continue; }
            clean_frontend
            $MVN -B verify -pl app -Pit,development,seed "${VERSION_ARG[@]}" \
                -Dit.test=SeedIT -Dit.csp=off >"$LOGS/$run-seed.log" 2>&1
            cp app/target/server.log "$LOGS/$run-seed-server.log" 2>/dev/null
            if [ ! -f app/src/main/bundles/dev.bundle ]; then
                RESULT[$run]="no dev bundle saved by the seed run, see $LOGS/$run-seed.log"
                continue
            fi
            KEEP_BUNDLES=1 build dev || { RESULT[$run]="build failed"; continue; }
            rm -rf app/target/dev-bundle
            run_it "$run" off true -Pdevelopment
            bundle=$(bundle_line "$LOGS/$run-server.log")
            RESULT[$run]="${RESULT[$run]} [${bundle:-no bundle message}]"
            ;;
        reuse-project-off)
            # A production bundle of this Flow without the add-on, then a
            # build with the add-on that reuses it
            build seed-prod -Pproduction,seed $FORCE || { RESULT[$run]="seed build failed"; continue; }
            if [ ! -f app/src/main/bundles/prod.bundle ]; then
                RESULT[$run]="no prod bundle saved by the seed build"
                continue
            fi
            KEEP_BUNDLES=1 build reuse-project -Pproduction $REUSE \
                || { RESULT[$run]="build failed, see $LOGS/build-reuse-project.log"; continue; }
            run_it "$run" off true
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/build-reuse-project.log")]"
            ;;
        reuse-off)
            build reuse -Pproduction $REUSE || { RESULT[$run]="build failed, see $LOGS/build-reuse.log"; continue; }
            run_it "$run" off true
            RESULT[$run]="${RESULT[$run]} [$(bundle_line "$LOGS/build-reuse.log")]"
            ;;
        reuse-warn | reuse-strict)
            build reuse -Pproduction $REUSE || { RESULT[$run]="build failed, see $LOGS/build-reuse.log"; continue; }
            expect_refused "$run" "${run#reuse-}"
            ;;
        reuse-force)
            if build "$run" -Pproduction $REUSE $FORCE; then
                RESULT[$run]="FAILED: the build passed"
            else
                RESULT[$run]="build failed [$(bundle_line "$LOGS/build-$run.log")]"
            fi
            ;;
        reuse-needs-*)
            profile=${run#reuse-}
            if build "$run" -Pproduction,"$profile" $REUSE; then
                RESULT[$run]="FAILED: the build passed [$(bundle_line "$LOGS/build-$run.log")]"
            else
                RESULT[$run]="build failed [$(bundle_line "$LOGS/build-$run.log")]"
            fi
            ;;
        needs-*)
            if build "$run" -Pproduction,"$run"; then
                RESULT[$run]="build passed [$(bundle_line "$LOGS/build-$run.log")]"
            else
                RESULT[$run]="FAILED: the build failed, see $LOGS/build-$run.log"
            fi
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
    printf '  %-28s %s\n' "$run" "${RESULT[$run]:-not run}"
done
