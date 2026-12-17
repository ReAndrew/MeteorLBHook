package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.CanWalkOnFluidEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LivingEntity.class, priority = 900)
abstract class LivingEntityMixin {
    @Unique private boolean meteorCompatCheckingFluid;

    @ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
    private boolean meteorCompatFluid(boolean original, FluidState fluid) {
        var mc = Minecraft.getInstance();
        if ((Object) this != mc.player || !mc.isSameThread() || meteorCompatCheckingFluid
                || !MeteorClient.EVENT_BUS.isListening(CanWalkOnFluidEvent.class)) return original;
        // An add-on querying the player's pose can reach this method again during dispatch.
        meteorCompatCheckingFluid = true;
        try {
            var event = CanWalkOnFluidEvent.get(fluid);
            event.walkOnFluid = original;
            return MeteorClient.EVENT_BUS.post(event).walkOnFluid;
        } finally {
            meteorCompatCheckingFluid = false;
        }
    }
}
