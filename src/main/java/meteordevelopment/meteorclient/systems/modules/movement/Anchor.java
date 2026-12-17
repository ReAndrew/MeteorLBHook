package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.movement.ModuleAnchor;

public class Anchor extends Module {
    public boolean controlMovement;
    public double deltaX, deltaZ;
    public Anchor() { super(StandIns.CATEGORY, "anchor", "LiquidBounce Anchor"); }

    @Override public void refreshProxy() {
        var goal = isActive() ? ModuleAnchor.INSTANCE.getGoal() : null;
        controlMovement = goal != null && mc.player != null;
        deltaX = controlMovement ? goal.x - mc.player.getX() : 0;
        deltaZ = controlMovement ? goal.z - mc.player.getZ() : 0;
    }
}
