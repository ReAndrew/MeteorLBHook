package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorcompat.PresenceBridge;
import net.ccbluex.discordipc.DiscordActivity;
import net.ccbluex.discordipc.DiscordIpcClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = DiscordIpcClient.class, remap = false)
abstract class DiscordActivityMixin {
    @ModifyVariable(method = "sendActivity(Lnet/ccbluex/discordipc/DiscordActivity;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private DiscordActivity meteorCompatText(DiscordActivity original) {
        return PresenceBridge.decorate((DiscordIpcClient) (Object) this, original);
    }
}
