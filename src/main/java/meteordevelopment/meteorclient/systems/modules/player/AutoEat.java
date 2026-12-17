package meteordevelopment.meteorclient.systems.modules.player;

import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.features.module.modules.player.ModuleSmartEat;
import net.ccbluex.liquidbounce.utils.client.SilentHotbar;
import net.ccbluex.liquidbounce.utils.combat.CombatManager;
import net.ccbluex.liquidbounce.utils.inventory.Slots;
import net.ccbluex.liquidbounce.utils.item.ItemCategorizationsKt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;

import java.util.Arrays;
import java.util.List;

/** A view of SmartEat's AutoEat group. LiquidBounce owns item selection and use. */
public class AutoEat extends Module {
    private static final ToggleableValueGroup AUTO =
            (ToggleableValueGroup) ModuleSmartEat.INSTANCE.getSettings().get("AutoEat");
    private static final Value<?> MIN_HUNGER = Arrays.stream(AUTO.getContainedValues())
            .filter(value -> value.getName().equals("MinHunger")).findFirst().orElseThrow();
    private static final Value<?> NOT_DURING_COMBAT = ModuleSmartEat.INSTANCE.getSettings().get("NotDuringCombat");

    public final Setting<List<Item>> blacklist = settings.getDefaultGroup().add(new ItemListSetting.Builder()
            .name("blacklist").description("Exclude foods from add-on shouldEat queries only.")
            .filter(item -> ItemCategorizationsKt.isFood(item.components())).build());
    public boolean eating;

    public AutoEat() { super(StandIns.CATEGORY, "auto-eat", "LiquidBounce SmartEat / AutoEat"); }

    // Toggling the child must not turn on SmartEat's separate SilentOffhand feature.
    @Override public boolean getEnabled() { return AUTO.getEnabled(); }
    @Override public void setEnabled(boolean enabled) {
        AUTO.setEnabled(enabled);
        if (!enabled) eating = false;
    }
    @Override public boolean isActive() { return AUTO.getRunning(); }
    @Override public void onDeactivate() { eating = false; }

    private boolean hungry() {
        return mc.player.getFoodData().getFoodLevel() < (int) MIN_HUNGER.get()
                && (!Boolean.TRUE.equals(NOT_DURING_COMBAT.get()) || !CombatManager.INSTANCE.isInCombat());
    }

    public boolean shouldEat() {
        if (!isActive() || mc.player == null || !hungry()) return false;
        return Slots.OffhandWithHotbar.findSlot(stack ->
                ItemCategorizationsKt.isFood(stack) && !blacklist.get().contains(stack.getItem())) != null;
    }

    @Override public void refreshProxy() {
        eating = false;
        if (!isActive() || mc.player == null || !mc.player.isUsingItem()) return;
        var animation = mc.player.getUseItem().getUseAnimation();
        if (animation != ItemUseAnimation.EAT && animation != ItemUseAnimation.DRINK) return;
        // Offhand use does not select a slot, so no requester is recorded for that hand.
        eating = mc.player.getUsedItemHand() == InteractionHand.OFF_HAND
                ? hungry() && ItemCategorizationsKt.isFood(mc.player.getUseItem())
                : SilentHotbar.INSTANCE.isSlotModifiedBy(AUTO);
    }
}
