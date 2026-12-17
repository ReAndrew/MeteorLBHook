package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.ccbluex.liquidbounce.features.module.ModuleCategories;
import net.ccbluex.liquidbounce.features.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import test.late.LateAddon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fabric discovers the fixture at boot. Only this probe exposes its entrypoint to MCL. */
public final class LateProbe {
    private static Value<?> only(ValueGroup parent, String name) {
        var matches = Arrays.stream(parent.getContainedValues()).filter(v -> v.getName().equals(name)).toList();
        assert matches.size() == 1 : name + " count " + matches.size();
        return matches.getFirst();
    }

    @SuppressWarnings("unchecked")
    public static void check(MeteorCompatAddon compat) {
        var loader = FabricLoader.getInstance();
        var original = List.copyOf(AddonManager.ADDONS);
        int modules = Modules.get().getCount();
        int tabs = Arrays.stream(GlobalManager.INSTANCE.getContainedValues())
                .filter(v -> v.getName().equals("Meteor Tabs"))
                .mapToInt(v -> ((ValueGroup) v).getContainedValues().length).sum();
        assert LateAddon.instances == 0;
        for (int pass = 0; pass < 2; pass++) {
            var entries = new ArrayList<>(loader.getEntrypointContainers("meteor", MeteorAddon.class));
            entries.addAll(loader.getEntrypointContainers("mcl-test-late", MeteorAddon.class));
            compat.startLate(entries);
            assert LateAddon.instances == 1 && LateAddon.categories == 1 && LateAddon.starts == 1 && LateAddon.screens == 1;
            var late = (LateAddon) entries.getLast().getEntrypoint();
            assert AddonManager.ADDONS.size() == original.size() + 1;
            assert AddonManager.ADDONS.containsAll(original) && AddonManager.ADDONS.contains(late);
            assert late.name.equals("Late Fixture") && Arrays.equals(late.authors, new String[]{"MCL Test"});
            assert late.color.r == 11 && late.color.g == 22 && late.color.b == 33 && late.color.a == 44;
            assert Modules.get().getCount() == modules + 1 && Modules.get().get("late-test") == late.module;
            assert late.module.addon == late && ModuleManager.INSTANCE.get(late.module.getName()) == late.module;
            assert ModuleCategories.byName("Late Test") == late.module.getCategory();
            assert compat.getRegisteredModules$net_ccbluex_liquidbounce().size() == modules + 1;
            var flag = (Value<Boolean>) only(late.module, "late-flag");
            assert flag.getKey() != null && flag.get() == (pass == 1);
            var root = (ValueGroup) only(GlobalManager.INSTANCE, "Meteor Tabs");
            assert root.getContainedValues().length == tabs + 1;
            var reset = (Value<Boolean>) only((ValueGroup) only(root, "Late Tab"), "Reset flag");
            if (pass == 0) flag.set(true);
            else reset.set(true);
            assert late.flag.get() == (pass == 0) && flag.get().equals(late.flag.get());
            if (pass == 1) checkSettingsImport(late, flag);
        }
        System.out.println("Late Fabric provider round trip passed");
    }

    private static void checkSettingsImport(LateAddon addon, Value<Boolean> flag) {
        var modules = Modules.get();
        var defaults = addon.module.toTag();
        flag.set(true);
        var exported = modules.toTag().getListOrEmpty("modules");
        var data = exported.stream().map(CompoundTag.class::cast)
                .filter(tag -> addon.module.name.equals(tag.getStringOr("name", ""))).findFirst().orElseThrow();
        assert !data.getCompoundOrEmpty("settings").getListOrEmpty("groups").isEmpty();
        var legacy = new CompoundTag();
        legacy.put(addon.flag.name, addon.flag.toTag());
        addon.module.fromTag(defaults);
        assert !flag.get();

        var incoming = new CompoundTag();
        var entries = new ListTag();
        incoming.put("modules", entries);
        entries.add(new CompoundTag());
        data.putString("name", "unknown-module");
        entries.add(data);
        modules.fromTag(incoming);
        assert !flag.get();
        data.putString("name", "old-late-name");
        addon.module.serialize = false;
        modules.fromTag(incoming);
        assert !flag.get() && modules.toTag().getListOrEmpty("modules").size() == exported.size() - 1;
        addon.module.serialize = true;
        modules.fromTag(incoming);
        assert flag.get() && addon.flag.get();
        addon.flag.reset();
        addon.module.fromTag(legacy);
        assert flag.get() && addon.flag.get();
        addon.flag.reset();
        System.out.println("Meteor module settings, renamed modules and legacy snapshots passed");
    }
}
