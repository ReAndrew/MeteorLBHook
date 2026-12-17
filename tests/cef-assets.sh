#!/bin/bash
# Chromium binaries for the Linux x86_64 test client, matching LB 0.43.1 build 68.
set -euo pipefail
cd "$(dirname "$0")/../../refs"
mkdir -p cef
cd cef
work=$(mktemp -d prepare.XXXXXX)
trap 'rm -rf "$work"' EXIT
unzip -p ../deps/LiquidBounce.jar 'META-INF/jars/liquidbounce-cef-*.jar' > "$work/cef.jar"
commit=$(unzip -p "$work/cef.jar" net/ccbluex/liquidbounce/cef/jcef.commit)
if [[ "$commit" != 2af1f7618b6923f14ccb0e54e93c63edd49635cb ]]; then
    echo "The bundled JCEF changed. Check the archive hash for $commit." >&2
    exit 1
fi
digest=5cd869fd78426a79d8c9b5049708ae583a43d8ff458ba38f27eb2090797a5dc1
archive=linux_amd64.tar.gz
if [[ ! -s "$archive" ]]; then
    curl --fail --location --proto '=https' --retry 2 --connect-timeout 10 --max-time 360 \
        "https://api.liquidbounce.net/api/v3/resource/mcef-cef/$commit/linux_amd64" -o "$work/$archive"
    printf '%s  %s\n' "$digest" "$work/$archive" | sha256sum --check -
    mv "$work/$archive" "$archive"
else
    printf '%s  %s\n' "$digest" "$archive" | sha256sum --check -
fi
if [[ ! -d linux_amd64 ]]; then
    tar --no-same-owner --no-same-permissions -xzf "$archive" -C "$work"
    mv "$work/linux_amd64" .
fi
# The archive may be stored on a noexec drive. The launcher stages it in its own tmpfs.
for file in libcef.so libjcef.so jcef_helper; do test -s "linux_amd64/$file"; done
