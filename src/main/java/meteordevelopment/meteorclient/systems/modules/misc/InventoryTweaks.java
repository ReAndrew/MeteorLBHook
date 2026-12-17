package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.misc.ModuleItemScroller;

/** Exposes the state of LiquidBounce's BetterInventory to add-ons. */
public class InventoryTweaks extends Module {
    public InventoryTweaks() { super(StandIns.CATEGORY, "inventory-tweaks", "LiquidBounce BetterInventory"); }

    /** ItemScroller handles Shift-drag independently of BetterInventory's visual settings. */
    public boolean mouseDragItemMove() {
        return ModuleItemScroller.INSTANCE.getRunning();
    }
}
