#!/usr/bin/env bash
#
# Runs StringFallbackIT (vaadin/flow#27884: calls of definitions that the
# production bundle lacks) in each combination of CSP mode and bundle:
#
#   off           the bundle lacks the definitions, CSP off
#   warn          the bundle lacks the definitions, CSP warn
#   strict        the bundle lacks the definitions, CSP strict
#   uses-fix-off  -Puses-fix: the bundle has them, CSP off
#   uses-fix-strict  the same, CSP strict
#   requires-bundle-off     -Prequires-bundle: adds R1, a method with
#                    requiresBundle (vaadin/flow#27889), CSP off
#   requires-bundle-strict  the same, CSP strict
#
# The first five runs also use the profile prod-only (SN12, SN13 of
# vaadin/flow#28104: snippets whose JavaScript does not compile). It is not
# on by default, because in development mode the syntax error stops Vite.
#
# Install Flow with the change first (see README.md). Then, from the project
# root:
#
#   scripts/27884-cases.sh              # all runs
#   scripts/27884-cases.sh off strict   # some runs
#   VAADIN_VERSION=25.5-SNAPSHOT scripts/27884-cases.sh
#
# Uses only Maven. Set MVN to use another Maven, and MAVEN_ARGS (Maven 3.9+)
# for extra flags, for example a private local repository:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/27884-cases.sh
#
# The Maven output and server log of each run are in cases-27884/ (git ignores it).
# The application runs on port 8080, which must be free. At the end the
# add-on is installed again without profiles.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
LOGS="$ROOT/cases-27884"
VERSION_ARG=()
if [ -n "${VAADIN_VERSION:-}" ]; then
    VERSION_ARG=("-Dvaadin.version=$VAADIN_VERSION")
fi

ALL_RUNS=(off warn strict uses-fix-off uses-fix-strict)
# Only with Flow that has vaadin/flow#27889, so not in the default runs
EXTRA_RUNS=(requires-bundle-off requires-bundle-strict)
RUNS=("$@")
if [ ${#RUNS[@]} -eq 0 ]; then
    RUNS=("${ALL_RUNS[@]}")
fi

mkdir -p "$LOGS"
BUILT=-none-

# Builds the add-on and the application once per set of profiles
build() {
    local profiles=$1
    if [ "$BUILT" = "$profiles" ]; then
        return 0
    fi
    echo "== build ${profiles:-without profiles}"
    # A saved bundle of another build may have more functions, and the
    # build reuses it
    rm -rf app/src/main/bundles
    if ! $MVN -B clean install -DskipTests "${VERSION_ARG[@]}" \
        ${profiles:+-P$profiles} >"$LOGS/build-${profiles:-default}.log" 2>&1; then
        echo "   build failed, see $LOGS/build-${profiles:-default}.log"
        return 1
    fi
    BUILT=$profiles
}

declare -A RESULT
for run in "${RUNS[@]}"; do
    case $run in
        off | warn | strict) profiles=prod-only csp=$run ;;
        uses-fix-off) profiles=uses-fix,prod-only csp=off ;;
        uses-fix-strict) profiles=uses-fix,prod-only csp=strict ;;
        requires-bundle-off) profiles=requires-bundle csp=off ;;
        requires-bundle-strict) profiles=requires-bundle csp=strict ;;
        *)
            echo "unknown run: $run (one of ${ALL_RUNS[*]} ${EXTRA_RUNS[*]})"
            exit 2
            ;;
    esac
    build "$profiles" || { RESULT[$run]="build failed"; continue; }
    echo "== $run"
    rm -f app/target/server.log
    $MVN -B verify -pl app -Pit${profiles:+,$profiles} "${VERSION_ARG[@]}" \
        -Dit.test=StringFallbackIT -Dit.csp="$csp" >"$LOGS/$run.log" 2>&1
    cp app/target/server.log "$LOGS/$run-server.log" 2>/dev/null
    RESULT[$run]=$(grep -E "^\[(ERROR|WARNING|INFO)\] Tests run:" "$LOGS/$run.log" \
        | tail -1 | sed 's/^\[[A-Z]*\] //')
    grep -E "^\[ERROR\]   StringFallbackIT\." "$LOGS/$run.log" \
        | sed 's/^\[ERROR\]   StringFallbackIT\./   failed: /; s/:[0-9].*//' | sort -u
done

if [ "$BUILT" != -none- ]; then
    echo "== install the add-on without profiles"
    $MVN -B install -DskipTests -pl addon "${VERSION_ARG[@]}" \
        >"$LOGS/build-addon.log" 2>&1
fi

echo
echo "Summary"
for run in "${RUNS[@]}"; do
    printf '  %-16s %s\n' "$run" "${RESULT[$run]:-not run}"
done
