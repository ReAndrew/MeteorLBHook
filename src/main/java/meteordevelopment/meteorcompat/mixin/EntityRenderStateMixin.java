package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.mixininterface.IEntityRenderState;
import net.ccbluex.liquidbounce.interfaces.EntityRenderStateAddition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements IEntityRenderState {
    @Override public Entity meteor$getEntity() {
        return ((EntityRenderStateAddition) (Object) this).liquid_bounce$getEntity();
    }

    @Override public void meteor$setEntity(Entity entity) {
        ((EntityRenderStateAddition) (Object) this).liquid_bounce$setEntity(entity);
    }
}
