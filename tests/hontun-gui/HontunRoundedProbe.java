package test.hontungui;

import cz.honzasik.hontun.gui.api.render.RoundedRect;
import cz.honzasik.hontun.gui.render.rounded.modern.HontunRenderPipelines;
import cz.honzasik.hontun.gui.render.rounded.modern.RoundedRendererModern;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.MeteorVertexFormats;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.utils.render.color.Color;

/** Called once per captured overlay frame. The original Hontun renderer supplies the mesh and UBO. */
public final class HontunRoundedProbe {
    private static final RoundedRendererModern renderer = new RoundedRendererModern();
    private static final Color fill = new Color(255, 102, 51);
    private static final Color blue = new Color(53, 196, 255);
    private static int frames;

    public static void draw(Render2DEvent event) {
        if (event.graphics != Renderer2D.graphics) throw new AssertionError("Expected an active GUI pass");
        if (frames == 0) {
            var pipeline = HontunRenderPipelines.ROUNDED_UI;
            if (!pipeline.getLocation().toString().equals("hontun:pipeline/rounded_ui")
                    || pipeline.getVertexFormatBinding(0) != MeteorVertexFormats.POS2_TEXTURE_COLOR)
                throw new AssertionError("Hontun rounded UI pipeline");
        }
        // The original MinecraftRenderFrameMixin already flips the shared UBO after each frame.
        int x = event.screenWidth / 2 - 22, y = 24;
        event.graphics.fill(x - 2, y - 2, x + 46, y + 26, 0xff121212);
        renderer.render(RoundedRect.get().pos(x, y).size(44, 24).radius(9).color(fill));
        // Reuse Hontun's mesh immediately with a different UBO, a transform and a narrow clip.
        int left = x - 34;
        event.graphics.fill(left, y, left + 24, y + 24, 0xff121212);
        event.graphics.enableScissor(left + 6, y, left + 18, y + 24);
        var pose = event.graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(left, y);
            renderer.render(RoundedRect.get().pos(0, 0).size(24, 24).radius(5).color(blue));
        } finally {
            pose.popMatrix();
            event.graphics.disableScissor();
        }
        if (++frames == 2) MeteorClient.LOG.info("MCL TEST Hontun rounded rectangle submitted");
    }
}
