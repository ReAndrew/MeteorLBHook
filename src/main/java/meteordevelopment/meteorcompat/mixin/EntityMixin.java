package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.EntityMoveEvent;
import meteordevelopment.meteorclient.events.entity.player.JumpVelocityMultiplierEvent;
import meteordevelopment.meteorcompat.MutableVec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = Entity.class, priority = 900)
abstract class EntityMixin {
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 meteorCompatEntityMove(Vec3 original) {
        var entity = (Entity) (Object) this;
        if (!(entity.level() instanceof ClientLevel)) return original;
        var mc = Minecraft.getInstance();
        // The local player's movement is handled separately by LB's PlayerMoveEvent.
        if (entity == mc.player || !mc.isSameThread() || !MeteorClient.EVENT_BUS.isListening(EntityMoveEvent.class))
            return original;
        var movement = new MutableVec3(original);
        MeteorClient.EVENT_BUS.post(EntityMoveEvent.get(entity, movement));
        return movement.equals(original) ? original : new Vec3(movement.x, movement.y, movement.z);
    }

    @ModifyReturnValue(method = "getBlockJumpFactor", at = @At("RETURN"))
    private float meteorCompatJumpFactor(float original) {
        var mc = Minecraft.getInstance();
        if ((Object) this != mc.player || !mc.isSameThread()
                || !MeteorClient.EVENT_BUS.isListening(JumpVelocityMultiplierEvent.class)) return original;
        return original * MeteorClient.EVENT_BUS.post(JumpVelocityMultiplierEvent.get()).multiplier;
    }
}
