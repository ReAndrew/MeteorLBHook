package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.DropItemsEvent;
import meteordevelopment.meteorclient.events.entity.player.BreakBlockEvent;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.entity.player.InteractEntityEvent;
import meteordevelopment.meteorclient.events.entity.player.InteractItemEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hooks requiring the original hit result, pre-action cancellation or a specific return value. */
@Mixin(value = MultiPlayerGameMode.class, priority = 900)
abstract class GameModeMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void meteorCompatUseBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                      CallbackInfoReturnable<InteractionResult> result) {
        var used = player.getMainHandItem().isEmpty() ? InteractionHand.OFF_HAND : hand;
        if (MeteorClient.EVENT_BUS.post(InteractBlockEvent.get(used, hit)).isCancelled())
            result.setReturnValue(InteractionResult.FAIL);
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void meteorCompatInteract(Player player, Entity entity, EntityHitResult hit, InteractionHand hand,
                                      CallbackInfoReturnable<InteractionResult> result) {
        if (MeteorClient.EVENT_BUS.post(InteractEntityEvent.get(entity, hand)).isCancelled())
            result.setReturnValue(InteractionResult.FAIL);
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void meteorCompatUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> result) {
        // LB's PlayerInteractItemEvent only returns PASS on cancellation. Meteor can also return FAIL or SUCCESS.
        var override = MeteorClient.EVENT_BUS.post(InteractItemEvent.get(hand)).toReturn;
        if (override != null) result.setReturnValue(override);
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void meteorCompatBreak(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (MeteorClient.EVENT_BUS.post(BreakBlockEvent.get(pos)).isCancelled()) result.setReturnValue(false);
    }

    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void meteorCompatDrop(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (MeteorClient.EVENT_BUS.post(DropItemsEvent.get(player.getMainHandItem())).isCancelled()) ci.cancel();
    }

    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true)
    private void meteorCompatDropCreative(ItemStack stack, CallbackInfo ci) {
        if (MeteorClient.EVENT_BUS.post(DropItemsEvent.get(stack)).isCancelled()) ci.cancel();
    }
}
