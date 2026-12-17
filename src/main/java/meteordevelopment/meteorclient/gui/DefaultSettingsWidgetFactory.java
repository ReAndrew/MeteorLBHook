package meteordevelopment.meteorclient.gui;

import meteordevelopment.meteorclient.gui.utils.SettingsWidgetFactory;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.Settings;

/** Keep the original settings so the active LB theme can create native controls. */
public class DefaultSettingsWidgetFactory extends SettingsWidgetFactory {
    public DefaultSettingsWidgetFactory(GuiTheme theme) { super(theme); }

    @Override
    public WWidget create(GuiTheme theme, Settings settings, String filter) {
        return theme.w(new LiquidTheme.Fields(settings, filter));
    }

    protected double settingTitleTopMargin() { return 6; }
}
