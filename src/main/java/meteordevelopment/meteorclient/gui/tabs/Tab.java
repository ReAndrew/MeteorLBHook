package meteordevelopment.meteorclient.gui.tabs;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorcompat.BugNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public abstract class Tab {
    public final String name;

    public Tab(String name) { this.name = name; }

    public void openScreen(GuiTheme theme) {
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread()) {
            mc.execute(() -> openScreen(theme));
            return;
        }
        try {
            TabScreen screen = createScreen(theme);
            screen.addDirect(theme.topBar()).top().centerX();
            mc.gui.setScreen(screen);
        } catch (RuntimeException | LinkageError failure) {
            BugNotifier.report(name + " / openScreen", failure);
        }
    }

    public abstract TabScreen createScreen(GuiTheme theme);
    public abstract boolean isScreen(Screen screen);
}
