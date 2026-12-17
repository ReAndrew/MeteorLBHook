package meteordevelopment.meteorclient.systems.modules.player;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

public class Reach extends Module {
    public Reach() { super(StandIns.CATEGORY, "reach", "LiquidBounce Reach"); }
    public double blockReach() { return mc.player == null ? 0 : mc.player.blockInteractionRange(); }
    public double entityReach() { return mc.player == null ? 0 : mc.player.entityInteractionRange(); }
}
