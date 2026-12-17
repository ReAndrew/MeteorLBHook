package meteordevelopment.meteorclient.renderer.text;

import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draw in scaled Minecraft GUI coordinates, using the same metrics for measurement and rendering. */
public final class VanillaTextRenderer implements TextRenderer {
    public static final VanillaTextRenderer INSTANCE = new VanillaTextRenderer();
    public double scale = 1;
    public boolean scaleIndividually;

    private GuiGraphicsExtractor graphics;
    private boolean building;
    private double alpha = 1;

    private VanillaTextRenderer() {}

    private static Font font() {
        var mc = Minecraft.getInstance();
        return mc == null ? null : mc.font;
    }

    @Override public void setAlpha(double value) { alpha = Math.clamp(value, 0, 1); }

    @Override
    public void begin(GuiGraphicsExtractor graphics, double scale, boolean scaleOnly, boolean big) {
        this.graphics = graphics;
        this.scale = scale * (big ? 2 : 1);
        building = true;
    }

    @Override
    public double getWidth(String text, int length, boolean shadow) {
        var font = font();
        if (font == null || text == null || text.isEmpty() || length <= 0) return 0;
        var visible = length >= text.length() ? text : text.substring(0, length);
        return (font.width(visible) + (shadow ? 1 : 0)) * scale;
    }

    @Override
    public double getHeight(boolean shadow) {
        var font = font();
        return ((font == null ? 9 : font.lineHeight) + (shadow ? 1 : 0)) * scale;
    }

    @Override
    public double render(String text, double x, double y, Color color, boolean shadow) {
        double end = x + getWidth(text, shadow);
        var font = font();
        if (graphics == null || font == null || text.isEmpty() || alpha <= 0) return end;
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            if (NametagUtils.active) {
                pose.translate((float) NametagUtils.originX, (float) NametagUtils.originY);
                pose.scale((float) NametagUtils.scale);
            }
            pose.translate((float) x, (float) y);
            pose.scale((float) scale);
            int argb = (color.getPacked() & 0xffffff) | (int) Math.round(color.a * alpha) << 24;
            if (shadow) graphics.text(font, text, 0, 0, argb);
            else graphics.text(font, text, 0, 0, argb, false);
        } finally {
            pose.popMatrix();
        }
        return end;
    }

    @Override public boolean isBuilding() { return building; }

    @Override
    public void end() {
        building = false;
        scale = 1;
        graphics = null;
    }
}
