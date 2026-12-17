package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.inventory.Slot;

public class SlotUtils {
    public static final int HOTBAR_START = 0;
    public static final int HOTBAR_END = 8;

    public static final int MAIN_START = 9;
    public static final int MAIN_END = 35;

    public static final int ARMOR_START = 36;
    public static final int ARMOR_END = 39;

    public static final int OFFHAND = 40;

    /** Inventory index -> slot id in the currently open container (-1 if not present). */
    public static int indexToId(int i) {
        var mc = MeteorClient.mc;
        if (mc.player == null) return -1;
        var inv = mc.player.getInventory();
        for (Slot s : mc.player.containerMenu.slots) {
            if (s.container == inv && s.getContainerSlot() == i) return s.index;
        }
        return -1;
    }

    public static boolean isHotbar(int i) { return i >= HOTBAR_START && i <= HOTBAR_END; }

    public static boolean isMain(int i) { return i >= MAIN_START && i <= MAIN_END; }

    public static boolean isArmor(int i) { return i >= ARMOR_START && i <= ARMOR_END; }
}
