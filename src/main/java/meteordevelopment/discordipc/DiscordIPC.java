package meteordevelopment.discordipc;

import net.ccbluex.discordipc.DiscordActivity;
import java.util.function.BiConsumer;

/**
 * Meteor's public API backed by the activity already sent by LiquidBounce.
 * The application, connection, images, buttons and clock are exclusively owned by LB.
 */
public class DiscordIPC {
    private record Lines(String state, String details) {}
    private static volatile Lines lines;
    private static boolean started;
    private static boolean connected;
    private static Runnable onReady;
    private static BiConsumer<Integer, String> onError;

    public static synchronized void setOnError(BiConsumer<Integer, String> callback) {
        onError = callback;
    }

    public static synchronized boolean start(long ignoredAppId, Runnable ready) {
        started = true;
        onReady = ready;
        return connected;
    }

    public static synchronized boolean isConnected() { return started && connected; }
    public static IPCUser getUser() { return null; }

    public static synchronized void setActivity(RichPresence presence) {
        if (!started) return;
        lines = presence == null ? null : new Lines(clean(presence.state()), clean(presence.details()));
    }

    public static synchronized void stop() {
        started = false;
        onReady = null;
        lines = null;
    }

    /** Called on the Minecraft thread. Never execute add-on code on LB's IPC worker. */
    public static void updateConnection(boolean available) {
        Runnable ready;
        BiConsumer<Integer, String> lost;
        synchronized (DiscordIPC.class) {
            lost = started && connected && !available ? onError : null;
            connected = available;
            ready = started && available ? onReady : null;
            if (ready != null) onReady = null;
        }
        if (lost != null) lost.accept(-1, "LiquidBounce Discord IPC disconnected");
        if (ready != null) ready.run();
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) return null;
        return value.codePointCount(0, value.length()) <= 128 ? value
                : value.substring(0, value.offsetByCodePoints(0, 128));
    }

    public static DiscordActivity applyText(DiscordActivity base) {
        var text = lines;
        if (text == null || base == null || (text.state == null && text.details == null)) return base;
        return base.copy(base.type(), base.statusDisplayType(),
                text.state == null ? base.state() : text.state,
                text.details == null ? base.details() : text.details,
                base.startTimestamp(), base.largeImage(), base.smallImage(), base.buttons());
    }
}
