package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.PlaySoundEvent;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
            at = @At("HEAD"), cancellable = true)
    private void meteorCompatPlay(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> result) {
        if (MeteorClient.EVENT_BUS.post(PlaySoundEvent.get(sound)).isCancelled())
            result.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
