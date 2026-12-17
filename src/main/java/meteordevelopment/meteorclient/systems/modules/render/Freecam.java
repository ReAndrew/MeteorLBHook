package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorcompat.StandIns;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleFreeCam;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleFreeCam.PositionState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** The active camera and interpolation data come from LiquidBounce. */
public class Freecam extends Module {
    private final Setting<Boolean> rotate = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("rotate").description("Look at the camera target.").defaultValue(false).build());
    public final Vector3d pos = new Vector3d(), prevPos = new Vector3d();
    public float yaw, pitch, lastYaw, lastPitch;

    public Freecam() { super(StandIns.CATEGORY, "freecam", "LiquidBounce FreeCam"); }

    // Only standalone instances activated by an add-on subscribe to Orbit. The native
    // proxy uses LB's own LookAt handler and must not issue a second rotation.
    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!rotate.get() || ModuleFreeCam.INSTANCE.getEnabled() || mc.player == null) return;
        var hit = mc.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) return;
        var target = hit.getLocation();
        Rotations.rotate(Rotations.getYaw(target), Rotations.getPitch(target), 0, null);
    }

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
