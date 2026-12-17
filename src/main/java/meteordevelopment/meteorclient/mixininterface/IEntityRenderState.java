package meteordevelopment.meteorclient.mixininterface;

import net.minecraft.world.entity.Entity;

public interface IEntityRenderState {
    Entity meteor$getEntity();
    void meteor$setEntity(Entity entity);
}
