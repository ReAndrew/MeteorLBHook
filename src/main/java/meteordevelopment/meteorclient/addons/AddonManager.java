package meteordevelopment.meteorclient.addons;

import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Discovers addons from the Fabric {@code meteor} entrypoint and answers package lookups. */
public final class AddonManager {
    public static final List<MeteorAddon> ADDONS = new ArrayList<>();

    private static boolean initialized;

    private AddonManager() {}

    public static void init() {
        if (initialized) return;
        initialized = true;

        for (EntrypointContainer<MeteorAddon> container
                : FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)) {
            try {
                MeteorAddon addon = container.getEntrypoint();

                // Meteor's own AddonManager fills these in from the add-on's fabric.mod.json;
                // add-ons read them (and MeteorClient.ADDON carries the same data).
                ModMetadata meta = container.getProvider().getMetadata();
                addon.name = meta.getName();
                addon.authors = meta.getAuthors().stream().map(Person::getName).toArray(String[]::new);
                if (meta.containsCustomValue("meteor-client:color")) {
                    addon.color.parse(meta.getCustomValue("meteor-client:color").getAsString());
                }
                // shortcut: real Meteor aborts when an add-on declares no author; the shim accepts
                // any add-on that Fabric accepted. Upgrade if a broken add-on has to be caught.

                ADDONS.add(addon);
            } catch (Throwable t) {
                BugNotifier.report(container.getProvider().getMetadata().getId(), t);
            }
        }

        ADDONS.sort(Comparator.comparing(addon -> String.valueOf(addon.name)));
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
