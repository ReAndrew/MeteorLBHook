package meteordevelopment.meteorclient.utils.player;

import net.ccbluex.liquidbounce.utils.inventory.EnderChestInventoryTracker;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/** Snapshot of the inventory already observed by the native LiquidBounce tracker. */
public final class EChestMemory {
    public static final NonNullList<ItemStack> ITEMS = NonNullList.withSize(27, ItemStack.EMPTY);
    private static List<ItemStack> last;
    private static boolean known;

    private EChestMemory() {}
    public static boolean isKnown() { return known; }

    public static void opened(Screen screen) {
        if (screen instanceof ContainerScreen chest && chest.getMenu().getType() == MenuType.GENERIC_9x3
                && chest.getTitle().getString().equals(Component.translatable("container.enderchest").getString()))
            known = true;
    }

    public static void tick() {
        if (!known) return;
        var items = EnderChestInventoryTracker.INSTANCE.getStacks();
        if (items == last || items.size() != ITEMS.size()) return;
        for (int i = 0; i < items.size(); i++) ITEMS.set(i, items.get(i).copy());
        last = items;
    }

    public static void clear() {
        known = false;
        last = null;
        ITEMS.clear();
    }
}
