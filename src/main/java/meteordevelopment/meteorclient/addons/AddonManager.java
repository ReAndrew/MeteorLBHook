package meteordevelopment.meteorclient.addons;

import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Discovers addons from the Fabric {@code meteor} entrypoint and answers package lookups. */
public final class AddonManager {
    public static final List<MeteorAddon> ADDONS = new ArrayList<>();

    private record Entry(String modId, String definition) {}
    private static final Set<Entry> seen = new HashSet<>();

    private AddonManager() {}

    public static void init() {
        discover(FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class));
    }

    /** Called on the client thread. Fabric creates fresh containers for every query. */
    public static List<MeteorAddon> discover(List<EntrypointContainer<MeteorAddon>> entries) {
        var added = new ArrayList<MeteorAddon>();
        for (var container : entries) {
            ModMetadata meta = container.getProvider().getMetadata();
            try {
                // Record the declaration before constructing it. A failing provider must not
                // keep running its constructor every time a different add-on starts.
                if (!seen.add(new Entry(meta.getId(), container.getDefinition()))) continue;
                MeteorAddon addon = container.getEntrypoint();

                // Meteor's own AddonManager fills these in from the add-on's fabric.mod.json;
                // add-ons read them (and MeteorClient.ADDON carries the same data).
                addon.name = meta.getName();
                addon.authors = meta.getAuthors().stream().map(Person::getName).toArray(String[]::new);
                if (meta.containsCustomValue("meteor-client:color")) {
                    addon.color.parse(meta.getCustomValue("meteor-client:color").getAsString());
                }
                added.add(addon);
            } catch (Throwable t) {
                BugNotifier.report(meta.getId(), t);
            }
        }

        added.sort(Comparator.comparing(addon -> String.valueOf(addon.name)));
        ADDONS.addAll(added);
        return added;
    }

    public static MeteorAddon getAddonFor(Module module) {
        String className = module.getClass().getName();
        for (MeteorAddon addon : ADDONS) {
            String pkg = addon.modulePrefix();
            if (!pkg.isEmpty() && className.startsWith(pkg)) return addon;
        }
        return null;
    }
}
