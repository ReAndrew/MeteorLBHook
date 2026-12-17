package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.render.esp.ModuleESP;
import net.minecraft.world.entity.Entity;

public class ESP extends Module {
    public ESP() { super(StandIns.CATEGORY, "esp", "LiquidBounce ESP"); }

    public Color getColor(Entity entity) {
        return new Color(ModuleESP.INSTANCE.getColor(entity).argb());
    }
}
