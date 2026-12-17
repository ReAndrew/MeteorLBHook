package meteordevelopment.meteorclient.gui;

import net.minecraft.client.Minecraft;
import java.io.File;

/** LiquidBounce renders the widget tree. Add-ons cannot replace its theme. */
public class GuiThemes {
    // Compatibility path for add-ons with their own GUI data. MCL never writes theme files.
    private static final File THEMES_FOLDER = new File(Minecraft.getInstance() == null ? null
            : Minecraft.getInstance().gameDirectory, "meteor-compat/gui/themes");
    private GuiThemes() {}
    private static final class Holder { static final LiquidTheme THEME = new LiquidTheme(); }

    // LiquidBounce owns theme selection and persistence. Meteor only sees the active adapter.
    public static void init() { get(); }
    public static void postInit() { get(); }
    public static void add(GuiTheme theme) {}
    public static void select(String name) {}
    public static void save() { saveTheme(); }
    private static void saveTheme() {}
    public static String[] getNames() { return new String[] { get().name }; }

    public static GuiTheme get() {
        return Holder.THEME;
    }
}
