package meteordevelopment.meteorcompat.mixin;

import net.ccbluex.discordipc.DiscordIpcClient;
import net.ccbluex.liquidbounce.features.global.GlobalSettingsRichPresence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GlobalSettingsRichPresence.class, remap = false)
public interface RichPresenceAccessor {
    @Accessor("ipcClient")
    static DiscordIpcClient meteorCompatClient() { throw new AssertionError(); }
}
