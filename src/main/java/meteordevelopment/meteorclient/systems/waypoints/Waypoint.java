package meteordevelopment.meteorclient.systems.waypoints;

import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Objects;
import java.util.UUID;

/**
 * In-memory waypoint. Add-ons can edit it using LB controls and exchange Meteor NBT.
 */
public class Waypoint implements ISerializable<Waypoint> {
    public enum NearAction {
        Disabled, Hide, Delete,
        // Older compatibility builds exposed these names.
        DoNothing,
        Pause,
        Toggle
    }

    public final Settings settings = new Settings();

    public final Setting<String> name;
    public final Setting<String> icon;
    public final Setting<SettingColor> color;
    public final Setting<Boolean> visible;
    public final Setting<Integer> maxVisible;
    public final Setting<Double> scale;
    public final Setting<BlockPos> pos;
    public final Setting<Dimension> dimension;
    public final Setting<Boolean> opposite;
    public final Setting<Waypoint.NearAction> actionWhenNear;
    public final Setting<Integer> actionWhenNearDistance;

    public final UUID uuid;
    public final long createdAt = System.currentTimeMillis();

    final int waypointActionCooldown = 1000;

    public Waypoint(Tag tag) {
        var data = tag instanceof CompoundTag compound ? compound : new CompoundTag();
        uuid = data.read("uuid", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
        SettingGroup sg = settings.createGroup("Visual");

        name = sg.add(new StringSetting.Builder()
            .name("name")
            .description("Name of the waypoint.")
            .defaultValue("")
            .build()
        );

        icon = sg.add(new StringSetting.Builder()
            .name("icon")
            .description("Icon of the waypoint.")
            .defaultValue("default")
            .build()
        );

        color = sg.add(new ColorSetting.Builder()
            .name("color")
            .description("Color of the waypoint.")
            .defaultValue(new SettingColor(255, 255, 255))
            .build()
        );

        visible = sg.add(new BoolSetting.Builder()
            .name("visible")
            .description("Whether to show the waypoint.")
            .defaultValue(true)
            .build()
        );

        maxVisible = sg.add(new IntSetting.Builder()
            .name("max-visible-distance")
            .description("Max distance in blocks at which the waypoint is visible.")
            .defaultValue(1000)
            .sliderRange(64, 4096)
            .build()
        );

        scale = sg.add(new DoubleSetting.Builder()
            .name("scale")
            .description("Scale of the waypoint text.")
            .defaultValue(1)
            .min(0.1)
            .sliderRange(0.5, 3)
            .build()
        );

        sg = settings.createGroup("Position");
        pos = sg.add(new BlockPosSetting.Builder()
            .name("location")
            .description("Position of the waypoint.")
            .defaultValue(BlockPos.ZERO)
            .build()
        );

        dimension = sg.add(new EnumSetting.Builder<Dimension>()
            .name("dimension")
            .description("Dimension of the waypoint.")
            .defaultValue(Dimension.Overworld)
            .build()
        );

        opposite = sg.add(new BoolSetting.Builder()
            .name("opposite-dimension")
            .description("Whether to also render the waypoint in the opposite dimension.")
            .defaultValue(true)
            .build()
        );

        actionWhenNear = sg.add(new EnumSetting.Builder<Waypoint.NearAction>()
            .name("action-when-near")
            .description("What to do when the player is near the waypoint.")
            .defaultValue(Waypoint.NearAction.Disabled)
            .build()
        );

        actionWhenNearDistance = sg.add(new IntSetting.Builder()
            .name("action-when-near-distance")
            .description("Distance in blocks that counts as near.")
            .defaultValue(32)
            .sliderRange(1, 256)
            .build()
        );

        fromTag(data);
    }

    public void renderIcon(double x, double y, double w, double h) {}

    public BlockPos getPos() {
        BlockPos p = pos.get();
        return p == null ? BlockPos.ZERO : p;
    }

    public boolean actionWhenNearCheck(int distance) {
        return System.currentTimeMillis() - createdAt >= waypointActionCooldown && distance <= actionWhenNearDistance.get();
    }

    @Override
    public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.store("uuid", UUIDUtil.CODEC, uuid);
        tag.put("settings", settings.toTag());
        return tag;
    }

    @Override
    public Waypoint fromTag(CompoundTag tag) {
        tag.getCompound("settings").ifPresent(settings::fromTag);
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof Waypoint other && Objects.equals(uuid, other.uuid);
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
    }

    @Override
    public String toString() {
        String n = name.get();
        return n == null ? "" : n;
    }

    /** Fluent constructor used by add-ons; produces a waypoint with non-empty name and pos. */
    public static class Builder {
        private final Waypoint waypoint = new Waypoint(null);

        public Builder name(String name) {
            if (name != null) waypoint.name.set(name);
            return this;
        }

        public Builder icon(String icon) {
            if (icon != null) waypoint.icon.set(icon);
            return this;
        }

        public Builder pos(BlockPos pos) {
            if (pos != null) waypoint.pos.set(pos);
            return this;
        }

        public Builder dimension(Dimension dimension) {
            if (dimension != null) waypoint.dimension.set(dimension);
            return this;
        }

        public Waypoint build() {
            String n = waypoint.name.get();
            if (n == null || n.isEmpty()) waypoint.name.set("waypoint");
            if (waypoint.pos.get() == null) waypoint.pos.set(BlockPos.ZERO);
            return waypoint;
        }
    }
}
