package meteordevelopment.meteorclient.mixin;

import net.minecraft.core.BlockPos;

public interface MultiPlayerGameModeAccessor {
    float meteor$getBreakingProgress();
    BlockPos meteor$getCurrentBreakingBlockPos();
}
