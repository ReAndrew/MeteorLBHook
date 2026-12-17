# Sourced from tests/client.sh. Keep the original graphics mixins and shaders, with no add-on entrypoints.
addon="$refs/hontun-1.1.0-26.3.jar"
echo "077678ea1ad7192d74e237cf31d0bc34edf2b9e5d13e43eb972ae478bd453314  $addon" | sha256sum --check --quiet
gui="$testdir/hontun-gui"
mkdir "$gui"
prefix=cz/honzasik/hontun/gui
unzip -q "$addon" -d "$gui" hontun-gui.mixins.json 'assets/hontun/shaders/*' 'assets/hontun/font/lexend-deca-*' \
    'cz/honzasik/hontun/utils/HontunTheme*.class' "$prefix/HontunGui.class" \
    "$prefix/"{api,mixin,render,tabs,theme,transition,util}'/*.class' \
    "$prefix/screen/"{'HontunModule*',HontunScreen,HontunSearchScreen,ActiveLabel,'settings/*'}.class \
    "$prefix/widget/"{IWidgetBackport,IConditionalWidget,WGuiTexture,HontunCards,HontunIcons,HontunRound,TerminalWidgets}.class \
    "$prefix/widget/"{container,input,pressable}'/*.class' "$prefix/widget/HontunShapes*.class"
cp tests/hontun-gui/fabric.mod.json "$gui/"
javac -proc:none -cp "$gui:build/meteor-compat.jar:$refs/deps/*:libs/*" -d "$gui" tests/hontun-gui/*.java
jar --create --file "$testdir/mods/mclhontunguitest.jar" -C "$gui" .
echo "Testing Hontun's hontun-gui.mixins.json (26 Meteor and 5 client mixins), theme, tab and shaders"

verify_hontun_gui() {
    local log=$1 marker
    for marker in '26 Hontun GUI mixins, 21 Meteor targets and active LiquidBounce theme passed' \
                  'Hontun GUI accessors, setting dependencies and LB visibility passed' \
                  'Hontun tab in LB and light-mode round trip passed' \
                  'Hontun Lexend Deca fonts and LB Inter default passed' \
                  'Hontun ROUNDED_UI GPU compilation and cache passed'; do
        if ! grep -Fq "MCL TEST $marker" "$log"; then
            echo "Missing $marker in $log" >&2
            return 1
        fi
    done
    if grep -E "Couldn't (preload shader|find source for .* shader).*hontun:|Screen transition shader did not compile" "$log"; then
        return 1
    fi
}
