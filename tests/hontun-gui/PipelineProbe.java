package test.hontungui;

import cz.honzasik.hontun.gui.render.rounded.modern.HontunRenderPipelines;
import meteordevelopment.meteorclient.renderer.MeteorVertexFormats;

/** Trigger the actual reflective registration from Hontun before opening any screen. */
public final class PipelineProbe {
    public static void main(String[] args) {
        var rounded = HontunRenderPipelines.ROUNDED_UI;
        if (rounded == null || !"hontun:pipeline/rounded_ui".equals(rounded.getLocation().toString())
                || rounded.getVertexFormatBinding(0) != MeteorVertexFormats.POS2_TEXTURE_COLOR)
            throw new AssertionError("Unexpected rounded UI pipeline " + rounded);
        System.out.println("MCL TEST Hontun ROUNDED_UI initialization passed: " + rounded.getLocation());
    }
}
