package meteordevelopment.meteorclient.gui.screens.settings;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.Settings;

/** A direct edit uses the same setting as the module, in a temporary LB panel. */
abstract class LiquidSettingScreen extends WindowScreen {
    private final Setting<?> setting;

    LiquidSettingScreen(GuiTheme theme, Setting<?> setting) {
        super(theme, setting.title);
        this.setting = setting;
    }

    @Override
    public void initWidgets() {
        var fields = new Settings();
        fields.getDefaultGroup().add(setting);
        add(theme.settings(fields));
    }
}
