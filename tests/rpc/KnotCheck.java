import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;

/** Start only Fabric's transformation stage. Do not enter Minecraft.main or launch Discord. */
public final class KnotCheck {
    public static void main(String[] args) {
        try {
            var knot = new Knot(EnvType.CLIENT);
            ClassLoader loader = knot.init(new String[]{"--gameDir", "."});
            knot.addToClassPath(java.nio.file.Path.of("probe").toAbsolutePath());
            Class.forName("RpcProbe", true, loader).getMethod("run").invoke(null);
            System.out.println("MCL Fabric RPC test passed");
            System.exit(0);
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
