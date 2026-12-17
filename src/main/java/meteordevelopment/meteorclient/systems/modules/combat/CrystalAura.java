package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.combat.crystalaura.ModuleCrystalAura;
import net.minecraft.world.entity.LivingEntity;

/** Numby reads these fields through a Mixin accessor. Only expose the existing LB target. */
public class CrystalAura extends Module {
    private LivingEntity bestTarget;
    // LB does not expose Meteor's per-target damage estimate.
    private double bestTargetDamage;
    public CrystalAura() { super(StandIns.CATEGORY, "crystal-aura", "LiquidBounce CrystalAura"); }

    @Override public void refreshProxy() {
        var target = isActive() ? ModuleCrystalAura.INSTANCE.getTargetTracker().getTarget() : null;
        bestTarget = target instanceof LivingEntity living ? living : null;
    }
    public LivingEntity getTarget() { return bestTarget; }
}
