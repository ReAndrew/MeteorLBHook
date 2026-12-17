package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import net.minecraft.client.gui.screens.Screen;

/** Built-in Meteor tabs open the active LiquidBounce ClickGUI. Add-on tabs keep their widget trees. */
abstract class LiquidTab extends Tab {
    LiquidTab(String title) { super(title); }
    @Override public TabScreen createScreen(GuiTheme theme) { return GuiThemes.get().modulesScreen(); }
    @Override public boolean isScreen(Screen screen) { return GuiThemes.get().isModulesScreen(screen); }
}
