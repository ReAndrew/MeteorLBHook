package meteordevelopment.meteorclient.systems.modules.world;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.world.ModuleTimer;
import net.ccbluex.liquidbounce.utils.kotlin.Priority;

/** Meteor's Timer: add-ons ask for a game speed through {@link #setOverride}, LiquidBounce's global timer applies it. */
public class Timer extends Module {
    public static final double OFF = 1;

    private double override = OFF;

    public Timer() {
        super(StandIns.CATEGORY, "timer", "Stand-in for Meteor's built-in module.");
    }

    public double getMultiplier() {
        return override;
    }

    public void setOverride(double multiplier) {
        override = multiplier;
        if (multiplier != OFF) {
            net.ccbluex.liquidbounce.utils.client.Timer.INSTANCE.requestTimerSpeed(
                    (float) multiplier, Priority.IMPORTANT_FOR_USAGE_1, ModuleTimer.INSTANCE, 2);
        }
    }
}
