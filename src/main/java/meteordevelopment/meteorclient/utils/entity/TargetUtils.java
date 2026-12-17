package meteordevelopment.meteorclient.utils.entity;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.friends.Friends;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public class TargetUtils {
    private static final List<Entity> ENTITIES = new ArrayList<>();

    private static void collect(Predicate<Entity> isGood) {
        ENTITIES.clear();
        var mc = MeteorClient.mc;
        if (mc.level == null) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e != mc.player && e.isAlive() && isGood.test(e)) ENTITIES.add(e);
        }
    }

    public static Entity get(Predicate<Entity> isGood, SortPriority sortPriority) {
        collect(isGood);
        if (ENTITIES.isEmpty()) return null;
        ENTITIES.sort(comparator(sortPriority));
        return ENTITIES.get(0);
    }

    public static void getList(List<Entity> targetList, Predicate<Entity> isGood, SortPriority sortPriority, int maxCount) {
        targetList.clear();
        collect(isGood);
        ENTITIES.sort(comparator(sortPriority));
        for (Entity e : ENTITIES) {
            if (targetList.size() >= maxCount) break;
            targetList.add(e);
        }
    }

    public static Player getPlayerTarget(double range, SortPriority priority) {
        if (MeteorClient.mc.player == null) return null;
        return (Player) get(e -> e instanceof Player p && !isBadTarget(p, range), priority);
    }

    public static boolean isBadTarget(Player target, double range) {
        var me = MeteorClient.mc.player;
        if (target == null || me == null) return true;
        if (target == me || !target.isAlive() || target.isCreative() || target.isSpectator()) return true;
        if (me.distanceTo(target) > range) return true;
        return !Friends.get().shouldAttack(target);
    }

    private static Comparator<Entity> comparator(SortPriority p) {
        var me = MeteorClient.mc.player;
        return switch (p) {
            case LowestDistance -> Comparator.comparingDouble(e -> me.distanceToSqr(e));
            case HighestDistance -> Comparator.<Entity>comparingDouble(e -> me.distanceToSqr(e)).reversed();
            case LowestHealth -> Comparator.comparingDouble(TargetUtils::health);
            case HighestHealth -> Comparator.<Entity>comparingDouble(TargetUtils::health).reversed();
            case ClosestAngle -> Comparator.comparingDouble(TargetUtils::angle);
        };
    }

    private static double health(Entity e) { return e instanceof LivingEntity l ? l.getHealth() + l.getAbsorptionAmount() : 0; }

    private static double angle(Entity e) {
        var me = MeteorClient.mc.player;
        Vec3 look = me.getLookAngle();
        Vec3 to = e.getBoundingBox().getCenter().subtract(me.getEyePosition()).normalize();
        return Math.acos(Math.max(-1, Math.min(1, look.dot(to))));
    }
}
