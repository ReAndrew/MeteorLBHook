package meteordevelopment.meteorclient.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import java.util.Map;

/** The key table belongs to Minecraft. Instance methods are supplied by KeyMappingMixin. */
public interface KeyMappingAccessor {
    static Map<String, KeyMapping> getKeysById() { return KeyMapping.ALL; }
    InputConstants.Key meteor$getKey();
    int meteor$getClickCount();
    void meteor$setClickCount(int count);
    void meteor$invokeRelease();
}
