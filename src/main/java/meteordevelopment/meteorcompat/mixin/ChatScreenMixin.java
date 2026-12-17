package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import meteordevelopment.meteorcompat.ChatBridge;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
    @WrapMethod(method = "handleChatInput")
    private void meteorCompatScope(String text, boolean history, Operation<Void> original) {
        ChatBridge.input(text, () -> original.call(text, history));
    }

    @ModifyArg(method = "handleChatInput", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/ChatScreen;normalizeChatMessage(Ljava/lang/String;)Ljava/lang/String;"))
    private String meteorCompatMessage(String text) { return ChatBridge.text(text); }
}
