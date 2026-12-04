#!/bin/bash
# Usage: build-step.sh <tag-suffix e.g. step-08> [prod|install]
# Checks out the step tag in a detached worktree (../../csp-demo-wt/<step>, or
# $WT), with its own Maven local repository for the acme-widgets snapshot, so
# the snapshot of the current step is not replaced.
# prod: package a production jar. install: install acme-widgets only.
set -e
HERE=$(cd "$(dirname "$0")" && pwd); REPO=$(cd "$HERE/.." && pwd)
STEP=$1; WHAT=${2:-prod}
TAG=$(git -C "$REPO" tag -l "demo/$STEP-*" | head -1)
WT=${WT:-$(dirname "$REPO")/csp-demo-wt/$STEP}
[ -d "$WT" ] || git -C "$REPO" worktree add -q --detach "$WT" "$TAG"
M2="-Dmaven.repo.local=$(dirname "$REPO")/csp-demo-m2-$STEP -Dmaven.repo.local.tail=${M2LOCAL:+$M2LOCAL,}$HOME/.m2/repository"
cd "$WT"
if [ "$WHAT" = prod ]; then
  mvn -B -q package -DskipTests $M2
  ls -la app/target/app-*.jar
else
  mvn -B -q install -DskipTests -Dvaadin.skip -pl acme-widgets $M2
  echo installed
fi
