package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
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

    public static void init() {}

    /**
     * Hands the request to LiquidBounce's RotationManager on behalf of the first active Meteor module
     * (Meteor code does not name an owner). Without an active module the callback just runs.
     */
    public static void rotate(double yaw, double pitch, int priority, boolean clientSide, Runnable callback) {
        serverYaw = (float) yaw;
        serverPitch = (float) pitch;
        net.ccbluex.liquidbounce.features.module.ClientModule provider = null;
        for (var m : Modules.get().getActive()) { provider = m; break; }
        if (provider == null) {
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
        net.ccbluex.liquidbounce.utils.aiming.RotationManager.INSTANCE.setRotationTarget(target, priority, provider);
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

    public static void setCamRotation(double yaw, double pitch) {}
}
