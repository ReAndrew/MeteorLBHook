package meteordevelopment.meteorclient.gui.screens.settings;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorcompat.WindowBridge;

public class ColorSettingScreen extends LiquidSettingScreen {
    // Class-level mixin targets only. LB supplies a single native picker for both channels.
    private class WBrightnessQuad extends WWidget {}
    private class WHueQuad extends WWidget {}

    public Runnable action;
    private final Setting<SettingColor> color;
    private final Runnable edit = () -> {
        if (WindowBridge.hosts(this) && action != null) action.run();
    };

    public ColorSettingScreen(GuiTheme theme, Setting<SettingColor> setting) {
        super(theme, setting);
        this.color = setting;
        color.mcl$observe(edit);
    }

    @Override public boolean toClipboard() {
        minecraft.keyboardHandler.setClipboard(color.get().toString());
        return true;
    }

    @Override public boolean fromClipboard() {
        if (!color.parse(minecraft.keyboardHandler.getClipboard().trim())) return false;
        if (!WindowBridge.hosts(this) && action != null) action.run();
        return true;
    }
}
