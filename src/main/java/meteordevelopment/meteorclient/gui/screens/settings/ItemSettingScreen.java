package meteordevelopment.meteorclient.gui.screens.settings;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.settings.ItemSetting;

public class ItemSettingScreen extends LiquidSettingScreen {
    public ItemSettingScreen(GuiTheme theme, ItemSetting setting) { super(theme, setting); }
    public void initTable() { initWidgets(); }
}
