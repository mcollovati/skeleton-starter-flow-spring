#!/usr/bin/env bash
#
# Hotswap cases of vaadin/flow#28105 with the Vaadin dev loop, on HotView
# (route /hot) in development mode with the development bundle (no frontend
# development server):
#
#   H1  off     the text of a function that can run as a string changes.
#               Pure redefine (apply --no-restart, what an IDE hotswap does):
#               no warning, the new text runs as a string. Plain apply: no
#               restart either (before 28105 bcc7cdf512 the dev loop
#               restarted, as it counted the expression as a frontend import)
#   H2  off     the function gets import('./plain-import.js'), which only the
#               build resolves. Pure redefine: JsDefinitionHotswapper warns,
#               the string is sent and fails in the browser. Restart: the dev
#               bundle is rebuilt for it and the call works
#   H4  off     an @EventData value changes. Pure redefine and plain apply:
#               no restart, the new value is sent as a string and works
#   H3  strict  the H1 change with CSP strict. Pure redefine: the hotswapper
#               warns that calls find no function and that a restart rebuilds
#               the bundle; the call fails. Restart: rebuilt, the call works.
#               Plain apply: the dev loop restarts, as the function must come
#               from the bundle
#
# Each apply step checks whether the dev loop found changed frontend imports
# (which makes a plain apply restart). Each step prints the apply output,
# the WARN/ERROR lines the app logged and the bundle check lines at startup,
# and runs HotswapIT with what the page must show. HotView is put back to
# its v1 texts at the end.
#
# Install Flow with the change first (see README.md). Then, from this folder:
#
#   MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2" \
#       scripts/hotswap-cases.sh
#
# MAVEN_ARGS reaches the dev loop too (Maven 3.9+). The daemon jar is taken
# from the local repository of MAVEN_ARGS, or set DAEMON_JAR, since the dev
# loop resolves it with the Maven wrapper of the project, which ignores
# MAVEN_ARGS. The application runs on port 8080, which must be free. Output
# is in cases-hotswap/.

set -u

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT" || exit 2

MVN=${MVN:-mvn}
VAADIN_VERSION=${VAADIN_VERSION:-25.5-SNAPSHOT}
export MAVEN_ARGS="${MAVEN_ARGS:-} -Dvaadin.version=$VAADIN_VERSION"
LOGS="$ROOT/cases-hotswap"
VIEW=app/src/main/java/org/vaadin/example/nobundle/hot/HotView.java
APPLOG=app/target/devloop/app.log
DEV=app/.vaadin/vaadin-dev

repo=$(echo "$MAVEN_ARGS" | grep -oE -- '-Dmaven.repo.local=[^ ]+' | cut -d= -f2)
DAEMON_JAR=${DAEMON_JAR:-$(ls "${repo:-$HOME/.m2/repository}"/com/vaadin/flow-devloop-daemon/"$VAADIN_VERSION"/flow-devloop-daemon-*.jar 2>/dev/null | grep -v sources | tail -1)}
if [ -z "$DAEMON_JAR" ]; then
    echo "no flow-devloop-daemon jar found, set DAEMON_JAR"
    exit 2
fi
export VAADIN_DEV_DAEMON_OPTS="-Dvaadin.dev.daemonJar=$DAEMON_JAR -Dvaadin.dev.maven=$(command -v "$MVN") -Dvaadin.frontend.hotdeploy=false"

mkdir -p "$LOGS"
cp "$VIEW" "$LOGS/HotView.java.orig"
FAILED=0

finish() {
    $DEV shutdown >/dev/null 2>&1
    cp "$LOGS/HotView.java.orig" "$VIEW"
}
trap finish EXIT

# Replaces text in HotView. $1 old, $2 new (no '|' in either)
edit() {
    sed -i "s|$1|$2|" "$VIEW"
    grep -qF -- "$2" "$VIEW" || { echo "   edit failed: $2"; FAILED=1; }
}

