package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.ccbluex.liquidbounce.features.module.modules.movement.fly.modes.FlyVanilla;

public class Flight extends Module {
    public enum Mode { Abilities, Velocity }

    public Flight() { super(Categories.Movement, "flight", "LiquidBounce Fly"); }

    public float getFlyingSpeed() {
        if (!isActive() || !FlyVanilla.INSTANCE.getRunning()) return -1;
        var sprint = FlyVanilla.SprintSpeed.INSTANCE;
        return mc.options.keySprint.isDown() && sprint.getEnabled()
                ? sprint.getHorizontalSpeed() : FlyVanilla.BaseSpeed.INSTANCE.getHorizontalSpeed();
    }

    // Fly uses the native sneak input for descending.
    public boolean noSneak() { return false; }
}
