package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.Utils;
import net.ccbluex.liquidbounce.event.EventListener;
import net.ccbluex.liquidbounce.utils.aiming.RotationManager;
import meteordevelopment.meteorclient.utils.entity.Target;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class Rotations {
    public static float serverYaw;
    public static float serverPitch;
    public static int rotationTimer;
    public static boolean rotating;

    // Older add-ons target this nested class. Keep the ABI and let LB own packet timing.
    private static class Rotation {
        public double yaw, pitch;
        public int priority;
        public boolean clientSide;
        public Runnable callback;

        public void set(double yaw, double pitch, int priority, boolean clientSide, Runnable callback) {
            this.yaw = yaw;
            this.pitch = pitch;
            this.priority = priority;
            this.clientSide = clientSide;
            this.callback = callback;
        }

        public void sendPacket() {
            Runnable action = callback;
            callback = null;
            rotate(yaw, pitch, priority, clientSide, action);
        }

        public void runCallback() {
            Runnable action = callback;
            callback = null;
            if (action != null) action.run();
        }
    }

    public static void init() { rotationTimer = 0; rotating = false; }

    public static void syncFromLB() {
        if (MeteorClient.mc.player == null) { init(); return; }
        var manager = RotationManager.INSTANCE;
        var rotation = manager.getServerRotation();
        serverYaw = rotation.yaw();
        serverPitch = rotation.pitch();
        rotating = manager.getActiveRotationTarget() != null;
        if (rotating) rotationTimer = 0;
        else if (rotationTimer < Integer.MAX_VALUE) rotationTimer++;
    }

    // Meteor requests carry no module identity. Do not attribute them to an unrelated active module.
    private static final EventListener OWNER = new EventListener() {
        @Override public boolean getRunning() { return Utils.canUpdate(); }
        @Override public String getDebugName() { return "MCL Rotations"; }
    };

    public static void rotate(double yaw, double pitch, int priority, boolean clientSide, Runnable callback) {
        if (!Utils.canUpdate()) {
            if (callback != null) callback.run();
            return;
        }
        var action = callback == null ? null
                : new net.ccbluex.liquidbounce.utils.client.RestrictedSingleUseAction(() -> true, callback);
        var target = new net.ccbluex.liquidbounce.utils.aiming.RotationTarget(
                new net.ccbluex.liquidbounce.utils.aiming.data.Rotation((float) yaw, (float) pitch),
                null, java.util.List.of(), 1, 1f, false,
                clientSide ? net.ccbluex.liquidbounce.utils.aiming.features.MovementCorrection.CHANGE_LOOK
                        : net.ccbluex.liquidbounce.utils.aiming.features.MovementCorrection.SILENT,
                action);
        RotationManager.INSTANCE.setRotationTarget(target, priority, OWNER);
    }

    public static void rotate(double yaw, double pitch, int priority, Runnable callback) {
        rotate(yaw, pitch, priority, false, callback);
    }

    public static void rotate(double yaw, double pitch, Runnable callback) { rotate(yaw, pitch, 0, callback); }

    public static void rotate(double yaw, double pitch, int priority) { rotate(yaw, pitch, priority, null); }

    public static void rotate(double yaw, double pitch) { rotate(yaw, pitch, 0, null); }

    private static double yawTo(double x, double z) {
        var p = MeteorClient.mc.player;
        return p.getYRot() + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(z - p.getZ(), x - p.getX())) - 90f - p.getYRot());
    }

    private static double pitchTo(double x, double y, double z) {
        var p = MeteorClient.mc.player;
        double dx = x - p.getX(), dy = y - p.getEyeY(), dz = z - p.getZ();
        double xz = Math.sqrt(dx * dx + dz * dz);
        return p.getXRot() + Mth.wrapDegrees((float) -Math.toDegrees(Math.atan2(dy, xz)) - p.getXRot());
    }

    public static double getYaw(Entity entity) { return yawTo(entity.getX(), entity.getZ()); }

    public static double getYaw(Vec3 pos) { return yawTo(pos.x, pos.z); }

    public static double getYaw(BlockPos pos) { return yawTo(pos.getX() + 0.5, pos.getZ() + 0.5); }

    public static double getPitch(Vec3 pos) { return pitchTo(pos.x, pos.y, pos.z); }

    public static double getPitch(BlockPos pos) { return pitchTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5); }

    public static double getPitch(Entity entity, Target target) {
        double y = switch (target) {
            case Head -> entity.getEyeY();
            case Body -> entity.getY() + entity.getBbHeight() / 2;
            case Feet -> entity.getY();
        };
        return pitchTo(entity.getX(), y, entity.getZ());
    }

    public static double getPitch(Entity entity) { return getPitch(entity, Target.Body); }

    public static void setCamRotation(double yaw, double pitch) {
        var player = MeteorClient.mc.player;
        if (player == null) return;
        player.setYRot((float) yaw);
        player.setXRot(Mth.clamp((float) pitch, -90f, 90f));
    }
}
