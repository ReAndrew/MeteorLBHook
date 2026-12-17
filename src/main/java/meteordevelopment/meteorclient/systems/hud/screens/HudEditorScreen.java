package meteordevelopment.meteorclient.systems.hud.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.minecraft.client.Minecraft;

/** Element controls are under Settings → Meteor HUD in LiquidBounce's ClickGUI. */
public class HudEditorScreen extends WidgetScreen {
    public HudEditorScreen(GuiTheme theme) { super(theme, "HUD Editor"); }

    @Override public void initWidgets() {
        if (minecraft == null || minecraft.gui.screen() != this) return;
        var target = GuiThemes.get().modulesScreen();
        target.parent = parent;
        minecraft.gui.setScreen(target);
    }

    public static boolean isOpen() {
        var mc = Minecraft.getInstance();
        return mc != null && mc.gui != null && mc.gui.screen() instanceof HudEditorScreen;
    }
}
