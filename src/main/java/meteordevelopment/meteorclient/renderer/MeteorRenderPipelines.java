package meteordevelopment.meteorclient.renderer;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.concurrent.CopyOnWriteArrayList;

/** MeshBuilder expands lines into quads and stores glyph coverage in the texture alpha channel. */
public final class MeteorRenderPipelines {
    private MeteorRenderPipelines() {}

    public static final RenderPipeline UI_COLORED = RenderPipelines.GUI;
    public static final RenderPipeline UI_COLORED_LINES = RenderPipelines.GUI;
    public static final RenderPipeline UI_TEXTURED = RenderPipelines.GUI_TEXTURED;
    public static final RenderPipeline UI_TEXT = RenderPipelines.GUI_TEXTURED;

    private static final CopyOnWriteArrayList<RenderPipeline> PIPELINES = new CopyOnWriteArrayList<>();

    // Hontun looks this up with getDeclaredMethod during class initialization, before a
    // render device or the current shader cache is guaranteed to exist.
    @SuppressWarnings("unused")
    private static RenderPipeline add(RenderPipeline pipeline) {
        PIPELINES.addIfAbsent(pipeline);
        return pipeline;
    }

    static boolean registered(RenderPipeline pipeline) { return PIPELINES.contains(pipeline); }

    public static boolean usesShader(Identifier id, ShaderType type) {
        for (var pipeline : PIPELINES) if (id.equals(pipeline.getShaders().get(type))) return true;
        return false;
    }

    public static void precompile(PipelineCache cache) {
        for (var pipeline : PIPELINES) cache.get(pipeline);
    }
}
