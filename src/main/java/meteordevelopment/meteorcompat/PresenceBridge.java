package meteordevelopment.meteorcompat;

import meteordevelopment.discordipc.DiscordIPC;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.DiscordPresence;
import meteordevelopment.meteorcompat.mixin.RichPresenceAccessor;
import net.ccbluex.discordipc.DiscordActivity;
import net.ccbluex.discordipc.DiscordIpcClient;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalSettingsRichPresence;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class PresenceBridge {
    private static DiscordPresence module;
    private static volatile DiscordIpcClient owner;

    private PresenceBridge() {}

    public static void install(MeteorCompatAddon addon) {
        if (module != null) return;
        var host = GlobalSettingsRichPresence.INSTANCE;
        var presence = Objects.requireNonNull(Modules.get().get(DiscordPresence.class), "DiscordPresence");
        var controls = new ToggleableValueGroup(host, "Meteor", false, List.of()) {};
        // These two Numby switches require changing Discord's application or its assets.
        SettingBridge.attach(presence, controls, Set.of("numby-image", "numby-image-text"));
        addon.registerValueGroup(host, controls);
        presence.bindControls(controls);
        module = presence;
    }

    public static void tick() {
        if (module == null) return;
        boolean enabled = module.getEnabled() && GlobalSettingsRichPresence.INSTANCE.getEnabled();
        if (!enabled && !module.isActive()) return;
        owner = enabled ? RichPresenceAccessor.meteorCompatClient() : null;
        if (enabled != module.isActive()) {
            if (enabled) module.onEnabled();
            else module.onDisabled();
        }
        DiscordIPC.updateConnection(owner != null && owner.getState() == DiscordIpcClient.State.CONNECTED);
    }

    public static void shutdown() {
        owner = null;
        if (module != null && module.isActive()) module.onDisabled();
        DiscordIPC.stop();
        DiscordIPC.updateConnection(false);
    }

    /** This hook also sees other consumers of the CCBlueX library. Leave them alone. */
    public static DiscordActivity decorate(DiscordIpcClient client, DiscordActivity base) {
        if (client == null || client != owner) return base;
        try { return DiscordIPC.applyText(base); }
        catch (RuntimeException | LinkageError error) {
            BugNotifier.lb("Discord RPC", error);
            return base;
        }
    }
}
