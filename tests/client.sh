#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:-both}
theme=false
skip=true
backend=test-firefox
browser_args=()
size=(800 540)
display=1024x768x24
logdir="$PWD/build/client-$mode"
if [[ ${2:-} == theme || ${2:-} == cef ]]; then
    [[ "$mode" == both || "$mode" == numby ]] || exit 2
    theme=true
    skip=false
    logdir+="-$2"
elif [[ ${2:-} == break-indicators && $mode == vanilla ]]; then
    logdir="$PWD/build/client-break-indicators"
elif [[ ${2:-client} != client ]]; then
    echo "Usage: bash tests/client.sh <profile> [client|theme|cef] or bash tests/client.sh vanilla break-indicators" >&2
    exit 2
fi
if [[ ${3:-} == hontun-gui && ${2:-} != break-indicators ]]; then
    logdir+="-hontun-gui"
elif [[ $# -gt 2 ]]; then
    echo "Usage: bash tests/client.sh <profile> [client|theme|cef] [hontun-gui]" >&2
    exit 2
fi
source tests/fabric-env.sh
if [[ ${3:-} == hontun-gui ]]; then
    source tests/hontun-gui/prepare.sh
fi
if [[ ${2:-} == break-indicators ]]; then
    # Only the render mixin. No third-party entrypoint, remaining classes or unrelated mixins.
    (cd "$refs/addons" && sha256sum --check --quiet SHA256SUMS)
    extra="$testdir/break"
    mkdir "$extra"
    unzip -q "$refs/addons/meteor-plus-1.0.9.5+26.3.jar" \
        'nekiplay/meteorplus/mixin/meteorclient/modules/BreakIndicatorsMixin.class' -d "$extra"
    cat >"$extra/fabric.mod.json" <<'EOF'
{"schemaVersion":1,"id":"mclbreaktest","version":"1.0.0","environment":"client","mixins":["mclbreaktest.mixins.json"]}
EOF
    cat >"$extra/mclbreaktest.mixins.json" <<'EOF'
{"required":true,"package":"nekiplay.meteorplus.mixin","compatibilityLevel":"JAVA_17","client":["meteorclient.modules.BreakIndicatorsMixin"]}
EOF
    jar --create --file "$testdir/mods/mclbreaktest.jar" -C "$extra" .
    echo "Testing the isolated Meteor Plus BreakIndicatorsMixin"
fi
if [[ ${2:-} == cef ]]; then
    backend=cef
    test -r "$refs/cef/linux_amd64/libcef.so" || { echo "Missing ../refs/cef/linux_amd64" >&2; exit 1; }
    browser_args=(--ro-bind "$refs/cef/linux_amd64" /cef --setenv PROVIDED_JCEF_PATH /tmp/cef)
    size=(1180 960)
    display=1280x1024x24
fi
mkdir "$testdir/api"
unzip -p "$refs/deps/LiquidBounce.jar" 'META-INF/jars/liquidbounce-cef-*.jar' > "$testdir/api/cef.jar"
unzip -p "$testdir/api/cef.jar" 'META-INF/jars/jcef-*.jar' > "$testdir/api/jcef.jar"
javac -proc:none -cp "build/meteor-compat.jar:$refs/deps/*:libs/*:$testdir/api/*" -d "$testdir/probe" tests/AddonVersions.java tests/client/*.java
jar --create --file "$testdir/mods/mcltest.jar" -C "$testdir/probe" . -C tests/client fabric.mod.json
if [[ $theme == true ]]; then cp tests/client/{theme,discord_test}.py "$testdir/"; fi
cd "$testdir"
printf '%s\n' 'onboardAccessibility:false' 'skipMultiplayerWarning:true' 'renderDistance:3' 'simulationDistance:5' 'enableVsync:false' 'maxFps:30' 'pauseOnLostFocus:false' 'lang:en_us' 'tutorialStep:none' 'guiScale:2' >options.txt
launch_mcl_client() {
timeout -k 10s 200s bwrap --unshare-all --hostname localhost --ro-bind "$testdir/hosts" /etc/hosts --die-with-parent --clearenv \
    --ro-bind /usr /usr --ro-bind /etc/fonts /etc/fonts --symlink usr/lib /lib --symlink usr/lib /lib64 --symlink usr/bin /bin \
    --dev /dev --proc /proc --tmpfs /tmp --ro-bind "$jdk" /jdk --ro-bind "$refs/deps" /deps \
    --ro-bind "$refs/fabric/assets" /assets --bind "$testdir" /test --chdir /test \
    --setenv HOME /test --setenv LANG C.UTF-8 --setenv PATH /usr/bin --setenv CI true \
    --setenv SDL_VIDEO_FORCE_EGL 1 --setenv XDG_RUNTIME_DIR /tmp --setenv LIBGL_ALWAYS_SOFTWARE 1 --setenv LP_NUM_THREADS 4 --setenv ALSOFT_DRIVERS null \
    --setenv LB_DISCORD_SKIP "$skip" --setenv LB_BROWSER_SKIP "$skip" --setenv LB_BROWSER_BACKEND "$backend" "${browser_args[@]}" --setenv BROWSER /usr/bin/true --setenv LB_BASIC_MODE true --setenv LB_DEEPLEARNING_SKIP true \
    --setenv LB_API_SKIP true --setenv LB_CHAT_SKIP true --setenv LB_INTEROP_SKIP "$skip" \
    /usr/bin/xvfb-run -a -s "-screen 0 $display -nolisten tcp" /bin/bash -c '
        if [[ -f theme.py && ! -f restart.check ]]; then
            if [[ "$LB_BROWSER_BACKEND" == cef ]]; then cp -r /cef /tmp/cef || exit 1; fi
            python3 -u discord_test.py >discord.log 2>&1 &
            python3 -u theme.py >theme.log 2>&1 &
        fi
        exec "$@"
    ' mcl /jdk/bin/java -Dmcl.theme="$theme"  --enable-native-access=ALL-UNNAMED -Djna.tmpdir=/tmp -XX:ActiveProcessorCount=6 -Xmx2G \
    -Dliquidbounce.folder=/test/LiquidBounce -Duser.home=/test -cp "$cp" net.fabricmc.loader.impl.launch.knot.KnotClient \
    --gameDir /test --assetsDir /assets --assetIndex 34 --username MclTest --accessToken 0 --offlineDeveloperMode \
    --version 26.3 --width "${size[0]}" --height "${size[1]}" --graphicsBackend opengl --disableMultiplayer >"$logdir/$1" 2>&1
}
status=0
launch_mcl_client output.log || status=$?
if [[ -f theme.log ]]; then cp theme.log "$logdir/"; fi
if [[ -f discord.log ]]; then cp discord.log "$logdir/"; fi
if [[ -d screenshots ]]; then cp screenshots/*.png "$logdir/"; fi
if [[ -d crash-reports ]]; then cp crash-reports/*.txt "$logdir/"; fi
grep -E 'MCL TEST|Initializing Meteor|is taken|MCL (LB|Addon) Error' "$logdir/output.log" || true
if [[ ${3:-} == hontun-gui ]]; then
    verify_hontun_gui "$logdir/output.log"
    grep -Fq 'MCL TEST Hontun rounded rectangle submitted' "$logdir/output.log"
fi
if [[ $status -ne 0 ]] || ! grep -q "MCL TEST complete" "$logdir/output.log" ||
    grep -E 'MCL (LB|Addon) Error: |MCL TEST failed|\[stub\]' "$logdir/output.log" | grep -vF 'Error: MCL_EXPECTED' ; then
    tail -n 24 "$logdir/output.log"
    exit 1
fi
if [[ "$theme" == true ]]; then
    grep -Fq 'Stock LiquidBounce ClickGUI test passed' theme.log
    grep -Fq 'LiquidBounce activity restored on the same connection' discord.log
    if grep -q 'Traceback' discord.log; then cat discord.log; exit 1; fi
    cat discord.log
    if [[ ${3:-} == hontun-gui ]]; then test -s screenshots/clickgui-hontun.png; fi
    test -s screenshots/clickgui-quick.png
    test -s screenshots/clickgui-hud.png
    if [[ "$mode" == both ]]; then test -s screenshots/clickgui-walker.png; fi
    test -s screenshots/clickgui-rpc.png
    if [[ "$backend" == cef ]]; then
        test -s screenshots/notice-addon.png
        test -s screenshots/notice-lb.png
    fi
fi
java -Djava.awt.headless=true "$logdir/../../tests/RenderedText.java" screenshots/mcl-probe.png "${3:-}"
if [[ "$theme" == true && "$mode" == both ]]; then
    test -s LiquidBounce/modules.json && test -s LiquidBounce/settings.json || { echo 'Missing saved LB files'; exit 1; }
    if grep -Eq 'Meteor / Sample|Sample action|Toggle Smooth Camera|test-extension|test-color|"name"[[:space:]]*:[[:space:]]*"Kills"' LiquidBounce/settings.json; then
        echo "Temporary settings or actions leaked into settings.json"
        exit 1
    fi
    touch restart.check
    theme=false
    skip=true
    echo "Restarting Minecraft with the same test profile"
    launch_mcl_client restart.log || status=$?
    if [[ $status -ne 0 ]] || ! grep -qF 'MCL TEST restart restored' "$logdir/restart.log" ||
        grep -E 'MCL (LB|Addon) Error: |MCL TEST failed|\[stub\]' "$logdir/restart.log"; then
        tail -30 "$logdir/restart.log"
        exit 1
    fi
    grep -F 'MCL TEST restart confetti Ctrl+G Hold passed' "$logdir/restart.log"
    grep -F 'MCL TEST Meteor HUD restored' "$logdir/restart.log"
    grep -F 'MCL TEST restart restored' "$logdir/restart.log"
    if [[ ${3:-} == hontun-gui ]]; then
        verify_hontun_gui "$logdir/restart.log"
        grep -E 'MCL TEST (26 )?Hontun ' "$logdir/restart.log"
    fi
fi
