package test.mcl;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.BetterTooltips;
import meteordevelopment.meteorclient.utils.player.EChestMemory;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.TextTooltipComponent;
import net.ccbluex.liquidbounce.event.EventManager;
import net.ccbluex.liquidbounce.event.events.KeyboardKeyEvent;
import net.ccbluex.liquidbounce.utils.inventory.PeekContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.sdl.SDLKeycode;

import java.util.List;

final class TooltipProbe {
    static void check(Minecraft mc) {
        var module = Modules.get().get(BetterTooltips.class);
        var parent = mc.gui.screen();
        var apple = new ItemStack(Items.APPLE);
        var chest = new ItemStack(Items.ENDER_CHEST);
        var box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, apple)));
        var bundle = new ItemStack(Items.BUNDLE);
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(Items.APPLE))));
        var context = Item.TooltipContext.of(mc.level);
        if (module.openContents() || module.openContent(box)) throw new AssertionError("preview before enable");
        module.setEnabled(true);
        try {
            if (!module.isActive()) throw new AssertionError("BetterTooltips not active");
            if (module.openContents() == mc.player.hasInfiniteMaterials()) throw new AssertionError("creative guard");
            module.settings.get("pause-in-creative", Boolean.class).set(false);
            module.byteSize.set(true);
            var lines = apple.getTooltipLines(context, mc.player, TooltipFlag.NORMAL);
            if (lines.stream().noneMatch(line -> line.getString().contains("🍖"))
                    || lines.stream().noneMatch(line -> line.getString().matches("[1-9][0-9]* bytes")))
                throw new AssertionError("missing ItemStackTooltipEvent edits");
            if (box.getTooltipImage().isPresent()
                    || box.getTooltipLines(context, mc.player, TooltipFlag.NORMAL).stream()
                    .noneMatch(line -> line.getString().endsWith("to preview")))
                throw new AssertionError("preview key");
            var alt = InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LALT);
            EventManager.INSTANCE.callEvent(new KeyboardKeyEvent(alt, SDLKeycode.SDLK_LALT, alt.getValue(),
                    InputConstants.PRESS, SDLKeycode.SDL_KMOD_LALT, parent));
            try {
                if (!(box.getTooltipImage().orElseThrow() instanceof ContainerTooltipComponent))
                    throw new AssertionError("held Alt");
            } finally {
                EventManager.INSTANCE.callEvent(new KeyboardKeyEvent(alt, SDLKeycode.SDLK_LALT, alt.getValue(),
                        InputConstants.RELEASE, 0, parent));
            }
            if (box.getTooltipImage().isPresent()) throw new AssertionError("released Alt");
            module.settings.get("display-when", BetterTooltips.DisplayWhen.class).set(BetterTooltips.DisplayWhen.Always);
            checkImage(mc, box, 1);
            if (!(bundle.getTooltipImage().orElseThrow() instanceof BundleTooltip))
                throw new AssertionError("replaced vanilla bundle tooltip");
            if (module.openContent(apple) || module.openContent(chest) || mc.gui.screen() != parent
                    || !(ClientTooltipComponent.create(chest.getTooltipImage().orElseThrow()) instanceof TextTooltipComponent))
                throw new AssertionError("unknown ender chest");

            var inventory = mc.player.getInventory();
            EChestMemory.opened(new ContainerScreen(ChestMenu.threeRows(0, inventory), inventory,
                    Component.translatable("container.enderchest")));
            EChestMemory.ITEMS.set(26, apple);
            checkImage(mc, chest, 26);
            for (var stack : List.of(box, bundle, chest))
                if (!module.openContent(stack) || !(mc.gui.screen() instanceof PeekContainerScreen))
                    throw new AssertionError("native viewer for " + stack);
            for (int i = 0; i < 3; ++i) mc.gui.screen().onClose();
            if (mc.gui.screen() != parent) throw new AssertionError("preview parent");
        } finally {
            if (mc.gui.screen() != parent) mc.gui.setScreen(parent);
            module.setEnabled(false);
            module.settings.reset();
            EChestMemory.clear();
        }
        if (box.getTooltipImage().isPresent() || module.openContent(box)) throw new AssertionError("preview after disable");
        MeteorClient.LOG.info("MCL TEST tooltips and native container previews passed");
    }

    private static void checkImage(Minecraft mc, ItemStack stack, int slot) {
        var image = stack.getTooltipImage().orElseThrow();
        if (!(image instanceof ContainerTooltipComponent component) || ClientTooltipComponent.create(image) != image)
            throw new AssertionError("container tooltip");
        var graphics = new GuiGraphicsExtractor(mc, new GuiRenderState(), 0, 0) {
            int apples;
            @Override public void item(ItemStack item, int x, int y) {
                if (item.is(Items.APPLE)) {
                    if (x != 8 + (slot % 9) * 18 || y != 7 + (slot / 9) * 18)
                        throw new AssertionError("wrong preview slot " + slot);
                    apples++;
                }
                super.item(item, x, y);
            }
        };
        component.extractImage(mc.font, 0, 0, component.getWidth(mc.font), component.getHeight(mc.font), graphics);
        if (graphics.apples != 1) throw new AssertionError("missing preview slot " + slot);
    }
}
