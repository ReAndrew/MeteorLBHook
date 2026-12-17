package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.BetterTooltips;
import meteordevelopment.meteorclient.systems.modules.render.ItemHighlight;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractContainerScreen.class, priority = 900)
abstract class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow @Final protected AbstractContainerMenu menu;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void meteorCompatClick(MouseButtonEvent input, boolean twice, CallbackInfoReturnable<Boolean> result) {
        meteorCompatPeek(input, result);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void meteorCompatKey(KeyEvent input, CallbackInfoReturnable<Boolean> result) {
        meteorCompatPeek(input, result);
    }

    @Unique
    private void meteorCompatPeek(InputWithModifiers input, CallbackInfoReturnable<Boolean> result) {
        if (hoveredSlot == null || !hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        var preview = Modules.get().get(BetterTooltips.class);
        if (preview != null && preview.shouldOpenContents(input) && preview.openContent(hoveredSlot.getItem()))
            result.setReturnValue(true);
    }

    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void meteorCompatHighlight(GuiGraphicsExtractor graphics, Slot slot, int x, int y, CallbackInfo ci) {
        if (!slot.hasItem()) return;
        var highlight = Modules.get().get(ItemHighlight.class);
        if (highlight == null) return;
        int color = highlight.getColor(slot.getItem());
        if (color != -1) graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color);
    }
}
