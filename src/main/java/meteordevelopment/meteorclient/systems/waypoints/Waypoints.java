package meteordevelopment.meteorclient.systems.waypoints;

import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.nbt.CompoundTag;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** In-memory waypoint registry; nothing is rendered or persisted on the LiquidBounce bridge. */
public class Waypoints extends System<Waypoints> implements Iterable<Waypoint> {
    public static final String[] BUILTIN_ICONS = {"default"};

    public final Map<String, AbstractTexture> icons = new HashMap<>();

    private static Waypoints instance;

    private final List<Waypoint> waypoints = new ArrayList<>();

    public Waypoints() {
        super("waypoints");
    }

    public static Waypoints get() {
        if (instance == null) instance = new Waypoints();
        return instance;
    }

    @Override
    public void init() {}

    public boolean add(Waypoint waypoint) {
        if (waypoint == null) return false;
        if (waypoints.contains(waypoint)) return false;
        waypoints.add(waypoint);
        return true;
    }

    public boolean remove(Waypoint waypoint) {
        return waypoints.remove(waypoint);
    }

    public void removeAll(Collection<Waypoint> toRemove) {
        if (toRemove != null) waypoints.removeAll(toRemove);
    }

    public Waypoint get(String name) {
        if (name == null) return null;
        for (Waypoint waypoint : waypoints) {
            if (name.equals(waypoint.name.get())) return waypoint;
        }
        return null;
    }

    public static boolean checkDimension(Waypoint waypoint) {
        var current = PlayerUtils.getDimension();
        var target = waypoint.dimension.get();
        return current == target || (waypoint.opposite.get() && current.opposite() == target);
    }

    @Override
    public File getFile() {
        File file = super.getFile();
        return file != null ? file : new File("waypoints.nbt");
    }

    public boolean isEmpty() {
        return waypoints.isEmpty();
    }

    @Override
    public Iterator<Waypoint> iterator() {
        return waypoints.iterator();
    }

    @Override
    public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.put("waypoints", NbtUtils.listToTag(waypoints));
        return tag;
    }

    @Override
    public Waypoints fromTag(CompoundTag tag) {
        waypoints.clear();
        for (var entry : tag.getListOrEmpty("waypoints")) {
            if (entry instanceof CompoundTag) add(new Waypoint(entry));
        }
        return this;
    }
}
