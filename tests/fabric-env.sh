# Shared setup for the isolated Fabric tests. Run from layer/ with mode and logdir set.
refs=$(cd ../refs && pwd)
case "$mode" in
    numby|vanilla|meteorist|meteorist-old|both) ;;
    *) echo "Expected numby, vanilla, meteorist, meteorist-old or both" >&2; exit 2 ;;
esac
mkdir -p "$logdir"
testdir=$(mktemp -d "$logdir/run.XXXXXX")
trap 'rm -rf "$testdir"' EXIT
mkdir -p "$testdir"/{launcher,probe,mods}
cp build/meteor-compat.jar "$refs"/fabric/*.jar "$refs"/deps/LiquidBounce.jar "$testdir/mods/"
if [[ "$mode" != vanilla ]]; then
    # Verify the executable fixtures against the repository pins before staging them
    # in the disposable test profile. Never run other JARs from the test folder.
    awk '$2 ~ /^MODS_TO_CHECK\/(Numby-Hack|meteorist)-/ { print $1 "  " $2 }' .github/ci/fixtures.lock |
        sha256sum --check --quiet
fi
if [[ "$mode" == numby || "$mode" == both ]]; then
    cp MODS_TO_CHECK/Numby-Hack-2.9.1.jar "$testdir/mods/"
fi
if [[ "$mode" == meteorist || "$mode" == both ]]; then
    cp MODS_TO_CHECK/meteorist-26.3-2.jar "$testdir/mods/"
elif [[ "$mode" == meteorist-old ]]; then
    cp MODS_TO_CHECK/meteorist-26.3-1.jar "$testdir/mods/"
fi
cp=launcher
for f in "$refs"/deps/*.jar; do
    case "${f##*/}" in
        LiquidBounce.jar|*kotlin*|MinecraftAuth*|discord-ipc*|atomicfu*|mixinextras*|netty-handler-proxy*|netty-codec-socks*) continue ;;
    esac
    cp+=":/deps/${f##*/}"
done
jdk=$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")
printf "127.0.0.1 localhost\n" > "$testdir/hosts"
