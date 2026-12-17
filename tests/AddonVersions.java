package test.mcl;

import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.loader.api.FabricLoader;

/** Expectations are pinned to the actual add-on builds in the isolated test profile. */
public final class AddonVersions {
    public static final int MCL_MODULES = 2; // BetterTooltips and ItemHighlight in Render
    private AddonVersions() {}

    public static int expectedModules() {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("mclbreaktest")) return MCL_MODULES + 1;
        int numby = loader.isModLoaded("numbyhack") ? 24 : 0;
        var meteorist = loader.getModContainer("meteorist");
        if (meteorist.isEmpty()) return MCL_MODULES + numby;
        var version = meteorist.get().getMetadata().getVersion().getFriendlyString();
        int count = switch (version) {
            case "26.3-1" -> 37;
            case "26.3-2" -> 38;
            default -> throw new AssertionError("Untested Meteorist version " + version);
        };
        boolean hasCushionHop = Modules.get().getAll().stream().anyMatch(m -> m.name.equals("cushion-hop"));
        if (hasCushionHop != (count == 38)) throw new AssertionError("CushionHop registration in " + version);
        return MCL_MODULES + numby + count;
    }
}
