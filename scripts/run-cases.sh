#!/usr/bin/env bash
# Starts the application once for each case and prints which token file won.
# Needs only Maven and a JDK. Usage: scripts/run-cases.sh [case id prefix]
# MAVEN_ARGS is passed on to Maven, for example to select a local repository.
# Logs and jars go to a new temporary folder on each run, printed at the end.
set -uo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
WORK=$(mktemp -d /tmp/token-file-cases.XXXXXX) || exit 1   # outside any project
OUT=$WORK/logs
ONLY=${1:-}
export PORT=0           # a random port, as cases run at the same time
JOBS=${JOBS:-4}         # number of applications running at the same time
TOKEN=META-INF/VAADIN/config/flow-build-info.json
mkdir -p "$OUT" "$WORK/repo" "$WORK/empty"

if [[ -z ${SKIP_BUILD:-} ]]; then
    echo "Building..."
    (cd "$ROOT" && mvn -q -B clean install -DskipTests) || exit 1
    (cd "$ROOT/bad-addon" && mvn -q -B clean install -DskipTests) || exit 1
fi
(cd "$ROOT" && mvn -q -B -f app/pom.xml dependency:build-classpath \
    -Dmdep.outputFile="$WORK/cp.txt") || exit 1

APP=$ROOT/app/target/classes
APPJAR=$(ls "$ROOT"/app/target/token-file-app-1.0-SNAPSHOT.jar)
EXECJAR=$(ls "$ROOT"/app/target/token-file-app-1.0-SNAPSHOT-exec.jar)
UIJAR=$(tr ':' '\n' < "$WORK/cp.txt" | grep token-file-ui)
LIBS=$(tr ':' '\n' < "$WORK/cp.txt" | grep -v token-file-ui | paste -sd:)
ADDON=$WORK/repo/bad-addon.jar
cp "$ROOT/bad-addon/target/bad-addon-1.0-SNAPSHOT.jar" "$ADDON"
echo "flow-server: $(tr ':' '\n' < "$WORK/cp.txt" | grep '/flow-server-2')"

# The ui module without its token file, for the cases where it has none
mkdir -p "$WORK/ui-no-token"
(cd "$WORK/ui-no-token" && jar xf "$UIJAR" org META-INF/MANIFEST.MF)
UI_NO_TOKEN=$WORK/repo/ui-no-token.jar
jar cf "$UI_NO_TOKEN" -C "$WORK/ui-no-token" org

# make_jar <name> <token file content>: a dependency with that token file
make_jar() {
    local d=$WORK/src-$1
    mkdir -p "$d/$(dirname $TOKEN)"
    printf '%s' "$2" > "$d/$TOKEN"
    jar cf "$WORK/repo/$1.jar" -C "$d" META-INF
    echo "$WORK/repo/$1.jar"
}

# make_app_jar <target jar> <token file content>: the application as a plain
# jar with a token file of its own
make_app_jar() {
    local d; d=$(mktemp -d "$WORK/app-XXXX")
    mkdir -p "$d/$(dirname $TOKEN)"
    printf '%s' "$2" > "$d/$TOKEN"
    cp "$APPJAR" "$1"
    jar uf "$1" -C "$d" $TOKEN
}

# make_project <folder>
make_project() {
    mkdir -p "$1/target" "$1/src/main/frontend"
    echo '<project/>' > "$1/pom.xml"
}

# run <id> <working directory> <java arguments...>
run() {
    [[ $1 == "$ONLY"* ]] || return 0
    while (( $(jobs -rp | wc -l) >= JOBS )); do wait -n; done
    run_case "$@" &
}

