package meteordevelopment.meteorcompat.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements KeyMappingAccessor {
    @Shadow protected InputConstants.Key key;
    @Shadow private int clickCount;

    @Shadow protected abstract void release();

    @Override
    public InputConstants.Key meteor$getKey() {
        return key;
    }

    @Override
    public int meteor$getClickCount() {
        return clickCount;
    }

    @Override
    public void meteor$setClickCount(int count) {
        clickCount = count;
    }

    @Override
    public void meteor$invokeRelease() {
        release();
    }
}
