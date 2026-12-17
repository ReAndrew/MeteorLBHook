package meteordevelopment.meteorclient.gui;

import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.Settings;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** The active ClickGUI always belongs to LiquidBounce. */
public final class LiquidTheme extends MeteorGuiTheme {
    private final Set<Setting<?>> defaults = Collections.newSetFromMap(new IdentityHashMap<>());

    public LiquidTheme() {
        super("LiquidBounce");
        for (var group : settings) group.forEach(defaults::add);
    }

    /** Show add-on extensions without offering controls for an inactive Meteor theme. */
    public Settings extensions() {
        var fields = new Settings();
        for (var group : settings) {
            for (var setting : group) {
                if (!defaults.contains(setting)) fields.getDefaultGroup().add(setting);
            }
        }
        return fields;
    }

    public static final class Fields extends WWidget {
        public final Settings settings;
        public final String filter;
        Fields(Settings settings, String filter) {
            this.settings = settings;
            this.filter = filter == null ? "" : filter;
        }
    }
}
