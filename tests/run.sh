#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/top/yixiangren/blockdirs/FolderRules.java tests/FolderTest.java
java -ea -cp "$out" top.yixiangren.blockdirs.FolderTest
javac -d "$out" app/src/main/java/top/yixiangren/blockdirs/VolumePolicy.java app/src/main/java/top/yixiangren/blockdirs/DirectoryPlan.java tests/PolicyTest.java tests/DirectoryTest.java
java -ea -cp "$out" top.yixiangren.blockdirs.PolicyTest
java -ea -cp "$out" top.yixiangren.blockdirs.DirectoryTest
if git grep -En 'System.loadLibrary|shadowhook_hook_sym_name' -- app/src/main/java native; then exit 1; fi
