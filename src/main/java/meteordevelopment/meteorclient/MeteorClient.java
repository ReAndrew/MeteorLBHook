package meteordevelopment.meteorclient;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.utils.misc.Version;
import meteordevelopment.meteorcompat.ReportingEventBus;
import meteordevelopment.orbit.IEventBus;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.lang.invoke.MethodHandles;

/** Static surface addons expect from the Meteor client. */
public class MeteorClient {
    public static final String MOD_ID = "meteor-client";
    public static final ModMetadata MOD_META = FabricLoader.getInstance()
            .getModContainer(MOD_ID).orElseThrow().getMetadata();
    public static final String NAME = "Meteor Compat";
    public static final Version VERSION = new Version(MOD_META.getVersion().getFriendlyString());
    public static final String BUILD_NUMBER = readBuildNumber();

    public static MeteorClient INSTANCE;
    public static MeteorAddon ADDON;
    public static Minecraft mc = Minecraft.getInstance();
    public static final IEventBus EVENT_BUS = new ReportingEventBus();
    public static final File FOLDER = new File(FabricLoader.getInstance().getGameDir().toFile(), "meteor-compat");
    public static final Logger LOG = LoggerFactory.getLogger("meteor-client");

    static {
        // Orbit refuses to subscribe anything whose package has no registered factory; one wildcard
        // prefix covers the compat package and every add-on package.
        EVENT_BUS.registerLambdaFactory("", (method, klass) ->
                (MethodHandles.Lookup) method.invoke(null, klass, MethodHandles.lookup()));
    }

    private static String readBuildNumber() {
        var value = MOD_META.getCustomValue(MOD_ID + ":build_number");
        return value == null ? "0" : value.getAsString();
    }

    public static Identifier identifier(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
