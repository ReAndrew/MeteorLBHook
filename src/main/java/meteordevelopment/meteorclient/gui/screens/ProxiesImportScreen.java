package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;

import java.io.File;

/** Import is an explicit user action in LiquidBounce's proxy manager. */
public class ProxiesImportScreen extends WindowScreen {
    public ProxiesImportScreen(GuiTheme theme, File file) {
        super(theme, "Import Proxies");
    }

    @Override public void initWidgets() {
        if (minecraft != null && minecraft.gui.screen() == this) {
            openManager();
            return;
        }
        // Embedded screens are collected as widgets. Let the user opt into the native manager.
        add(theme.label("Import proxies in LiquidBounce").color(theme.textSecondaryColor()));
        add(theme.button("Open proxy manager")).widget().action = this::openManager;
    }

    private void openManager() {
        var manager = theme.proxiesScreen();
        manager.parent = parent;
        minecraft.gui.setScreen(manager);
    }
}
