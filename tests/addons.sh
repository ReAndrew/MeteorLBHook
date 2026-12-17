#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
cp='build/meteor-compat.jar:../refs/deps/*:../refs/baritone-api-fabric-1.20.0.jar:libs/*'
mode=${1:-all}
case "$mode" in
    core) addons=(libs/test-addons/*.jar ../refs/addons/Numby-Hack-2.9.1.jar ../refs/addons/meteorist-26.3-2.jar)
          output=build/core ;;
    all) addons=(libs/test-addons/*.jar ../refs/addons/*.jar ../refs/hontun-1.1.0-26.3.jar)
         output=build ;;
    *) echo "Usage: bash tests/addons.sh [core|all]" >&2; exit 2 ;;
esac
mkdir -p "$output/addons"
(cd ../refs/addons && sha256sum --check --quiet SHA256SUMS)
javac -proc:none -cp "$cp" -d "$output/addons" src/main/java/meteordevelopment/meteorcompat/Smoke.java tests/{Check,LinkCheck,MixinCheck}.java
cp="$output/addons:$cp"
java -ea -cp "$cp" Check build/meteor-compat.jar "${addons[@]}" > "$output/addons.log"
failed=0
java -ea -cp "$cp" LinkCheck "${addons[@]}" > "$output/links.log" || failed=1
grep 'references=' "$output/links.log"
java -ea -cp "$cp" MixinCheck build/meteor-compat.jar "${addons[@]}" > "$output/mixins.log"
grep 'selectors=' "$output/mixins.log"
if [[ "$mode" == core ]] && grep -q 'unmatched=[1-9]' "$output/mixins.log"; then failed=1; fi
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
if grep -E '(Numby-Hack|meteorist)-.*missingProducers=[1-9]' "$output/addons.log"; then failed=1; fi
if grep -q 'direct stub references: [1-9]' "$output/addons.log"; then failed=1; fi
if (( failed )); then
    echo "See $output/addons/*.log, $output/addons.log, $output/links.log and $output/mixins.log for compatibility gaps" >&2
    exit 1
fi
