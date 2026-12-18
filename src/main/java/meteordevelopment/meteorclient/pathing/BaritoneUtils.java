package meteordevelopment.meteorclient.pathing;

import net.fabricmc.loader.api.FabricLoader;

/** Resolve the optional API only when a Baritone provider is installed. */
public class BaritoneUtils {
    public static boolean IS_AVAILABLE = FabricLoader.getInstance().isModLoaded("baritone");

    private BaritoneUtils() {}

    public static String getPrefix() {
        if (!IS_AVAILABLE) return "";
        try {
            return baritone.api.BaritoneAPI.getSettings().prefix.value;
        } catch (LinkageError | RuntimeException error) {
            IS_AVAILABLE = false;
            meteordevelopment.meteorcompat.BugNotifier.report("Baritone API", error);
            return "";
        }
    }
}
