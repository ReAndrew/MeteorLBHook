package meteordevelopment.meteorclient.systems.modules.player;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;

/** Stand-in for Meteor's AutoGap; never eats itself, reports whether the player is eating. */
public class AutoGap extends Module {
    public AutoGap() {
        super(StandIns.CATEGORY, "auto-gap", "Stand-in for Meteor's built-in module.");
    }

    @Override
    public void onDeactivate() {}

    public boolean isEating() {
        var player = Minecraft.getInstance().player;
        return player != null && player.isUsingItem() && player.getUseItem().has(DataComponents.FOOD);
    }
}
