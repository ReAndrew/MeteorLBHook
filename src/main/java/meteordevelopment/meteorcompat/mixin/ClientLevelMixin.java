package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.EntityAddedEvent;
import meteordevelopment.meteorclient.events.entity.EntityRemovedEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "addEntity", at = @At("RETURN"))
    private void meteorCompatAdded(Entity entity, CallbackInfo ci) {
        if (((ClientLevel)(Object)this).getEntity(entity.getId()) == entity)
            MeteorClient.EVENT_BUS.post(EntityAddedEvent.get(entity));
    }

    @Inject(method = "removeEntity", at = @At("HEAD"))
    private void meteorCompatRemoved(int id, Entity.RemovalReason reason, CallbackInfo ci) {
        Entity entity = ((ClientLevel)(Object)this).getEntity(id);
        if (entity != null) MeteorClient.EVENT_BUS.post(EntityRemovedEvent.get(entity));
    }
}
