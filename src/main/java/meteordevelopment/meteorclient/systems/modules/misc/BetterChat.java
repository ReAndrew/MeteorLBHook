package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.events.game.SendMessageEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The LB module owns chat formatting. Add-on mixins may append their own settings and emotes. */
public class BetterChat extends Module {
    private static final Map<String, Identifier> heads = new ConcurrentHashMap<>();

    public BetterChat() { super(StandIns.CATEGORY, "better-chat", "LiquidBounce BetterChat"); }

    public static void registerCustomHead(String prefix, Identifier texture) { heads.put(prefix, texture); }
    public static Identifier customHead(String prefix) { return heads.get(prefix); }

    @EventHandler
    private void onMessageSend(SendMessageEvent event) {
        // This call site is extended by Numby Hack. Do not apply LB formatting twice.
    }
}
