#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:-numby}
logdir="$PWD/build/rpc-$mode"
source tests/fabric-env.sh
javac -proc:none -cp "$refs/deps/*" -d "$testdir/launcher" tests/rpc/KnotCheck.java
testcp="build/meteor-compat.jar:$refs/deps/*:libs/*"
javac -proc:none -cp "$testcp" -d "$testdir/fixture" tests/rpc/late/LateAddon.java
jar --create --file "$testdir/mods/mcl-late.jar" -C tests/rpc/late fabric.mod.json -C "$testdir/fixture" .
javac -proc:none -cp "$testdir/fixture:$testcp" -d "$testdir/probe" tests/AddonVersions.java tests/rpc/{RpcProbe,late/LateProbe}.java
cp tests/rpc/older-config-fields.json "$testdir/legacy-fields.json"
cd "$testdir"
theme="$refs/LiquidBounce/src-theme/src/routes/clickgui/setting/common/GenericSetting.svelte"
grep -oE 'setting.valueType === "[A-Z0-9_]+"' "$theme" | cut -d '"' -f 2 | sort -u > theme-types.txt
test -s theme-types.txt
case "${MCL_RPC_SANDBOX:-bwrap}" in
    bwrap)
        sandbox=(bwrap --unshare-all --hostname localhost --ro-bind "$testdir/hosts" /etc/hosts --die-with-parent --clearenv
            --ro-bind /usr /usr --symlink usr/lib /lib --ro-bind /lib64 /lib64 --symlink usr/bin /bin
            --dev /dev --proc /proc --tmpfs /tmp --ro-bind "$jdk" /jdk --ro-bind "$refs/deps" /deps
            --bind "$testdir" /test --chdir /test --setenv HOME /test --setenv LANG C.UTF-8 --setenv LB_DISCORD_SKIP true)
        ;;
    docker)
        # Hosted Ubuntu runners restrict creation of network namespaces by unprivileged bwrap.
        sandbox=(docker run --rm --network none --hostname localhost --read-only --cap-drop ALL
            --user "$(id -u):$(id -g)" --security-opt no-new-privileges --tmpfs /tmp:rw,exec,size=256m
            -v "$jdk:/jdk:ro" -v "$refs/deps:/deps:ro" -v "$testdir:/test" -w /test
            -e HOME=/test -e LANG=C.UTF-8 -e LB_DISCORD_SKIP=true
            ubuntu:24.04@sha256:2cdbdced2e493da98397988c0b9d4da21e8d4e4294a9bda51ee17d2df95e246a)
        ;;
    *) echo "Expected MCL_RPC_SANDBOX=bwrap or docker" >&2; exit 2 ;;
esac
timeout 90 "${sandbox[@]}" /jdk/bin/java -ea -Dliquidbounce.folder=/test/LiquidBounce -Djava.awt.headless=true -Duser.home=/test \
    -cp "$cp" KnotCheck >"$logdir/output.log" 2>&1 || { tail -n 38 "$logdir/output.log"; exit 1; }
cd "$logdir"
if grep -E 'MCL (LB|Addon) Error|/ERROR\]|\[stub\]' output.log; then exit 1; fi
awk -F'Initializing Meteor addon ' 'NF > 1 && seen[$2]++ { print "Repeated initialization of " $2; exit 1 }' output.log
grep -Fq "MCL Fabric RPC test passed" output.log
grep -E 'Registered modules|ClickGUI (bound|checked)|MCL Fabric RPC test passed|round trip passed|legacy snapshots passed|restoration passed|in-world presence' output.log
