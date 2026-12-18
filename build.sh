#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
case "${1:-}" in
    ""|--skip-tests) ;;
    *) echo "Usage: bash build.sh [--skip-tests]" >&2; exit 2 ;;
esac
deps="../refs/deps/*:../refs/hotwire/hotwire-core.jar:libs/*"
mkdir -p build
out=$(mktemp -d build/classes.XXXXXX)
trap 'rm -rf "$out"' EXIT
mkdir "$out/main" "$out/tests"
find src/main/java -name '*.java' -print | LC_ALL=C sort > "$out/sources"
java -cp "$deps" tools/CompileAccess.java src/main/resources/meteor-compat.classtweaker "$out/access"
javac --release 25 -g -proc:none -cp "$out/access:$deps:libs/meteor-classes:../refs/baritone-api-fabric-1.20.0.jar" -d "$out/main" @"$out/sources"
java -cp "$deps" tools/LegacyApi.java "$out/main" "$out/main"
cp -rn libs/meteor-classes/* "$out/main/"
cp -r src/main/resources/* "$out/main/"
cp LICENSE "$out/main/LICENSE"
sed -i 's/${version}/26.3.2/g' "$out/main/fabric.mod.json"
unzip -qn libs/orbit-0.2.4.jar 'meteordevelopment/*' -d "$out/main"
pkg=meteordevelopment/meteorcompat
mkdir -p "$out/tests/$pkg"
mv "$out/main/$pkg/Smoke.class" "$out/tests/$pkg/"
jar --create --file "$out/meteor-compat.jar" --date=2026-01-01T00:00:00Z -C "$out/main" .
if [[ ${1:-} == --skip-tests ]]; then
    mv "$out/meteor-compat.jar" build/meteor-compat.jar
    sha256sum build/meteor-compat.jar
    exit 0
fi
cp="$out/tests:$out/meteor-compat.jar:$deps"
javac --release 25 -g -proc:none -cp "$cp" -d "$out/tests" tests/{Check,LinkCheck,Notifications,Widgets}.java
java -ea -cp "$cp:../refs/baritone-api-fabric-1.20.0.jar" meteordevelopment.meteorcompat.Smoke "$out/meteor-compat.jar" >build/smoke.log
cat build/smoke.log
grep -q ' failed=0$' build/smoke.log
java -ea -cp "$cp" meteordevelopment.meteorcompat.Notifications >build/notifications.log 2>&1 || { cat build/notifications.log; exit 1; }
tail -n 1 build/notifications.log
java -ea -cp "$cp" Widgets >build/widgets.log 2>&1 || { cat build/widgets.log; exit 1; }
tail -n 1 build/widgets.log
java -ea -cp "$cp" Check "$out/meteor-compat.jar" >build/coverage.log
head -n 1 build/coverage.log
java -Dmcl.checkClient=true -ea -cp "$cp:../refs/baritone-api-fabric-1.20.0.jar" LinkCheck "$out/meteor-compat.jar" >build/api-self.log || { cat build/api-self.log; exit 1; }
cat build/api-self.log
mv "$out/meteor-compat.jar" build/meteor-compat.jar
sha256sum build/meteor-compat.jar
