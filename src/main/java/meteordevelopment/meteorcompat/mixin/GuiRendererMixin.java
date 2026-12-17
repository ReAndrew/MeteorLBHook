package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.renderer.GuiMeshPass;
import meteordevelopment.meteorcompat.BugNotifier;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Inject(method = "render", at = @At("RETURN"))
    private void meteorCompatDrawMeshes(CallbackInfo ci) {
        try { GuiMeshPass.flush(); }
        catch (Exception | LinkageError error) { BugNotifier.lb("GUI mesh pass", error); }
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void meteorCompatReleaseMeshes(CallbackInfo ci) {
        try { GuiMeshPass.close(); }
        catch (Exception | LinkageError error) { BugNotifier.lb("GUI mesh cleanup", error); }
    }
}
