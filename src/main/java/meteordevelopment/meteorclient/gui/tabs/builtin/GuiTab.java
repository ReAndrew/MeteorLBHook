package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.LiquidTheme;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import net.minecraft.client.gui.screens.Screen;

public class GuiTab extends LiquidTab {
    public GuiTab() { super("GUI"); }

    @Override public TabScreen createScreen(GuiTheme theme) { return new GuiScreen(theme, this); }
    @Override public boolean isScreen(Screen screen) { return screen instanceof GuiScreen || super.isScreen(screen); }

    private static class GuiScreen extends WindowTabScreen {
        public GuiScreen(GuiTheme theme, Tab tab) { super(theme, tab); }

        @Override public void initWidgets() {
            var settings = theme instanceof LiquidTheme lb ? lb.extensions() : theme.settings;
            settings.onActivated();
            add(theme.settings(settings)).expandX();
        }
    }
}
