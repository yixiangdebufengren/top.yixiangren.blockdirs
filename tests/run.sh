#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/top/yixiangren/blockdirs/VolumePolicy.java tests/PolicyTest.java
java -ea -cp "$out" top.yixiangren.blockdirs.PolicyTest
if git grep -En 'System.loadLibrary|shadowhook_hook_sym_name' -- app/src/main/java native; then exit 1; fi