# Runs a dev loop command and prints what the app logged meanwhile
loop() {
    local from=0 now=0
    [ -f "$APPLOG" ] && from=$(wc -l <"$APPLOG")
    timeout 900 "$DEV" "$@" >"$LOGS/last-loop.log" 2>&1
    grep -E "^(redefine|compiling|hot-reload|restart|restarting)" "$LOGS/last-loop.log" | sed 's/^/   loop: /'
    [ -f "$APPLOG" ] && now=$(wc -l <"$APPLOG")
    # A restart starts the log again
    [ "$now" -lt "$from" ] && from=0
    [ "$1" = restart ] || [ "$1" = start ] && from=0
    tail -n +"$((from + 1))" "$APPLOG" 2>/dev/null \
        | grep -E " WARN | ERROR |bundle build is|Detected JavaScript|as a string" \
        | sed -E 's/^.*(WARN|ERROR|INFO) [0-9]+ --- \[[^]]*\] [^:]*: /   app: /; s/org\.vaadin\.example\.nobundle\.//g' \
        | cut -c1-400
}

# Checks whether the last dev loop command found changed frontend imports,
# which makes a plain apply restart. $1 yes or no
frontend() {
    local got=no
    grep -q "frontend imports changed" "$LOGS/last-loop.log" && got=yes
    if [ "$got" = "$1" ]; then
        echo "   frontend imports changed: $got (as expected)"
    else
        echo "   frontend imports changed: $got, expected $1: FAILED"
        FAILED=1
    fi
}

# Runs HotswapIT. $1 the expected texts
check() {
    if (cd app && $MVN -B failsafe:integration-test failsafe:verify \
        -Dit.test=HotswapIT "-Dit.expect=$1" >"$LOGS/last-it.log" 2>&1); then
        echo "   page: OK ($1)"
    else
        echo "   page: FAILED, expected $1"
        grep -E "unexpected value|Browser console" "$LOGS/last-it.log" | sed 's/^/     /'
        FAILED=1
    fi
}

echo "== setup"
rm -rf app/src/main/bundles app/target/dev-bundle app/target/devloop
$MVN -B -q install -DskipTests -pl addon >"$LOGS/setup.log" 2>&1 \
    && (cd app && $MVN -B -q test-compile >>"$LOGS/setup.log" 2>&1) \
    && (cd app && $MVN -B -q com.vaadin:flow-maven-plugin:"$VAADIN_VERSION":install-dev-cli >>"$LOGS/setup.log" 2>&1) \
    || { echo "setup failed, see $LOGS/setup.log"; exit 1; }

echo "== start, CSP off"
loop start --app app --jvm-args "-Dvaadin.contentSecurityPolicyOverride=off -Dvaadin.launch-browser=false"
check "h1=H1:v1,h2=H2:v1,h4=H4:v1"

echo "== H1 off, plain apply"
edit "'H1:v1'" "'H1:v2'"
loop apply --app app
frontend no
check "h1=H1:v2"

echo "== H1 off, pure redefine"
edit "'H1:v2'" "'H1:v3'"
loop apply --app app --no-restart
frontend no
check "h1=H1:v3"

echo "== H2 off, pure redefine"
edit "\"this.textContent = 'H2:v1';\"" "\"const m = await import('./plain-import.js'); this.textContent = 'H2:' + m.plainImported('v2');\""
loop apply --app app --no-restart
frontend yes
check "h2=h2:not run"

echo "== H2 off, restart"
loop restart --app app
check "h1=H1:v3,h2=H2:imported:v2"

echo "== H4 off, pure redefine"
edit "\"'H4:v1'\"" "\"'H4:v2'\""
loop apply --app app --no-restart
frontend no
check "h4=H4:v2"

echo "== H4 off, plain apply"
edit "\"'H4:v2'\"" "\"'H4:v3'\""
loop apply --app app
frontend no
check "h4=H4:v3"

echo "== restart, CSP strict"
loop restart --app app --jvm-args "-Dvaadin.contentSecurityPolicyOverride=strict -Dvaadin.launch-browser=false"
check "h1=H1:v3,h2=H2:imported:v2,h4=H4:v3"

echo "== H3 strict, pure redefine"
edit "'H1:v3'" "'H1:v4'"
loop apply --app app --no-restart
frontend yes
check "h1=h1:not run"

echo "== H3 strict, restart"
loop restart --app app
check "h1=H1:v4,h2=H2:imported:v2,h4=H4:v3"

echo "== H3 strict, plain apply"
edit "'H1:v4'" "'H1:v5'"
loop apply --app app
frontend yes
check "h1=H1:v5"

echo
[ $FAILED -eq 0 ] && echo "All hotswap steps as expected" || echo "Some steps FAILED"
exit $FAILED
