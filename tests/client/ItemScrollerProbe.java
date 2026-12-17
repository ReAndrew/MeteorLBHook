package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.InventoryTweaks;
import net.ccbluex.liquidbounce.features.module.modules.misc.ModuleItemScroller;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleBetterInventory;

final class ItemScrollerProbe {
    static void check() {
        var view = Modules.get().get(InventoryTweaks.class);
        var host = ModuleBetterInventory.INSTANCE;
        var scroller = ModuleItemScroller.INSTANCE;
        if (view == null || view != Modules.get().get("inventory-tweaks")
                || !view.mcl$registeredName().equals(host.getName()))
            throw new AssertionError("InventoryTweaks alias");
        boolean beforeHost = host.getEnabled(), beforeScroller = scroller.getEnabled();
        try {
            for (boolean enabled : new boolean[]{false, true}) {
                host.setEnabled(enabled);
                for (boolean drag : new boolean[]{false, true}) {
                    scroller.setEnabled(drag);
                    if (view.mouseDragItemMove() != drag || view.isActive() != enabled
                            || host.getEnabled() != enabled || scroller.getRunning() != drag)
                        throw new AssertionError("BetterInventory=" + enabled + ", ItemScroller=" + drag);
                }
            }
        } finally {
            scroller.setEnabled(beforeScroller);
            host.setEnabled(beforeHost);
        }
        MeteorClient.LOG.info("MCL TEST InventoryTweaks and ItemScroller states passed");
    }
}
