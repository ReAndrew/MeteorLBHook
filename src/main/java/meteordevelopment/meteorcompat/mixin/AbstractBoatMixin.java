package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.BoatMoveEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Legacy Meteor fired this only at the move call inside the boat's tick. */
@Mixin(AbstractBoat.class)
abstract class AbstractBoatMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void meteorCompatBoatMove(CallbackInfo ci) {
        var boat = (AbstractBoat) (Object) this;
        if (boat.level() instanceof ClientLevel && Minecraft.getInstance().isSameThread()
                && MeteorClient.EVENT_BUS.isListening(BoatMoveEvent.class)) {
            MeteorClient.EVENT_BUS.post(BoatMoveEvent.get(boat));
        }
    }
}
