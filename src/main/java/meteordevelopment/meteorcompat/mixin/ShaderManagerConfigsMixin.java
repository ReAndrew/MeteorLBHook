package meteordevelopment.meteorcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import meteordevelopment.meteorcompat.BugNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Meteor pipelines use literal resource paths. Let Minecraft compile and own the result. */
@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$Configs")
abstract class ShaderManagerConfigsMixin {
    @ModifyReturnValue(method = "getShader", at = @At("RETURN"))
    private String meteorCompatShader(String original, Identifier id, ShaderType type) {
        if (original != null || !MeteorRenderPipelines.usesShader(id, type)) return original;
        var resource = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) return null;
        try (var stream = resource.get().open()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            BugNotifier.report("Shader " + id, error);
            return null;
        }
    }
}
