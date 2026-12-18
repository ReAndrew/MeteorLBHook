package meteordevelopment.meteorclient.pathing;

import meteordevelopment.meteorclient.utils.Utils;
import net.ccbluex.liquidbounce.config.types.group.ModeValueGroup;
import net.ccbluex.liquidbounce.features.module.modules.player.ModuleAutoWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;
import java.util.function.Predicate;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public final class PathManagers {
    private static final Walk WALK = new Walk();

    private PathManagers() {}
    private static IPathManager provider;

    public static void init() { get(); }

    public static synchronized IPathManager get() {
        if (provider == null && BaritoneUtils.IS_AVAILABLE) {
            try { provider = new BaritonePathManager(); }
            catch (LinkageError | RuntimeException failure) {
                BaritoneUtils.IS_AVAILABLE = false;
                meteordevelopment.meteorcompat.BugNotifier.report("Baritone API", failure);
            }
        }
        return provider != null ? provider : WALK;
    }

    /** Never cancel the user's own Baritone task when MCL unloads. */
    public static void disconnect() {
        WALK.stop();
        if (provider != null) provider.resume();
    }

    /** AutoWalk owns navigation. A manual destination or mode change hands control back to LB. */
    private static final class Walk extends NopPathManager {
        private Consumer<ModuleAutoWalk> ownGoal;
        private Consumer<ModuleAutoWalk> paused;
        private boolean listening;

        @Override public String getName() { return "LiquidBounce AutoWalk"; }
        @Override public boolean isPathing() { return ownGoal != null && ModuleAutoWalk.INSTANCE.getEnabled(); }

        private void release() { ownGoal = paused = null; }

        private void start(Consumer<ModuleAutoWalk> goal) {
            if (!Utils.canUpdate()) return;
            var walk = ModuleAutoWalk.INSTANCE;
            if (walk.getEnabled() && ownGoal == null) return;
            if (!listening) {
                walk.getEnabledValue().onChanged(enabled -> release());
                for (var value : walk.getContainedValues()) {
                    if (!(value instanceof ModeValueGroup<?> modes)) continue;
                    modes.onChanged(ignored -> release());
                    for (var mode : modes.getModes()) for (var field : mode.getContainedValues())
                        field.onChanged(ignored -> release());
                }
                listening = true;
            }
            release();
            goal.accept(walk);
            if (walk.getEnabled()) ownGoal = goal;
        }

        @Override public void moveTo(BlockPos pos, boolean ignoreY) {
            if (!Utils.canUpdate()) return;
            Vec3 destination = Vec3.atBottomCenterOf(ignoreY ? pos.atY(mc.player.getBlockY()) : pos);
            start(walk -> walk.goTo(destination));
        }

        @Override public void follow(Predicate<Entity> filter) {
            if (!Utils.canUpdate()) return;
            for (var other : mc.level.players()) {
                if (other == mc.player || !filter.test(other)) continue;
                var name = other.getGameProfile().name();
                start(walk -> walk.follow(name));
                return;
            }
        }

        @Override public void moveInDirection(float yaw) {
            if (!Utils.canUpdate()) return;
            var dest = mc.player.position().add(Vec3.directionFromRotation(0, yaw).scale(1024));
            start(walk -> walk.goTo(dest));
        }

        @Override public void pause() {
            if (!isPathing()) return;
            var goal = ownGoal;
            ModuleAutoWalk.INSTANCE.setEnabled(false);
            paused = goal;
        }

        @Override public void resume() {
            if (paused != null) start(paused);
        }

        @Override public void stop() {
            if (isPathing()) ModuleAutoWalk.INSTANCE.setEnabled(false);
            release();
        }

        @Override public float getTargetYaw() { return Utils.canUpdate() ? mc.player.getYRot() : 0; }
        @Override public float getTargetPitch() { return Utils.canUpdate() ? mc.player.getXRot() : 0; }
    }
}
