package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.Dimension;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class PlayerUtils {
    private static Minecraft mc() { return MeteorClient.mc; }

    private static Vec3 camera() { return mc().gameRenderer.mainCamera().position(); }

    public static Color getPlayerColor(Player entity, Color defaultColor) { return defaultColor; }

    public static Vec3 getHorizontalVelocity(double bps) {
        var p = mc().player;
        float yaw = p.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
        double velX = 0, velZ = 0;
        boolean a = false, b = false;
        var keys = p.input.keyPresses;
        if (keys.forward()) { velX += forward.x / 20 * bps; velZ += forward.z / 20 * bps; a = true; }
        if (keys.backward()) { velX -= forward.x / 20 * bps; velZ -= forward.z / 20 * bps; a = true; }
        if (keys.right()) { velX += right.x / 20 * bps; velZ += right.z / 20 * bps; b = true; }
        if (keys.left()) { velX -= right.x / 20 * bps; velZ -= right.z / 20 * bps; b = true; }
        if (a && b) {
            double diagonal = 1 / Math.sqrt(2);
            velX *= diagonal;
            velZ *= diagonal;
        }
        return new Vec3(velX, p.getDeltaMovement().y, velZ);
    }

    public static void centerPlayer() {
        var p = mc().player;
        double x = Mth.floor(p.getX()) + 0.5, z = Mth.floor(p.getZ()) + 0.5;
        p.setPos(x, p.getY(), z);
        p.connection.send(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY(), p.getZ(), p.onGround(), p.horizontalCollision));
    }

    public static boolean canSeeEntity(Entity entity) {
        var p = mc().player;
        Vec3 eye = p.getEyePosition();
        for (Vec3 target : new Vec3[]{entity.getEyePosition(), entity.position().add(0, entity.getBbHeight() / 2, 0)}) {
            var hit = mc().level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    public static float[] calculateAngle(Vec3 target) {
        Vec3 eye = mc().player.getEyePosition();
        double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
        double xz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, xz));
        return new float[]{yaw, pitch};
    }

    public static boolean shouldPause(boolean ifBreaking, boolean ifEating, boolean ifDrinking) {
        var mc = mc();
        if (ifBreaking && mc.gameMode != null && mc.gameMode.isDestroying()) return true;
        return (ifEating || ifDrinking) && mc.player != null && mc.player.isUsingItem();
    }

    public static boolean isMoving() {
        var keys = mc().player.input.keyPresses;
        return keys.forward() || keys.backward() || keys.left() || keys.right();
    }

    public static boolean isSprinting() { return mc().player.isSprinting() && isMoving(); }

    public static boolean isInHole(boolean doubles) {
        BlockPos pos = mc().player.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (mc().level.getBlockState(pos.relative(d)).getCollisionShape(mc().level, pos.relative(d)).isEmpty()) return false;
        }
        return true;
    }

    public static float possibleHealthReductions() { return possibleHealthReductions(true, true); }

    /** Simplified: damage prediction (crystals, beds, falls) is not ported. */
    public static float possibleHealthReductions(boolean entities, boolean fall) { return 0f; }

    public static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
        return Math.sqrt(squaredDistance(x1, y1, z1, x2, y2, z2));
    }

    public static double distanceTo(Entity entity) { return distanceTo(entity.getX(), entity.getY(), entity.getZ()); }

    public static double distanceTo(BlockPos blockPos) { return distanceTo(blockPos.getX(), blockPos.getY(), blockPos.getZ()); }

    public static double distanceTo(Vec3 vec3d) { return distanceTo(vec3d.x, vec3d.y, vec3d.z); }

    public static double distanceTo(double x, double y, double z) {
        return Math.sqrt(squaredDistanceTo(x, y, z));
    }

    public static double squaredDistanceTo(Entity entity) { return squaredDistanceTo(entity.getX(), entity.getY(), entity.getZ()); }

    public static double squaredDistanceTo(BlockPos blockPos) { return squaredDistanceTo(blockPos.getX(), blockPos.getY(), blockPos.getZ()); }

    public static double squaredDistanceTo(double x, double y, double z) {
        return squaredDistance(mc().player.getX(), mc().player.getY(), mc().player.getZ(), x, y, z);
    }

    public static double squaredDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2, dy = y1 - y2, dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean isWithin(Entity entity, double r) { return isWithin(entity.getX(), entity.getY(), entity.getZ(), r); }

    public static boolean isWithin(Vec3 vec3d, double r) { return isWithin(vec3d.x, vec3d.y, vec3d.z, r); }

    public static boolean isWithin(BlockPos blockPos, double r) {
        return isWithin(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5, r);
    }

    public static boolean isWithin(double x, double y, double z, double r) { return squaredDistanceTo(x, y, z) <= r * r; }

    public static double distanceToCamera(double x, double y, double z) { return Math.sqrt(squaredDistanceToCamera(x, y, z)); }

    public static double distanceToCamera(Entity entity) { return distanceToCamera(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ()); }

    public static double squaredDistanceToCamera(double x, double y, double z) {
        Vec3 c = camera();
        return squaredDistance(c.x, c.y, c.z, x, y, z);
    }

    public static double squaredDistanceToCamera(Entity entity) {
        return squaredDistanceToCamera(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
    }

    public static boolean isWithinCamera(Entity entity, double r) { return squaredDistanceToCamera(entity) <= r * r; }

    public static boolean isWithinCamera(Vec3 vec3d, double r) { return isWithinCamera(vec3d.x, vec3d.y, vec3d.z, r); }

    public static boolean isWithinCamera(BlockPos blockPos, double r) {
        return isWithinCamera(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5, r);
    }

    public static boolean isWithinCamera(double x, double y, double z, double r) { return squaredDistanceToCamera(x, y, z) <= r * r; }

    private static double reach() { return mc().player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE); }

    public static boolean isWithinReach(Entity entity) { return isWithinReach(entity.getX(), entity.getY(), entity.getZ()); }

    public static boolean isWithinReach(Vec3 vec3d) { return isWithinReach(vec3d.x, vec3d.y, vec3d.z); }

    public static boolean isWithinReach(BlockPos blockPos) {
        return isWithinReach(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
    }

    public static boolean isWithinReach(double x, double y, double z) {
        Vec3 eye = mc().player.getEyePosition();
        return squaredDistance(eye.x, eye.y, eye.z, x, y, z) <= reach() * reach();
    }

    public static Dimension getDimension() {
        if (mc().level == null) return Dimension.Overworld;
        return switch (mc().level.dimension().identifier().getPath()) {
            case "the_nether" -> Dimension.Nether;
            case "the_end" -> Dimension.End;
            default -> Dimension.Overworld;
        };
    }

    public static GameType getGameMode() {
        if (mc().player == null) return GameType.SURVIVAL;
        var info = mc().getConnection().getPlayerInfo(mc().player.getUUID());
        return info == null ? GameType.SURVIVAL : info.getGameMode();
    }

    public static float getTotalHealth() { return mc().player.getHealth() + mc().player.getAbsorptionAmount(); }

    public static boolean isAlive() { return mc().player.isAlive() && mc().player.getHealth() > 0; }

    public static int getPing() {
        if (mc().getConnection() == null) return 0;
        var info = mc().getConnection().getPlayerInfo(mc().player.getUUID());
        return info == null ? 0 : info.getLatency();
    }
}
