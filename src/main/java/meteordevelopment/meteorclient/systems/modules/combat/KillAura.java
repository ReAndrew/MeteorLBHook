package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.combat.killaura.ModuleKillAura;
import net.minecraft.world.entity.Entity;

/** Reads KillAura state from LiquidBounce's KillAura; toggling goes through {@link Module#proxy}. */
public class KillAura extends Module {
    public enum AttackItems { Weapons, All }
    public enum RotationMode { Always, OnHit, None }
    public enum ShieldMode { Ignore, Break, None }
    public boolean attacking;
    public boolean swapped;
    public static int previousSlot;

    public KillAura() {
        super(StandIns.CATEGORY, "kill-aura", "Stand-in for Meteor's built-in module.");
    }

    @Override
    public void onActivate() {}

    @Override
    public void onDeactivate() {}

    public Entity getTarget() {
        return ModuleKillAura.INSTANCE.getEnabled() ? ModuleKillAura.INSTANCE.getTargetTracker().getTarget() : null;
    }

    public String getInfoString() {
        Entity target = getTarget();
        return target == null ? null : target.getName().getString();
    }

    @Override
    public void refreshProxy() {
        attacking = getTarget() != null;
    }
}
