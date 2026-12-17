package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.player.AutoEat;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.features.module.modules.player.ModuleSmartEat;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;

final class AutoEatProbe {
    @SuppressWarnings("unchecked")
    static void check() {
        var host = ModuleSmartEat.INSTANCE;
        var group = (ToggleableValueGroup) host.getSettings().get("AutoEat");
        var other = (ToggleableValueGroup) host.getSettings().get("SilentOffhand");
        var threshold = (Value<Integer>) Arrays.stream(group.getContainedValues())
                .filter(v -> v.getName().equals("MinHunger")).findFirst().orElseThrow();
        var view = Modules.get().get(AutoEat.class);
        var smart = Modules.get().get("SmartEat");
        if (view == null || view != Modules.get().get("auto-eat") || smart == null || view == smart)
            throw new AssertionError("AutoEat alias");
        boolean parent = host.getEnabled(), child = group.getEnabled(), offhand = other.getEnabled();
        int minimum = threshold.get();
        var excluded = view.blacklist.get();
        try {
            host.setEnabled(false);
            threshold.set(0);
            view.disable();
            if (group.getEnabled()) throw new AssertionError("AutoEat switch did not reach SmartEat");
            view.enable();
            view.refreshProxy();
            if (!group.getEnabled() || host.getEnabled() || smart.isActive() || view.isActive() || view.eating || view.shouldEat())
                throw new AssertionError("AutoEat enabled its parent or reported activity while SmartEat was off");
            smart.enable();
            view.blacklist.set(List.of(Items.APPLE));
            if (!host.getEnabled() || !view.isActive() || view.shouldEat() || !view.blacklist.get().contains(Items.APPLE))
                throw new AssertionError("AutoEat settings");
            group.setEnabled(false);
            if (view.getEnabled() || view.isActive() || !smart.isActive() || !host.getEnabled() || other.getEnabled() != offhand)
                throw new AssertionError("AutoEat changed unrelated SmartEat settings");
        } finally {
            host.setEnabled(parent);
            group.setEnabled(child);
            threshold.set(minimum);
            view.blacklist.set(excluded);
        }
        MeteorClient.LOG.info("MCL TEST AutoEat and independent SmartEat controls passed");
    }
}
