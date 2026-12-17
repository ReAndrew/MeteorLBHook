package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.InteractionHand;

public record FindItemResult(int slot, int count) {
    public boolean found() { return slot != -1; }

    public InteractionHand getHand() {
        if (slot == SlotUtils.OFFHAND) return InteractionHand.OFF_HAND;
        var p = MeteorClient.mc.player;
        if (p != null && slot == p.getInventory().getSelectedSlot()) return InteractionHand.MAIN_HAND;
        return null;
    }

    public boolean isMainHand() { return getHand() == InteractionHand.MAIN_HAND; }

    public boolean isOffhand() { return getHand() == InteractionHand.OFF_HAND; }

    public boolean isHotbar() { return slot >= SlotUtils.HOTBAR_START && slot <= SlotUtils.HOTBAR_END; }

    public boolean isMain() { return slot >= SlotUtils.MAIN_START && slot <= SlotUtils.MAIN_END; }

    public boolean isArmor() { return slot >= SlotUtils.ARMOR_START && slot <= SlotUtils.ARMOR_END; }
}
