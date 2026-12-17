package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.NoRender;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.module.modules.render.DoRender;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleAntiBlind;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

final class NoRenderProbe {
    private static final List<String> GROUPS = List.of("Overlay", "HUD");

    static void addControls() {
        var settings = Modules.get().get(NoRender.class).settings;
        for (var group : GROUPS) settings.getGroup(group).add(new BoolSetting.Builder()
                .name("probe-" + group).defaultValue(false).build());
    }

    private static Value<?> find(ValueGroup group, String name) {
        for (var value : group.getContainedValues()) if (name.equals(value.getName())) return value;
        throw new AssertionError("Missing " + group.getName() + " / " + name);
    }

    @SuppressWarnings("unchecked")
    static void check() {
        var host = ModuleAntiBlind.INSTANCE;
        var view = Modules.get().get(NoRender.class);
        if (view != Modules.get().get("AntiBlind")) throw new AssertionError("NoRender alias");
        var options = (ValueGroup) find(host, "Meteor");
        for (var group : GROUPS) {
            String name = "probe-" + group;
            var setting = view.settings.get(name, Boolean.class);
            var control = (Value<Boolean>) find(options, name);
            control.set(true);
            if (!setting.get()) throw new AssertionError("LB to Meteor " + name);
            setting.set(false);
            if (control.get()) throw new AssertionError("Meteor to LB " + name);
        }

        var flags = (Value<Set<DoRender>>) find(host, "DoRender");
        var original = flags.get();
        boolean enabled = host.getEnabled();
        try {
            view.enable();
            flags.set(EnumSet.of(DoRender.TITLE));
            if (!host.getEnabled() || view.noTitle() || !view.noBossBar()) throw new AssertionError("NoRender on");
            flags.set(EnumSet.of(DoRender.BOSS_BARS));
            if (!view.noTitle() || view.noBossBar()) throw new AssertionError("AntiBlind live edit");
            host.setEnabled(false);
            if (view.isActive() || view.noTitle() || view.noBossBar()) throw new AssertionError("NoRender off");
        } finally {
            flags.set(original);
            host.setEnabled(enabled);
        }
        MeteorClient.LOG.info("MCL TEST NoRender add-on controls and AntiBlind flags passed");
    }
}
