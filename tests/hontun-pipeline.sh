#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
jarfile=${1:-build/meteor-compat.jar}
addon=../refs/hontun-1.1.0-26.3.jar
echo "077678ea1ad7192d74e237cf31d0bc34edf2b9e5d13e43eb972ae478bd453314  $addon" | sha256sum --check --quiet
sha256sum "$jarfile"
testdir=$(mktemp -d build/pipeline.XXXXXX)
trap 'rm -rf "$testdir"' EXIT
unzip -q "$addon" -d "$testdir" cz/honzasik/hontun/gui/{HontunGui,render/rounded/modern/HontunRenderPipelines}.class
deps="../refs/deps/*:libs/*"
unzip -p "$jarfile" meteor-compat.classtweaker > "$testdir/meteor-compat.classtweaker"
java -cp "$deps" tools/CompileAccess.java "$testdir/meteor-compat.classtweaker" "$testdir"
cp="$testdir:$jarfile:$deps"
javac -proc:none -cp "$cp" -d "$testdir" tests/hontun-gui/PipelineProbe.java
java -cp "$cp" test.hontungui.PipelineProbe
