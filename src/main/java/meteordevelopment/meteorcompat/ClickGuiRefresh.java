package meteordevelopment.meteorcompat;

import net.ccbluex.liquidbounce.integration.screen.CustomScreenType;
import net.ccbluex.liquidbounce.integration.screen.ScreenManager;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomMinecraftScreen;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomStandaloneMinecraftScreen;
import net.minecraft.client.Minecraft;

/** The stock theme keeps mounted inputs after a PUT. Refresh only on explicit actions
 * that replace rows or populate other controls. Never reload a different screen. */
final class ClickGuiRefresh {
    private static volatile CustomMinecraftScreen pending;
    private static volatile boolean cacheDirty;
    private static volatile long ticks;

    private ClickGuiRefresh() {}

    static void request() {
        // An action can close the screen before the next tick. Keep the cached page dirty
        // until it actually gets a chance to synchronize.
        cacheDirty = true;
        var mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null) return;
        if (mc.gui.screen() instanceof CustomMinecraftScreen gui && gui.getScreenType() == CustomScreenType.CLICK_GUI)
            pending = gui;
    }

    static boolean requested() { return pending != null; }
    static long ticks() { return ticks; }

    // A command can change a control while the separate RShift browser is hidden.
    static void invalidateCache() { cacheDirty = true; }

    static void tick() {
        ticks++;
        var mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null) return;
        var requested = pending;
        pending = null;
        if (!(mc.gui.screen() instanceof CustomMinecraftScreen screen)
                || screen.getScreenType() != CustomScreenType.CLICK_GUI) return;
        if (screen instanceof CustomStandaloneMinecraftScreen cached) {
            if (!cacheDirty && screen != requested) return;
            cacheDirty = false;
            cached.sync();
        } else {
            // Add-on windows use the shared browser, which does not update the cached page.
            cacheDirty = true;
            if (screen == requested) {
                var browser = ScreenManager.INSTANCE.getMainBrowser();
                if (browser != null) browser.reload();
            }
        }
    }
}
