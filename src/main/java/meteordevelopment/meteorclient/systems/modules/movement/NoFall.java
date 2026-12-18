package meteordevelopment.meteorclient.systems.modules.movement;

import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.ccbluex.liquidbounce.features.module.modules.movement.ModuleAntiBounce;

public class NoFall extends Module {
    public NoFall() { super(Categories.Movement, "no-fall", "LiquidBounce NoFall"); }

    public boolean cancelBounce() { return ModuleAntiBounce.INSTANCE.getRunning(); }
}
