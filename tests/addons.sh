#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
cp='build/meteor-compat.jar:../refs/deps/*:../refs/baritone-api-fabric-1.20.0.jar:libs/*'
mode=${1:-all}
case "$mode" in
    core)
        awk '$2 ~ /^MODS_TO_CHECK\// { print $1 "  " $2 }' .github/ci/fixtures.lock | sha256sum --check --quiet
        mapfile -t scan < <(awk '$2 ~ /^MODS_TO_CHECK\// {print $2}' .github/ci/fixtures.lock)
        addons=(MODS_TO_CHECK/{Numby-Hack-2.9.1,meteorist-26.3-1,meteorist-26.3-2}.jar)
        output=build/core ;;
    folder)
        # Bytecode inspection only. Do not put additional local JARs on the classpath.
        scan=(MODS_TO_CHECK/*.jar)
        [[ -f "${scan[0]}" ]] || { echo "No JARs in MODS_TO_CHECK" >&2; exit 2; }
        addons=()
        output=build/folder ;;
    all)
        (cd ../refs/addons && sha256sum --check --quiet SHA256SUMS)
        addons=(libs/test-addons/*.jar ../refs/addons/*.jar ../refs/hontun-1.1.0-26.3.jar)
        scan=("${addons[@]}")
        output=build ;;
    *) echo "Usage: bash tests/addons.sh [core|folder|all]" >&2; exit 2 ;;
esac
mkdir -p "$output/addons"
javac -proc:none -cp "$cp" -d "$output/addons" src/main/java/meteordevelopment/meteorcompat/Smoke.java tests/{Check,LinkCheck,MixinCheck}.java
cp="$output/addons:$cp"
java -ea -cp "$cp" Check build/meteor-compat.jar "${scan[@]}" > "$output/addons.log"
failed=0
java -ea -cp "$cp" LinkCheck "${scan[@]}" > "$output/links.log" || failed=1
grep 'references=' "$output/links.log"
java -ea -cp "$cp" MixinCheck build/meteor-compat.jar "${scan[@]}" > "$output/mixins.log"
grep 'selectors=' "$output/mixins.log"
if [[ "$mode" != all ]] && grep -q 'unmatched=[1-9]' "$output/mixins.log"; then failed=1; fi
for file in "${addons[@]}"; do
    log="$output/addons/$(basename "$file").log"
    java -cp "$cp:$file" meteordevelopment.meteorcompat.Smoke "$file" > "$log"
    echo "$(basename "$file") $(head -n 1 "$log")"
    if grep -q '^loaded=[1-9][0-9]* failed=0$' "$log"; then continue; fi
    if [[ "$mode" == core && "${file##*/}" == meteorist-26.3-*.jar ]] &&
        grep -q '^loaded=[1-9][0-9]* failed=1$' "$log" &&
        grep -Fxq '  zgoly.meteorist.modules.minescript.RealMinescriptService -> NoClassDefFoundError: net/minescript/common/JobControl' "$log"; then
        echo '  Optional Minescript integration unavailable (JobControl)'
        continue
    fi
    failed=1
done
grep 'direct stub' "$output/addons.log"
grep 'missingProducers=' "$output/addons.log"
if grep -E '(Numby-Hack-|meteorist-|^MODS_TO_CHECK/).*missingProducers=[1-9]' "$output/addons.log"; then failed=1; fi
if grep -q 'direct stub references: [1-9]' "$output/addons.log"; then failed=1; fi
if (( failed )); then
    echo "See $output/addons/*.log, $output/addons.log, $output/links.log and $output/mixins.log for compatibility gaps" >&2
    exit 1
fi
