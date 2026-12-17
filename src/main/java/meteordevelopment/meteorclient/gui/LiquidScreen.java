package meteordevelopment.meteorclient.gui;

import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorcompat.BugNotifier;
import net.ccbluex.liquidbounce.integration.screen.CustomScreenType;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomMinecraftScreen;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomSharedMinecraftScreen;
import net.ccbluex.liquidbounce.integration.theme.ThemeManager;
import net.minecraft.client.gui.screens.Screen;

final class LiquidScreen extends TabScreen {
    private final CustomScreenType type;

    LiquidScreen(GuiTheme theme, CustomScreenType type) {
        super(theme, new Tab(type.name()) {
            public TabScreen createScreen(GuiTheme theme) { return new LiquidScreen(theme, type); }
            public boolean isScreen(Screen screen) { return matches(screen, type); }
        });
        this.type = type;
    }

    private static boolean matches(Screen screen, CustomScreenType type) {
        return screen instanceof CustomMinecraftScreen lb && lb.getScreenType() == type
                || screen instanceof LiquidScreen redirect && redirect.type == type;
    }

    static boolean isClickGui(Screen screen) { return matches(screen, CustomScreenType.CLICK_GUI); }

    @Override
    public void initWidgets() {
        try {
            var target = ThemeManager.INSTANCE.getScreenLocation(type, false);
            minecraft.gui.setScreen(new CustomSharedMinecraftScreen(type, target.getTheme(), null, parent));
        } catch (RuntimeException | LinkageError failure) {
            BugNotifier.lb(type.name(), failure);
            minecraft.gui.setScreen(parent);
        }
    }
}
