package test.mcl;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.BetterTooltips;
import meteordevelopment.meteorclient.systems.modules.render.ItemHighlight;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.ccbluex.liquidbounce.utils.inventory.PeekContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.sdl.SDLKeycode;

import java.util.List;

/** Exercise the actual screen callbacks, stopping vanilla actions before they reach gameMode. */
final class ContainerProbe extends ContainerScreen {
    private int clones;

    private ContainerProbe(Inventory inventory) {
        super(ChestMenu.threeRows(0, inventory), inventory, Component.literal("Container test"));
        var apple = new ItemStack(Items.APPLE);
        var box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(apple)));
        menu.getSlot(0).set(box);
        menu.getSlot(1).set(apple);
    }

    @Override protected void slotClicked(Slot slot, int index, int button, ContainerInput input) {
        if (slot != menu.getSlot(0) || input != ContainerInput.CLONE) throw new AssertionError("unexpected " + input);
        clones++;
    }

    static void check(Minecraft mc) {
        var parent = mc.gui.screen();
        var screen = new ContainerProbe(mc.player.getInventory());
        var abilities = mc.player.getAbilities();
        boolean creative = abilities.instabuild;
        var preview = Modules.get().get(BetterTooltips.class);
        var highlight = Modules.get().get(ItemHighlight.class);
        try {
            mc.gui.setScreen(screen);
            screen.checkPreview(preview);
            screen.checkHighlight(highlight);
        } finally {
            abilities.instabuild = creative;
            screen.menu.setCarried(ItemStack.EMPTY);
            mc.gui.setScreen(parent);
            preview.setEnabled(false);
            preview.settings.reset();
            highlight.setEnabled(false);
            highlight.settings.reset();
        }
        MeteorClient.LOG.info("MCL TEST container input, creative pick and slot highlight passed");
    }

    private void checkPreview(BetterTooltips preview) {
        var abilities = minecraft.player.getAbilities();
        abilities.instabuild = false;
        hoveredSlot = menu.getSlot(0);
        var click = new MouseButtonEvent(leftPos + hoveredSlot.x + 8, topPos + hoveredSlot.y + 8,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_MIDDLE, 0));
        mouseClicked(click, false);
        if (minecraft.gui.screen() != this) throw new AssertionError("disabled click");
        preview.setEnabled(true);
        abilities.instabuild = true;
        mouseClicked(click, false);
        if (minecraft.gui.screen() != this || clones != 1) throw new AssertionError("creative pick");
        abilities.instabuild = false;
        menu.setCarried(new ItemStack(Items.STONE));
        mouseClicked(click, false);
        if (minecraft.gui.screen() != this || !menu.getCarried().is(Items.STONE)) throw new AssertionError("carried stack");
        menu.setCarried(ItemStack.EMPTY);
        checkReturn(mouseClicked(click, false));
        hoveredSlot = menu.getSlot(0);
        preview.settings.get("open-contents-key", Keybind.class).set(Keybind.fromKey(InputConstants.KEY_F8));
        mouseClicked(click, false);
        if (minecraft.gui.screen() != this) throw new AssertionError("stale mouse binding");
        checkReturn(keyPressed(new KeyEvent(InputConstants.KEY_F8, SDLKeycode.SDLK_F8, 0)));
    }

    private void checkReturn(boolean handled) {
        if (!handled || !(minecraft.gui.screen() instanceof PeekContainerScreen screen)) throw new AssertionError("peek");
        screen.onClose();
        if (minecraft.gui.screen() != this || !menu.getSlot(0).getItem().is(Items.SHULKER_BOX))
            throw new AssertionError("restore original container");
    }

    private void checkHighlight(ItemHighlight highlight) {
        ((ItemListSetting) highlight.settings.get("items")).set(List.of(Items.APPLE));
        var color = new SettingColor(30, 110, 190, 123);
        highlight.settings.get("color", SettingColor.class).set(color);
        var selected = menu.getSlot(1);
        var other = menu.getSlot(0);
        var graphics = new GuiGraphicsExtractor(minecraft, new GuiRenderState(), 0, 0) {
            int hits;
            @Override public void fill(int x, int y, int x2, int y2, int argb) {
                if (argb == color.getPacked()) {
                    if (x != selected.x || y != selected.y || x2 != x + 16 || y2 != y + 16)
                        throw new AssertionError("highlight bounds");
                    hits++;
                }
                super.fill(x, y, x2, y2, argb);
            }
        };
        highlight.setEnabled(true);
        if (highlight.getColor(selected.getItem()) != color.getPacked() || highlight.getColor(other.getItem()) != -1)
            throw new AssertionError("highlight selection");
        extractSlot(graphics, selected, 0, 0);
        extractSlot(graphics, other, 0, 0);
        if (graphics.hits != 1) throw new AssertionError("selected slot fill count");
        highlight.setEnabled(false);
        extractSlot(graphics, selected, 0, 0);
        if (graphics.hits != 1 || highlight.getColor(selected.getItem()) != -1)
            throw new AssertionError("disabled slot highlight");
    }
}
