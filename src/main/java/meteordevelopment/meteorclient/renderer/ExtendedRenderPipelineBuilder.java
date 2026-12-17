package meteordevelopment.meteorclient.renderer;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;

/** Construct standard Minecraft pipelines. Line width and smoothing are handled by the GUI renderer. */
public class ExtendedRenderPipelineBuilder extends RenderPipeline.Builder {
    public ExtendedRenderPipelineBuilder(RenderPipeline.Snippet... snippets) {
        for (var snippet : snippets) withSnippet(snippet);
    }

    public ExtendedRenderPipelineBuilder withLineSmooth() { return this; }
}
