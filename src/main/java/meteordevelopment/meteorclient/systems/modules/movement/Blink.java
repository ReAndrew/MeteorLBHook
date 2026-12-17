package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;

/** Exposes the state of LiquidBounce's Blink to add-ons. */
public class Blink extends Module {
    public Blink() { super(StandIns.CATEGORY, "blink", "LiquidBounce Blink"); }
}
