package meteordevelopment.meteorclient.systems.modules.render;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.events.game.ItemStackTooltipEvent;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.EChestMemory;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.TextTooltipComponent;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.utils.inventory.PeekContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Add-ons can opt into Meteor tooltip events. LiquidBounce owns the interactive viewer. */
public class BetterTooltips extends Module {
    public enum DisplayWhen { Keybind, Always }
    public static final Color ECHEST_COLOR = new Color(0, 50, 50);

    private final Setting<DisplayWhen> displayWhen = settings.getDefaultGroup().add(new EnumSetting.Builder<DisplayWhen>()
            .name("display-when").description("When to show container previews.").defaultValue(DisplayWhen.Keybind).build());
    private final Setting<Keybind> keybind = settings.getDefaultGroup().add(new KeybindSetting.Builder()
            .name("keybind").description("Hold to preview the contents.").defaultValue(Keybind.fromKey(InputConstants.KEY_LALT))
            .visible(() -> displayWhen.get() == DisplayWhen.Keybind).build());
    private final Setting<Boolean> containers = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("containers").description("Show items stored in containers.").defaultValue(true).build());
    private final Setting<Boolean> echest = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("echests").description("Show the last observed ender chest inventory.").defaultValue(true).build());
    private final Setting<Boolean> openContents = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("open-contents").description("Open the hovered container in LiquidBounce.").defaultValue(true).build());
    private final Setting<Keybind> openContentsKey = settings.getDefaultGroup().add(new KeybindSetting.Builder()
            .name("open-contents-key").description("Open a read-only view of the container.")
            .defaultValue(Keybind.fromButton(InputConstants.MOUSE_BUTTON_MIDDLE)).visible(openContents::get).build());
    private final Setting<Boolean> pauseInCreative = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("pause-in-creative").description("Keep creative item picking available.")
            .defaultValue(true).visible(openContents::get).build());
    private final Setting<Boolean> foodInfo = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("food-info").description("Show nutrition and saturation values.").defaultValue(true).build());
    public final Setting<Boolean> byteSize = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("byte-size").description("Show serialized item size in bytes.").defaultValue(false).build());

    public BetterTooltips() {
        super(Categories.Render, "better-tooltips", "Preview containers in tooltips and open them in LiquidBounce.");
    }

    private boolean isPressed() { return displayWhen.get() == DisplayWhen.Always || keybind.get().isPressed(); }
    private boolean previewEChest() { return echest.get() && isPressed(); }
    public boolean previewShulkers() { return isActive() && containers.get() && isPressed(); }

    @EventHandler
    private void appendTooltip(ItemStackTooltipEvent event) {
        boolean visible = !event.list().isEmpty();
        if (visible && foodInfo.get()) {
            var food = event.itemStack().get(DataComponents.FOOD);
            if (food != null) event.appendStart(Component.literal("🍖 %d (💛 %.1f)"
                    .formatted(food.nutrition(), food.saturation())).withStyle(ChatFormatting.GRAY));
        }
        if (visible && byteSize.get() && mc.player != null) event.appendEnd(sizeLabel(event.itemStack()));
        appendPreviewTooltipText(event, visible);
    }

    private Component sizeLabel(ItemStack stack) {
        var ops = mc.player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var nbt = ItemStack.CODEC.encodeStart(ops, stack).result();
        if (nbt.isEmpty()) return Component.literal("Error getting bytes.").withStyle(ChatFormatting.RED);
        try (var output = new DataOutputStream(OutputStream.nullOutputStream())) {
            nbt.get().write(output);
            return Component.literal(output.size() + " bytes").withStyle(ChatFormatting.DARK_GRAY);
        } catch (IOException e) {
            return Component.literal("Error getting bytes.").withStyle(ChatFormatting.RED);
        }
    }

    private void appendPreviewTooltipText(ItemStackTooltipEvent event, boolean spacer) {
        var stack = event.itemStack();
        var contents = stack.get(DataComponents.CONTAINER);
        boolean preview = stack.is(Items.ENDER_CHEST) ? echest.get()
                : containers.get() && contents != null && contents.size() > 0;
        if (!preview || isPressed()) return;
        if (spacer) event.appendEnd(Component.empty());
        event.appendEnd(Component.literal("Hold " + ChatFormatting.YELLOW + keybind.get() + ChatFormatting.RESET + " to preview"));
    }

    @EventHandler
    private void getTooltipData(TooltipDataEvent event) {
        if (event.tooltipData != null) return;
        var stack = event.itemStack;
        if (stack.is(Items.ENDER_CHEST)) {
            if (previewEChest()) event.tooltipData = EChestMemory.isKnown()
                    ? new ContainerTooltipComponent(EChestMemory.ITEMS.toArray(ItemStack[]::new), ECHEST_COLOR)
                    : new TextTooltipComponent(Component.literal("Unknown inventory.").withStyle(ChatFormatting.DARK_RED));
        } else {
            var contents = stack.get(DataComponents.CONTAINER);
            if (contents != null && contents.size() > 0 && previewShulkers())
                event.tooltipData = new ContainerTooltipComponent(contents.itemCopies().limit(27).toArray(ItemStack[]::new), tint(stack));
        }
    }

    public static Color tint(ItemStack stack) {
        if (stack.is(Items.ENDER_CHEST)) return ECHEST_COLOR;
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock box
                && box.getColor() != null) {
            int rgb = box.getColor().getTextureDiffuseColor();
            return new Color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255);
        }
        return Color.WHITE;
    }

    public boolean openContents() {
        return mc.player != null && isActive() && openContents.get()
                && (!pauseInCreative.get() || !mc.player.hasInfiniteMaterials());
    }

    public boolean shouldOpenContents(InputWithModifiers input) {
        if (!openContents()) return false;
        var bind = openContentsKey.get();
        return input instanceof MouseButtonEvent click && bind.matches(click.buttonInfo())
                || input instanceof KeyEvent key && bind.matches(key);
    }

    public boolean openContent(ItemStack stack) {
        if (!openContents() || stack.isEmpty()) return false;
        var parent = mc.gui.screen();
        PeekContainerScreen screen;
        if (stack.is(Items.ENDER_CHEST)) {
            if (!EChestMemory.isKnown()) return false;
            var snapshot = EChestMemory.ITEMS.stream().map(ItemStack::copy).toList();
            screen = new PeekContainerScreen(stack.getHoverName(), snapshot, 3, parent);
        } else {
            screen = PeekContainerScreen.Companion.fromItemStack(stack, parent);
        }
        if (screen == null) return false;
        mc.gui.setScreen(screen);
        return true;
    }
}
