package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.FinishUsingItemEvent;
import meteordevelopment.meteorclient.events.entity.player.StoppedUsingItemEvent;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = ItemStack.class, priority = 900)
abstract class ItemStackMixin {
    // The stack is the common entry point for ordinary items and bundles.
    @ModifyReturnValue(method = "getTooltipImage", at = @At("RETURN"))
    private Optional<TooltipComponent> meteorCompatTooltip(Optional<TooltipComponent> original) {
        var image = MeteorClient.EVENT_BUS.post(TooltipDataEvent.get((ItemStack) (Object) this)).tooltipData;
        return image == null ? original : Optional.of(image);
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void meteorCompatFinish(Level level, LivingEntity user, CallbackInfoReturnable<ItemStack> result) {
        if (level.isClientSide() && user == Minecraft.getInstance().player)
            MeteorClient.EVENT_BUS.post(FinishUsingItemEvent.get((ItemStack) (Object) this));
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"))
    private void meteorCompatRelease(Level level, LivingEntity user, int remaining, CallbackInfo ci) {
        if (level.isClientSide() && user == Minecraft.getInstance().player)
            MeteorClient.EVENT_BUS.post(StoppedUsingItemEvent.get((ItemStack) (Object) this));
    }
}
