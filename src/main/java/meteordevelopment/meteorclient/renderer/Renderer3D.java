package meteordevelopment.meteorclient.renderer;

import meteordevelopment.meteorclient.utils.render.color.Color;
import net.ccbluex.liquidbounce.render.BoxVertexIterator;
import net.ccbluex.liquidbounce.render.RenderShortcutsKt;
import net.ccbluex.liquidbounce.render.WorldRenderEnvironment;
import net.ccbluex.liquidbounce.render.ClientRenderPipelines;
import net.ccbluex.liquidbounce.render.engine.type.Color4b;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Meteor's Renderer3D backed by LiquidBounce's world renderer. Coordinates are world-space;
 * the camera offset is applied here. One instance draws without depth test, the other with.
 */
public class Renderer3D {
    // Meteor's Dir bit flags.
    private static final int EAST = 1, WEST = 2, UP = 4, DOWN = 8, SOUTH = 16, NORTH = 32;

    public final MeshBuilder lines = new MeshBuilder(this);
    public final MeshBuilder triangles = new MeshBuilder(this);

    private final boolean depth;
    private WorldRenderEnvironment env;

    public Renderer3D() { this(false); }

    public Renderer3D(boolean depth) { this.depth = depth; }

    public void setEnvironment(WorldRenderEnvironment env) { this.env = env; }

    private static Color4b c(Color color) {
        return color == null ? Color4b.TRANSPARENT : new Color4b(color.a << 24 | color.r << 16 | color.g << 8 | color.b);
    }

    private static int sides(int excludeDir, boolean face) {
        List<Direction> keep = new ArrayList<>();
        if ((excludeDir & EAST) == 0) keep.add(Direction.EAST);
        if ((excludeDir & WEST) == 0) keep.add(Direction.WEST);
        if ((excludeDir & UP) == 0) keep.add(Direction.UP);
        if ((excludeDir & DOWN) == 0) keep.add(Direction.DOWN);
        if ((excludeDir & SOUTH) == 0) keep.add(Direction.SOUTH);
        if ((excludeDir & NORTH) == 0) keep.add(Direction.NORTH);
        return (face ? BoxVertexIterator.FACE : BoxVertexIterator.OUTLINE).sideMask(keep);
    }

    public void box(AABB box, Color sidesColor, Color lines, ShapeMode shapeMode, int excludeDir) {
        if (env == null) return;
        Color4b face = shapeMode.sides() ? c(sidesColor) : Color4b.TRANSPARENT;
        Color4b outline = shapeMode.lines() ? c(lines) : Color4b.TRANSPARENT;
        RenderShortcutsKt.withPositionRelativeToCamera(env, e ->
                RenderShortcutsKt.drawBox(e, box, face, outline, sides(excludeDir, true), sides(excludeDir, false), !depth));
    }

    public void box(BlockPos pos, Color sidesColor, Color lines, ShapeMode shapeMode, int excludeDir) {
        box(new AABB(pos), sidesColor, lines, shapeMode, excludeDir);
    }

    public void box(double x1, double y1, double z1, double x2, double y2, double z2,
                    Color sidesColor, Color lines, ShapeMode shapeMode, int excludeDir) {
        box(new AABB(x1, y1, z1, x2, y2, z2), sidesColor, lines, shapeMode, excludeDir);
    }

    public void line(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
        if (env == null) return;
        int argb = c(color).argb();
        RenderShortcutsKt.withPositionRelativeToCamera(env, e ->
                RenderShortcutsKt.drawLine(e, new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), argb));
    }

    public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                     double x3, double y3, double z3, double x4, double y4, double z4, Color color) {
        if (env == null) return;
        int argb = c(color).argb();
        var a = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) x1, (float) y1, (float) z1);
        var b = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) x2, (float) y2, (float) z2);
        var cc = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) x3, (float) y3, (float) z3);
        var d = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) x4, (float) y4, (float) z4);
        RenderShortcutsKt.withPositionRelativeToCamera(env, e -> {
            RenderShortcutsKt.drawTriangle(e, a, b, cc, argb, !depth);
            RenderShortcutsKt.drawTriangle(e, a, cc, d, argb, !depth);
        });
    }

    public void quadVertical(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
        quad(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, color);
    }

    public void quadHorizontal(double x1, double y, double z1, double x2, double z2, Color color) {
        quad(x1, y, z1, x1, y, z2, x2, y, z2, x2, y, z1, color);
    }

    public void side(double x1, double y1, double z1, double x2, double y2, double z2,
                     double x3, double y3, double z3, double x4, double y4, double z4,
                     Color fill, Color outline, ShapeMode mode) {
        if (mode.sides()) quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, fill);
        if (!mode.lines()) return;
        line(x1, y1, z1, x2, y2, z2, outline);
        line(x2, y2, z2, x3, y3, z3, outline);
        line(x3, y3, z3, x4, y4, z4, outline);
        line(x4, y4, z4, x1, y1, z1, outline);
    }

    public void sideVertical(double x1, double y1, double z1, double x2, double y2, double z2, Color sideColor, Color lineColor, ShapeMode mode) {
        side(x1, y1, z1, x1, y2, z1, x2, y2, z2, x2, y1, z2, sideColor, lineColor, mode);
    }

    public void sideHorizontal(double x1, double y, double z1, double x2, double z2, Color sideColor, Color lineColor, ShapeMode mode) {
        side(x1, y, z1, x1, y, z2, x2, y, z2, x2, y, z1, sideColor, lineColor, mode);
    }

    public void boxLines(double x1, double y1, double z1, double x2, double y2, double z2, Color color, int excludeDir) {
        box(x1, y1, z1, x2, y2, z2, null, color, ShapeMode.Lines, excludeDir);
    }

    void lineArgb(double x1, double y1, double z1, double x2, double y2, double z2, int argb) {
        if (env == null) return;
        RenderShortcutsKt.withPositionRelativeToCamera(env, e ->
                RenderShortcutsKt.drawLine(e, new Vec3(x1, y1, z1), new Vec3(x2, y2, z2), argb));
    }

    void triangleArgb(double[] a, double[] b, double[] c, int argb) {
        if (env == null) return;
        var va = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) a[0], (float) a[1], (float) a[2]);
        var vb = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) b[0], (float) b[1], (float) b[2]);
        var vc = new net.ccbluex.liquidbounce.render.engine.type.Vec3f((float) c[0], (float) c[1], (float) c[2]);
        RenderShortcutsKt.withPositionRelativeToCamera(env, e ->
                RenderShortcutsKt.drawTriangle(e, va, vb, vc, argb, !depth));
    }
}
