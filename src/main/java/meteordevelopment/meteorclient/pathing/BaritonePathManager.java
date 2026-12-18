package meteordevelopment.meteorclient.pathing;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalGetToBlock;
import baritone.api.pathing.goals.GoalXZ;
import baritone.api.process.IBaritoneProcess;
import baritone.api.process.PathingCommand;
import baritone.api.process.PathingCommandType;
import baritone.api.utils.SettingsUtil;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Loaded only when Fabric has a Baritone provider. */
public final class BaritonePathManager implements IPathManager {
    private final IBaritone bot = BaritoneAPI.getProvider().getPrimaryBaritone();
    private final Options options = new Options();
    private boolean paused;

    public BaritonePathManager() {
        bot.getPathingControlManager().registerProcess(new IBaritoneProcess() {
            public boolean isActive() { return paused; }
            public boolean isTemporary() { return true; }
            public void onLostControl() {}
            public String displayName0() { return "MCL pause"; }
            public double priority() { return 0; }
            public PathingCommand onTick(boolean failed, boolean safe) {
                bot.getInputOverrideHandler().clearAllKeys();
                return new PathingCommand(null, PathingCommandType.REQUEST_PAUSE);
            }
        });
    }

    public String getName() { return "Baritone"; }
    public boolean isPathing() { return bot.getPathingBehavior().isPathing() || bot.getBuilderProcess().isActive(); }
    public void pause() { paused = true; }
    public void resume() { paused = false; }
    public void stop() { paused = false; bot.getPathingBehavior().cancelEverything(); }
    public void moveTo(BlockPos pos, boolean ignoreY) {
        bot.getCustomGoalProcess().setGoalAndPath(ignoreY ? new GoalXZ(pos.getX(), pos.getZ()) : new GoalGetToBlock(pos));
    }
    public void moveInDirection(float yaw) {
        if (mc.player != null) moveTo(BlockPos.containing(mc.player.position().add(Vec3.directionFromRotation(0, yaw).scale(1024))), true);
    }
    public void mine(Block... blocks) { bot.getMineProcess().mine(blocks); }
    public void follow(Predicate<Entity> filter) { bot.getFollowProcess().follow(filter); }
    public float getTargetYaw() { return bot.getPlayerContext().playerRotations().getYaw(); }
    public float getTargetPitch() { return bot.getPlayerContext().playerRotations().getPitch(); }
    public ISettings getSettings() { return options; }

    private static final class Options implements ISettings {
        private final Settings view = new Settings();
        private final baritone.api.Settings api = BaritoneAPI.getSettings();
        private final Setting<Boolean> water = link("assumeWalkOnWater", api.assumeWalkOnWater);
        private final Setting<Boolean> lava = link("assumeWalkOnLava", api.assumeWalkOnLava);
        private final Setting<Boolean> step = link("assumeStep", api.assumeStep);
        private final int previousFall = api.maxFallHeightNoWater.value;
        private final Setting<Boolean> fall = view.getDefaultGroup().add(new BoolSetting.Builder()
                .name("maxFallHeightNoWater").defaultValue(previousFall >= 255)
                .onChanged(value -> api.maxFallHeightNoWater.value = value ? 159159 : previousFall).build());

        private Setting<Boolean> link(String name, baritone.api.Settings.Setting<Boolean> target) {
            return view.getDefaultGroup().add(new BoolSetting.Builder().name(name).defaultValue(target.value)
                    .onChanged(value -> target.value = value).build());
        }

        public Settings get() { return view; }
        public Setting<Boolean> getWalkOnWater() { return water; }
        public Setting<Boolean> getWalkOnLava() { return lava; }
        public Setting<Boolean> getStep() { return step; }
        public Setting<Boolean> getNoFall() { return fall; }
        public void save() { SettingsUtil.save(api); }
    }
}
