package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.BetterChat;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.features.module.ModuleManager;
import java.util.List;
import java.util.Set;

/** Keep add-on edits scoped to the current ChatScreen call. LB can still cancel that call. */
public final class ChatBridge {
    private static final ThreadLocal<Input> active = new ThreadLocal<>();
    private static ToggleableValueGroup controls;
    private static BetterChat chat;
    private static boolean listening;

    private ChatBridge() {}

    public static void install(MeteorCompatAddon addon) {
        var host = ModuleManager.INSTANCE.get("BetterChat");
        if (host == null || controls != null) return;
        var module = Modules.get().get(BetterChat.class);
        if (module == null) return;
        var options = new ToggleableValueGroup(host, "Meteor", false, List.of()) {};
        SettingBridge.attach(module, options, Set.of());
        if (options.getContainedValues().length <= 1) return;
        addon.registerValueGroup(host, options);
        controls = options;
        chat = module;
    }

    public static void tick() {
        if (controls == null) return;
        boolean enabled = controls.getEnabled() && chat.isActive();
        if (listening == enabled) return;
        listening = enabled;
        if (enabled) chat.onEnabled();
        else chat.onDisabled();
    }

    public static void shutdown() {
        if (listening) chat.onDisabled();
        listening = false;
        controls = null;
        chat = null;
    }

    private static final class Input {
        final String original;
        String replacement;
        Input(String text) { original = text; }
    }

    public static void input(String original, Runnable call) {
        var previous = active.get();
        active.set(new Input(original));
        try { call.run(); }
        finally {
            if (previous == null) active.remove();
            else active.set(previous);
        }
    }

    public static void changed(String original, String replacement) {
        var input = active.get();
        if (input != null && input.original.equals(original) && replacement != null
                && !replacement.stripLeading().startsWith("/") && !original.stripLeading().startsWith("/"))
            input.replacement = replacement;
    }

    public static String text(String original) {
        var input = active.get();
        return input != null && input.replacement != null && input.original.equals(original)
                ? input.replacement : original;
    }
}
