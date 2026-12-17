package test.mcl;

import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.gamerules.GameRules;

/** Run in the disposable Meteorist 26.3-2 single-player world after Walkerist's Add / Remove test. */
final class RespawnProbe {
    private static LocalPlayer previous;
    private static ClientLevel level;
    private static ValueGroup original;
    private static Field cacheDirty;
    private static CompletableFuture<Void> death;

    private static Value<?> find(ValueGroup group, String name) {
        return group.get().stream().filter(v -> v.getName().equals(name)).findFirst().orElseThrow();
    }

    static boolean start(Minecraft mc) throws ReflectiveOperationException {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("numbyhack") || !loader.isModLoaded("meteorist")
                || !loader.getModContainer("meteorist").orElseThrow().getMetadata().getVersion()
                    .getFriendlyString().equals("26.3-2")) return false;
        var server = mc.getSingleplayerServer();
        if (server == null) throw new AssertionError("Expected an integrated test server");
        previous = mc.player;
        level = mc.level;
        original = (ValueGroup) find(Modules.get().get("walkerist"), "Meteor Widgets");
        if (!Boolean.TRUE.equals(find(original, "Add").get())) throw new AssertionError("Expected old action state");
        cacheDirty = Class.forName("meteordevelopment.meteorcompat.ClickGuiRefresh").getDeclaredField("cacheDirty");
        cacheDirty.setAccessible(true);
        cacheDirty.setBoolean(null, false);
        var id = previous.getUUID();
        death = server.submit(() -> {
            var player = server.getPlayerList().getPlayer(id);
            player.level().getGameRules().set(GameRules.IMMEDIATE_RESPAWN, true, server);
            player.kill(player.level());
        });
        return true;
    }

    static boolean complete(Minecraft mc) throws IllegalAccessException {
        if (!death.isDone()) return false;
        death.join();
        if (mc.player == null || mc.player == previous || original.getBase() != null) return false;
        var walker = Modules.get().get("walkerist");
        var panel = (ValueGroup) find(walker, "Meteor Widgets");
        if (mc.level != level || panel == original || !cacheDirty.getBoolean(null)
                || !Boolean.FALSE.equals(find(panel, "Add").get()) || walker.isActive()
                || panel.get().stream().anyMatch(v -> v.getName().startsWith("Pending")))
            throw new AssertionError("Stale Walkerist actions or cache after respawn");
        MeteorClient.LOG.info("MCL TEST same-world respawn reset Walkerist actions and invalidated ClickGUI cache");
        return true;
    }
}
