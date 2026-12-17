package meteordevelopment.meteorclient.utils.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiFunction;

/**
 * Explosion, fall and melee damage estimates. Armour, toughness, resistance and absorption are
 * modelled; enchantment protection needs a server level and is not.
 */
public class DamageUtils {
    public interface RaycastFactory extends BiFunction<ExposureRaycastContext, BlockPos, BlockHitResult> {}

    public record ExposureRaycastContext(Vec3 start, Vec3 end) {}

    public static final RaycastFactory HIT_FACTORY = (context, blockPos) -> {
        var level = Minecraft.getInstance().level;
        if (level == null) return BlockHitResult.miss(context.end(), net.minecraft.core.Direction.UP, BlockPos.containing(context.end()));
        return level.clip(new ClipContext(context.start(), context.end(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
    };

    private DamageUtils() {}

    // Explosions

    public static float crystalDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, RaycastFactory raycastFactory) {
        return explosionDamage(target, targetPos, targetBox, explosionPos, 6f, raycastFactory);
    }

    public static float bedDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, RaycastFactory raycastFactory) {
        return explosionDamage(target, targetPos, targetBox, explosionPos, 5f, raycastFactory);
    }

    public static float anchorDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, RaycastFactory raycastFactory) {
        return explosionDamage(target, targetPos, targetBox, explosionPos, 5f, raycastFactory);
    }

    public static float explosionDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, float power, RaycastFactory raycastFactory) {
        double modDistance = Math.sqrt(targetPos.distanceToSqr(explosionPos));
        double radius = power * 2;
        if (modDistance > radius) return 0;

        double exposure = getExposure(explosionPos, targetBox, raycastFactory);
        double impact = (1 - modDistance / radius) * exposure;
        float damage = (int) ((impact * impact + impact) / 2 * 7 * radius + 1);

        return calculateReductions(scaleByDifficulty(damage), target, target.damageSources().explosion(null, null));
    }

    public static float crystalDamage(LivingEntity target, Vec3 crystal, boolean predictMovement, BlockPos obsidianPos) {
        return overridingExplosion(target, crystal, 6f, predictMovement, obsidianPos);
    }

    public static float crystalDamage(LivingEntity target, Vec3 crystal) {
        return explosionDamage(target, target.position(), target.getBoundingBox(), crystal, 6f, HIT_FACTORY);
    }

    public static float bedDamage(LivingEntity target, Vec3 bed) {
        return explosionDamage(target, target.position(), target.getBoundingBox(), bed, 5f, HIT_FACTORY);
    }

    public static float anchorDamage(LivingEntity target, Vec3 anchor) {
        return explosionDamage(target, target.position(), target.getBoundingBox(), anchor, 5f, HIT_FACTORY);
    }

    private static float overridingExplosion(LivingEntity target, Vec3 pos, float power, boolean predictMovement, BlockPos overridePos) {
        Vec3 targetPos = predictMovement ? target.position().add(target.getDeltaMovement()) : target.position();
        AABB box = predictMovement ? target.getBoundingBox().move(target.getDeltaMovement()) : target.getBoundingBox();
        RaycastFactory factory = overridePos == null ? HIT_FACTORY : getOverridingHitFactory(overridePos,
                net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState());
        return explosionDamage(target, targetPos, box, pos, power, factory);
    }

    /** Raycasts as usual, except that {@code overridePos} is treated as an unbreakable full block. */
    public static RaycastFactory getOverridingHitFactory(BlockPos overridePos, BlockState overrideState) {
        return (context, blockPos) -> {
            if (blockPos.equals(overridePos)) {
                return new BlockHitResult(Vec3.atCenterOf(overridePos), net.minecraft.core.Direction.UP, overridePos, false);
            }
            return HIT_FACTORY.apply(context, blockPos);
        };
    }

    private static double getExposure(Vec3 source, AABB box, RaycastFactory raycastFactory) {
        double xDiff = box.maxX - box.minX;
        double yDiff = box.maxY - box.minY;
        double zDiff = box.maxZ - box.minZ;

        double xStep = 1 / (xDiff * 2 + 1);
        double yStep = 1 / (yDiff * 2 + 1);
        double zStep = 1 / (zDiff * 2 + 1);
        if (xStep < 0 || yStep < 0 || zStep < 0) return 0;

        double xOffset = (1 - Math.floor(1 / xStep) * xStep) / 2;
        double zOffset = (1 - Math.floor(1 / zStep) * zStep) / 2;

        int misses = 0;
        int total = 0;
        for (double x = 0; x <= 1; x += xStep) {
            for (double y = 0; y <= 1; y += yStep) {
                for (double z = 0; z <= 1; z += zStep) {
                    Vec3 point = new Vec3(
                            xOffset + box.minX + x * xDiff,
                            box.minY + y * yDiff,
                            zOffset + box.minZ + z * zDiff);
                    BlockHitResult hit = raycastFactory.apply(new ExposureRaycastContext(point, source), BlockPos.containing(point));
                    if (hit == null || hit.getType() == HitResult.Type.MISS) misses++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (double) misses / total;
    }

    private static float scaleByDifficulty(float damage) {
        var level = Minecraft.getInstance().level;
        if (level == null) return damage;
        return switch (level.getDifficulty()) {
            case PEACEFUL -> 0;
            case EASY -> Math.min(damage / 2 + 1, damage);
            case HARD -> damage * 3 / 2;
            default -> damage;
        };
    }

    // Melee and falling

    public static float getAttackDamage(LivingEntity attacker, Entity target) {
        return getAttackDamage(attacker, target, attacker.getMainHandItem());
    }

    public static float getAttackDamage(LivingEntity attacker, Entity target, ItemStack weapon) {
        float damage = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (target instanceof LivingEntity living) {
            damage = calculateReductions(damage, living, attacker.damageSources().generic());
        }
        return damage;
    }

    public static float fallDamage(LivingEntity entity) {
        if (entity instanceof net.minecraft.world.entity.player.Player player && player.getAbilities().flying) return 0;
        if (entity.hasEffect(MobEffects.SLOW_FALLING) || entity.hasEffect(MobEffects.LEVITATION)) return 0;

        int jump = entity.hasEffect(MobEffects.JUMP_BOOST) ? entity.getEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1 : 0;
        float damage = (float) Math.ceil(entity.fallDistance - 3 - jump);
        if (damage <= 0) return 0;
        return calculateReductions(damage, entity, entity.damageSources().fall());
    }

    public static float calculateReductions(float damage, Entity entity, DamageSource damageSource) {
        if (!(entity instanceof LivingEntity living)) return damage;

        damage = CombatRules.getDamageAfterAbsorb(living, damage, damageSource,
                living.getArmorValue(), (float) living.getAttributeValue(Attributes.ARMOR_TOUGHNESS));

        if (living.hasEffect(MobEffects.RESISTANCE)) {
            int level = living.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1;
            damage = Math.max(damage * (1 - level * 0.2f), 0);
        }

        return Math.max(damage - living.getAbsorptionAmount(), 0);
    }
}
