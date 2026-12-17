package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.mixin.MultiPlayerGameModeAccessor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface GameModeAccessor extends MultiPlayerGameModeAccessor {
    @Override @Accessor("destroyProgress") float meteor$getBreakingProgress();
    @Override @Accessor("destroyBlockPos") BlockPos meteor$getCurrentBreakingBlockPos();
}