run_case() {
    local id=$1 dir=$2; shift 2
    local log=$OUT/$id.log prod folder node note=""
    (cd "$dir" && timeout "${CASE_TIMEOUT:-90}" java -Xmx512m -Dprobe.exit=true "$@") \
        > "$log" 2>&1
    prod=$(sed -n 's/^PROBE productionMode=//p' "$log" | head -1)
    folder=$(sed -n 's/^PROBE projectFolder=//p' "$log" | head -1)
    node=$(sed -n 's/^PROBE nodeVersion=//p' "$log" | head -1)
    grep -q "Ignoring the file" "$log" \
        && note="ignored:$(grep -c 'Ignoring the file' "$log")"
    grep -q "Unable to fully determine" "$log" && note="$note ambiguous"
    [[ -z $prod ]] && note="$note STARTUP FAILS: $(grep -m1 -oE \
        'Running project in development mode with no access to folder .*|Failed to determine project directory[^.]*\.|Caused by: .*|[A-Za-z.]*Exception: .*' \
        "$log" | cut -c1-170)"
    printf '%-4s prod=%-5s project=%-45s node=%-9s %s\n' "$id" "${prod:--}" \
        "$(echo "${folder:--}" | sed "s#$ROOT#ROOT#; s#$WORK#WORK#" | cut -c1-90)" \
        "${node:--}" "$note" > "$OUT/$id.result"
}

MAIN=org.vaadin.example.Application
TESTMAIN=org.vaadin.example.TestApplication
TESTS=$ROOT/app/target/test-classes
OTHER=$WORK/other-project; make_project "$OTHER"
NOTOKEN="$UI_NO_TOKEN"

# --- A: a dependency of another project ships a token file by mistake
MISSING=$(make_jar missing '{"productionMode":false,"npmFolder":"/no/such/folder","node.version":"v26.1.0"}')
OLDNODE=$(make_jar oldnode "{\"productionMode\":false,\"npmFolder\":\"$OTHER\",\"node.version\":\"v18.14.1\"}")
PRODDEP=$(make_jar proddep '{"productionMode":true}')
run A1 "$ROOT/app" -cp "$APP:$NOTOKEN:$MISSING:$LIBS" $MAIN
run A2 "$ROOT/app" -cp "$APP:$NOTOKEN:$ADDON:$LIBS" $MAIN
run A3 "$ROOT/app" -cp "$APP:$NOTOKEN:$OLDNODE:$LIBS" $MAIN
run A4 "$ROOT/app" -cp "$APP:$NOTOKEN:$PRODDEP:$LIBS" $MAIN
run A5 "$ROOT/app" -cp "$APP:$NOTOKEN:$ADDON:$PRODDEP:$LIBS" $MAIN
run A6 "$ROOT/app" -cp "$APP:$ROOT/ui/target/classes:$ADDON:$LIBS" $MAIN
run A7 "$ROOT/app" -cp "$TESTS:$APP:$NOTOKEN:$ADDON:$LIBS" $TESTMAIN
make_project "$WORK/ide"; mkdir -p "$WORK/ide/out/production"
cp -r "$APP" "$WORK/ide/out/production/classes"
run A8 "$WORK/ide" -cp "$WORK/ide/out/production/classes:$NOTOKEN:$ADDON:$LIBS" $MAIN

