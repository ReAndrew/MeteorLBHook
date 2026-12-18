package meteordevelopment.meteorclient.systems.hud;

import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import meteordevelopment.meteorclient.renderer.text.Font;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * HUD renderer on top of vanilla GuiGraphicsExtractor. Draws only while {@link #graphics} is set
 * (by begin()); otherwise measuring methods work and drawing methods are no-ops.
 */
public class HudRenderer {
    public static final HudRenderer INSTANCE = new HudRenderer();
    public double delta;
    public GuiGraphicsExtractor graphics;
    private final Renderer2D shapes = new Renderer2D(false);
    private final Renderer2D textures = new Renderer2D(true);
    private final List<Runnable> postTasks = new ArrayList<>();

    private static double sc(double scale) { return scale == -1 ? 1 : scale; }

    public void begin(GuiGraphicsExtractor graphics) {
        begin(graphics, meteordevelopment.meteorclient.utils.Utils.frameTime);
    }

    public void begin(GuiGraphicsExtractor graphics, double delta) {
        this.graphics = graphics;
        this.delta = delta;
    }

    public void end() {
        try {
            for (var task : List.copyOf(postTasks)) {
                try { task.run(); }
                catch (RuntimeException | LinkageError error) {
                    meteordevelopment.meteorcompat.BugNotifier.report("HUD / post", error);
                }
            }
        } finally {
            postTasks.clear();
            graphics = null;
        }
    }

    public void post(Runnable r) { postTasks.add(r); }

    public void addQuad(double x, double y, double width, double height) { quad(x, y, width, height, Color.WHITE); }

    public void addQuad(double x, double y, double width, double height, Color color) { quad(x, y, width, height, color); }

    public void addLine(double x1, double y1, double x2, double y2, Color color) { line(x1, y1, x2, y2, color); }

    public double textWidth(String text) { return textWidth(text, false, -1); }
    public double textWidth(String text, double scale) { return textWidth(text, false, scale); }

    public double textWidth(String t, boolean shadow) { return textWidth(t, shadow, -1); }

    public double textWidth(String t, boolean shadow, double scale) {
        if (t == null || t.isEmpty()) return 0;
        return (MeteorClient.mc.font.width(t) + (shadow ? 1 : 0)) * sc(scale);
    }

    public double textHeight(String text) { return textHeight(false, -1); }

    public double textHeight() { return textHeight(false, -1); }

    public double textHeight(boolean shadow) { return textHeight(shadow, -1); }

    public double textHeight(boolean shadow, double scale) {
        return (MeteorClient.mc.font.lineHeight + (shadow ? 1 : 0)) * sc(scale);
    }

    public void text(String text, double x, double y) { text(text, x, y, Color.WHITE); }

    public void text(String text, double x, double y, Color color) { text(text, x, y, color, false, -1); }

    public double text(String text, double x, double y, Color color, boolean shadow) {
        return text(text, x, y, color, shadow, -1);
    }

    public double text(String t, double x, double y, Color c, boolean shadow, double scale) {
        if (t == null || t.isEmpty()) return x;
        double s = sc(scale);
        if (graphics != null) {
            var m = graphics.pose();
            m.pushMatrix();
            try {
                m.translate((float) x, (float) y);
                m.scale((float) s, (float) s);
                graphics.text(MeteorClient.mc.font, t, 0, 0, c.getPacked(), shadow);
            } finally { m.popMatrix(); }
        }
        return x + textWidth(t, shadow, s);
    }

    public void quad(double x, double y, double w, double h, Color c) {
        if (graphics == null || c == null || c.a == 0) return;
        graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), c.getPacked());
    }

    public void quad(double x, double y, double width, double height,
                     Color topLeft, Color topRight, Color bottomRight, Color bottomLeft) {
        if (graphics == null) return;
        shapes.begin();
        shapes.quad(x, y, width, height, topLeft, topRight, bottomRight, bottomLeft);
        shapes.render();
    }

    public void line(double x1, double y1, double x2, double y2, Color c) {
        if (graphics == null || c == null || c.a == 0) return;
        if (x1 == x2 || y1 == y2) {
            quad(Math.min(x1, x2), Math.min(y1, y2), Math.max(1, Math.abs(x2 - x1)), Math.max(1, Math.abs(y2 - y1)), c);
        } else {
            shapes.begin();
            shapes.line(x1, y1, x2, y2, c);
            shapes.render();
        }
    }

    public void triangle(double x1, double y1, double x2, double y2, double x3, double y3, Color color) {
        if (graphics == null) return;
        shapes.begin();
        shapes.triangle(x1, y1, x2, y2, x3, y3, color);
        shapes.render();
    }

    public void texture(net.minecraft.resources.Identifier id, double x, double y, double w, double h, Color color) {
        if (graphics == null) return;
        var image = MeteorClient.mc.getTextureManager().getTexture(id);
        textures.begin();
        textures.texQuad(x, y, w, h, color);
        textures.render(image.getTextureView(), image.getSampler());
    }

    public void item(ItemStack s, int x, int y, float scale, boolean overlay) { item(s, x, y, scale, overlay, null); }

    public void item(ItemStack s, int x, int y, float scale, boolean overlay, String countOverride) {
        if (graphics == null || s == null) return;
        meteordevelopment.meteorclient.utils.render.RenderUtils.drawItem(graphics, s, x, y, scale, overlay, countOverride, false);
    }

    // Meteor Client (GPL-3.0), retained for add-ons targeting the nested font cache.
    private static class FontHolder {
        public final Font font;
        public boolean visited;

        private MeshBuilder mesh;

        public FontHolder(Font font) {
            this.font = font;
        }

        public MeshBuilder getMesh() {
            if (mesh == null) mesh = new MeshBuilder(MeteorRenderPipelines.UI_TEXT);
            if (!mesh.isBuilding()) mesh.begin();
            return mesh;
        }

        public void destroy() {
            font.texture.close();
        }
    }
}
