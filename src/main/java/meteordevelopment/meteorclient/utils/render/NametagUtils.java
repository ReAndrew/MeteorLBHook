package meteordevelopment.meteorclient.utils.render;

import net.ccbluex.liquidbounce.utils.render.WorldToScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector3d;

/**
 * Projects world positions to GUI coordinates through LiquidBounce's {@link WorldToScreen}.
 * {@code TextRenderer} reads {@link #active}, {@link #originX} and {@link #originY} to draw
 * text around the projected point.
 */
public class NametagUtils {
    public static double scale;
    public static boolean active;
    public static double originX, originY;

    private NametagUtils() {}

    public static void onRender(Matrix4fc modelView) {}

    public static boolean to2D(Vector3d pos, double scale) {
        return to2D(pos, scale, true);
    }

    public static boolean to2D(Vector3d pos, double scale, boolean distanceScaling) {
        return to2D(pos, scale, distanceScaling, false);
    }

    public static boolean to2D(Vector3d pos, double scale, boolean distanceScaling, boolean allowBehind) {
        Minecraft mc = Minecraft.getInstance();
        var screen = WorldToScreen.calculateScreenPos(new Vec3(pos.x, pos.y, pos.z), mc.gameRenderer.mainCamera().position());
        if (screen == null) return false;

        double s = scale;
        if (distanceScaling) {
            double dist = mc.gameRenderer.mainCamera().position().distanceTo(new Vec3(pos.x, pos.y, pos.z));
            if (dist > 8) s *= Math.max(0.3, 8 / dist);
        }
        NametagUtils.scale = s;
        originX = screen.x();
        originY = screen.y();

        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        return originX > -50 && originX < w + 50 && originY > -50 && originY < h + 50;
    }

    public static void begin(Vector3d pos) {
        active = true;
    }

    public static void begin(Vector3d pos, GuiGraphicsExtractor graphics) {
        active = true;
    }

    public static void end() {
        active = false;
    }

    public static void end(GuiGraphicsExtractor graphics) {
        active = false;
    }
}
