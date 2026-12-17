package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleFreeCam.PositionState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** The active camera and interpolation data come from LiquidBounce. */
public class Freecam extends Module {
    public final Vector3d pos = new Vector3d(), prevPos = new Vector3d();
    public float yaw, pitch, lastYaw, lastPitch;

    public Freecam() { super(StandIns.CATEGORY, "freecam", "LiquidBounce FreeCam"); }

    @Override public void refreshProxy() {
        var current = position(1);
        var previous = position(0);
        pos.set(current.x, current.y, current.z);
        prevPos.set(previous.x, previous.y, previous.z);
        yaw = (float)getYaw(1);
        pitch = (float)getPitch(1);
        lastYaw = (float)getYaw(0);
        lastPitch = (float)getPitch(0);
    }

    private Vec3 position(float delta) {
        if (PositionState.INSTANCE.getAvailable()) return PositionState.INSTANCE.interpolate(delta);
        return mc.gameRenderer == null ? Vec3.ZERO : mc.gameRenderer.mainCamera().position();
    }
    public double getX(float delta) { return position(delta).x; }
    public double getY(float delta) { return position(delta).y; }
    public double getZ(float delta) { return position(delta).z; }
    public double getYaw(float delta) {
        if (PositionState.INSTANCE.getAvailable()) return PositionState.INSTANCE.interpolateRot(delta).yRot();
        return mc.gameRenderer == null ? 0 : mc.gameRenderer.mainCamera().yRot();
    }
    public double getPitch(float delta) {
        if (PositionState.INSTANCE.getAvailable()) return PositionState.INSTANCE.interpolateRot(delta).xRot();
        return mc.gameRenderer == null ? 0 : mc.gameRenderer.mainCamera().xRot();
    }
    public void changeLookDirection(double x, double y) {
        if (PositionState.INSTANCE.getAvailable()) PositionState.INSTANCE.rotation(x, y);
    }
    public boolean renderHands() { return !isActive(); }
    public boolean staySneaking() { return mc.player != null && mc.player.isShiftKeyDown(); }
}