# --- B: the ui module of the same build has the token file
run B1 "$ROOT" -cp "$APP:$ROOT/ui/target/classes:$LIBS" $MAIN
run B2 "$ROOT" -cp "$APP:$UIJAR:$LIBS" $MAIN
run B3 "$ROOT/app" -cp "$APP:$UIJAR:$LIBS" $MAIN
run B4 "$ROOT" -jar "$EXECJAR"
run B5 "$ROOT/app" -jar "$EXECJAR"
run B6 "$WORK/empty" -jar "$EXECJAR"
run B7 "$ROOT" -cp "$TESTS:$APP:$UIJAR:$LIBS" $TESTMAIN
run B8 "$ROOT/app" -cp "$TESTS:$APP:$UIJAR:$LIBS" $TESTMAIN
# The npm folder is the root of the build
ROOTNPM=$(make_jar rootnpm "{\"productionMode\":false,\"npmFolder\":\"$ROOT\",\"frontendFolder\":\"$ROOT/ui/src/main/frontend\"}")
run B9 "$ROOT" -cp "$APP:$NOTOKEN:$ROOTNPM:$LIBS" $MAIN
# The same in the executable jar, which is inside the folder the file names.
# Started outside the build, only the location of the jar can tell
mkdir -p "$WORK/exec/BOOT-INF/lib" "$WORK/uiroot/$(dirname $TOKEN)"
cp "$UIJAR" "$WORK/exec/BOOT-INF/lib/token-file-ui-1.0-SNAPSHOT.jar"
printf "{\"productionMode\":false,\"npmFolder\":\"%s\"}" "$ROOT" > "$WORK/uiroot/$TOKEN"
jar uf "$WORK/exec/BOOT-INF/lib/token-file-ui-1.0-SNAPSHOT.jar" -C "$WORK/uiroot" $TOKEN
cp "$EXECJAR" "$ROOT/app/target/rootnpm-exec.jar"
jar u0f "$ROOT/app/target/rootnpm-exec.jar" -C "$WORK/exec" BOOT-INF/lib/token-file-ui-1.0-SNAPSHOT.jar
run B10 "$WORK/empty" -jar "$ROOT/app/target/rootnpm-exec.jar"
# No token file at all: opened in an IDE without a Maven build before
run B11 "$ROOT" -cp "$APP:$WORK/ui-no-token:$LIBS" $MAIN

# --- C: the application itself is a plain jar with its own token file
OWN=$WORK/own; make_project "$OWN"
make_app_jar "$OWN/target/own.jar" "{\"productionMode\":false,\"npmFolder\":\"$OWN\",\"node.version\":\"v26.1.0\"}"
cp "$OWN/target/own.jar" "$WORK/repo/own-copy.jar"
make_app_jar "$WORK/repo/own-prod.jar" '{"productionMode":true}'
run C1 "$OWN" -cp "$OWN/target/own.jar:$NOTOKEN:$LIBS" $MAIN
run C2 "$WORK/empty" -cp "$OWN/target/own.jar:$NOTOKEN:$LIBS" $MAIN
run C3 "$OTHER" -cp "$OWN/target/own.jar:$NOTOKEN:$LIBS" $MAIN
run C4 "$WORK/empty" -cp "$WORK/repo/own-copy.jar:$NOTOKEN:$LIBS" $MAIN
run C5 "$WORK/empty" -cp "$WORK/repo/own-prod.jar:$NOTOKEN:$LIBS" $MAIN
run C6 "$WORK/empty" -cp "$ADDON:$WORK/repo/own-prod.jar:$NOTOKEN:$LIBS" $MAIN
run C7 "$WORK/empty" -cp "$OWN/target/own.jar:$NOTOKEN:$PRODDEP:$LIBS" $MAIN
run C8 "$WORK/empty" -cp "$WORK/repo/own-copy.jar:$NOTOKEN:$PRODDEP:$LIBS" $MAIN
SPACE="$WORK/own project+1"; make_project "$SPACE"
make_app_jar "$SPACE/target/own.jar" "{\"productionMode\":false,\"npmFolder\":\"$SPACE\"}"
run C9 "$WORK/empty" -cp "$SPACE/target/own.jar:$NOTOKEN:$LIBS" $MAIN

# --- D: unusual content of the file in a dependency
run D1 "$ROOT/app" -cp "$APP:$NOTOKEN:$(make_jar empty ''):$LIBS" $MAIN
run D2 "$ROOT/app" -cp "$APP:$NOTOKEN:$(make_jar invalid 'not json'):$LIBS" $MAIN
run D3 "$ROOT/app" -cp "$APP:$NOTOKEN:$(make_jar textprod '{"productionMode":"true"}'):$LIBS" $MAIN
run D4 "$ROOT/app" -cp "$APP:$NOTOKEN:$(make_jar nullnpm '{"productionMode":false,"npmFolder":null}'):$LIBS" $MAIN
run D5 "$ROOT/app" -cp "$APP:$NOTOKEN:$(make_jar stats '{"externalStatsUrl":"http://localhost/stats.json"}'):$LIBS" $MAIN
wait
cat "$OUT"/*.result
echo "Logs and jars: $WORK"
