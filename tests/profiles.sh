#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
test -s build/meteor-compat.jar
sha256sum build/meteor-compat.jar
failed=0
for profile in vanilla numby meteorist-old meteorist; do
    echo "Isolated Minecraft profile $profile"
    output="build/play-$profile.log"
    if bash tests/client.sh "$profile" >"$output" 2>&1; then
        grep -E 'command round trip passed|MCL TEST complete|nested clip and caption passed|same-world respawn' "$output"
    else
        failed=1
        grep -A5 -E 'MCL TEST failed|AssertionError' "build/client-$profile/output.log" || tail -15 "$output"
    fi
done
exit "$failed"
