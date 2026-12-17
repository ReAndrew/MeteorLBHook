package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Map;
import java.util.regex.Pattern;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Chat output in the shape Meteor addons expect. Colours are approximated with vanilla formatting. */
public final class ChatUtils {
    private static final Map<String, Supplier<Component>> prefixes = new ConcurrentHashMap<>();
    private static final ThreadLocal<String> next = new ThreadLocal<>();

    private static final Pattern MARKUP = Pattern.compile(
            "\\((highlight|default|bold|underline|gray|grey|white|red|green|blue|yellow|orange|pink|cyan|purple|accent)\\)");
    private static Component PREFIX;
    static { init(); }

    private ChatUtils() {}

    public static void init() { PREFIX = getCustomPrefix("Meteor", ChatFormatting.LIGHT_PURPLE); }
    public static Component getMeteorPrefix() { return PREFIX.copy(); }

    public static void registerCustomPrefix(String packageName, Supplier<Component> prefix) {
        prefixes.put(packageName, prefix);
    }

    public static void unregisterCustomPrefix(String packageName) { prefixes.remove(packageName); }

    private static MutableComponent getCustomPrefix(String title, ChatFormatting color) {
        var label = Component.literal(title);
        if (color != null) label.withStyle(color);
        return Component.literal("[").withStyle(ChatFormatting.GRAY).append(label).append("] ");
    }

    public static void sendMsg(int id, String title, ChatFormatting color, Component content) {
        var message = Component.empty().append(prefix());
        if (title != null) message.append(getCustomPrefix(title, color));
        message.append(content);
        var mc = MeteorClient.mc;
        if (mc == null || mc.player == null) return;
        var player = mc.player;
        if (mc.isSameThread()) player.sendSystemMessage(message);
        else mc.execute(() -> {
            if (mc.player == player) player.sendSystemMessage(message);
        });
    }

    public static void sendMsg(int id, String title, ChatFormatting color, ChatFormatting body, String text, Object... args) {
        sendMsg(id, title, color, formatMsg(format(text, args), body));
    }

    public static void sendMsg(int id, String title, ChatFormatting color, String text, ChatFormatting body) {
        sendMsg(id, title, color, formatMsg(text, body));
    }

    public static void sendMsg(int id, ChatFormatting color, String message, Object... args) {
        sendMsg(id, null, null, color, message, args);
    }

    public static void sendMsg(ChatFormatting color, String message, Object... args) {
        sendMsg(0, color, message, args);
    }

    public static void sendMsg(String title, Component message) {
        sendMsg(0, title, ChatFormatting.LIGHT_PURPLE, message);
    }

    public static void sendMsg(Component message) { sendMsg(null, message); }
    public static void sendMsg(String title, String message, Object... args) { infoPrefix(title, message, args); }

    public static void info(String message, Object... args) { infoPrefix(null, message, args); }
    public static void warning(String message, Object... args) { warningPrefix(null, message, args); }
    public static void error(String message, Object... args) { errorPrefix(null, message, args); }

    public static void infoPrefix(String title, String message, Object... args) {
        sendMsg(0, title, ChatFormatting.LIGHT_PURPLE, ChatFormatting.GRAY, message, args);
    }

    public static void warningPrefix(String title, String message, Object... args) {
        sendMsg(0, title, ChatFormatting.LIGHT_PURPLE, ChatFormatting.YELLOW, message, args);
    }

    public static void errorPrefix(String title, String message, Object... args) {
        sendMsg(0, title, ChatFormatting.LIGHT_PURPLE, ChatFormatting.RED, message, args);
    }

    private static MutableComponent formatMsg(String message, ChatFormatting defaultColor) {
        var result = Component.empty();
        var base = defaultColor == null ? Style.EMPTY : Style.EMPTY.applyFormat(defaultColor);
        var style = base;
        var match = MARKUP.matcher(message);
        int from = 0;
        while (match.find()) {
            if (match.start() > from) result.append(Component.literal(message.substring(from, match.start())).setStyle(style));
            style = switch (match.group(1)) {
                case "default" -> base;
                case "bold" -> style.withBold(true);
                case "underline" -> style.withUnderlined(true);
                case "highlight" -> style.withColor(ChatFormatting.WHITE);
                case "grey" -> style.withColor(ChatFormatting.GRAY);
                case "orange" -> style.withColor(ChatFormatting.GOLD);
                case "pink", "accent" -> style.withColor(ChatFormatting.LIGHT_PURPLE);
                case "cyan" -> style.withColor(ChatFormatting.AQUA);
                case "purple" -> style.withColor(ChatFormatting.DARK_PURPLE);
                default -> style.withColor(ChatFormatting.valueOf(match.group(1).toUpperCase(java.util.Locale.ROOT)));
            };
            from = match.end();
        }
        if (from < message.length()) result.append(Component.literal(message.substring(from)).setStyle(style));
        return result;
    }

    public static net.minecraft.network.chat.MutableComponent formatCoords(net.minecraft.world.phys.Vec3 pos) {
        return Component.literal(String.format("(%.0f, %.0f, %.0f)", pos.x, pos.y, pos.z));
    }

    public static void sendPlayerMsg(String message) { sendPlayerMsg(message, true); }

    public static void sendPlayerMsg(String message, boolean addToHistory) {
        var mc = MeteorClient.mc;
        if (message == null || mc.player == null || mc.player.connection == null) return;
        if (addToHistory) mc.gui.hud.getChat().addRecentChat(message);
        if (message.startsWith("/")) mc.player.connection.sendCommand(message.substring(1));
        else mc.player.connection.sendChat(message);
    }

    public static void forceNextPrefixClass(Class<?> klass) {
        next.set(klass.getName());
    }

    private static Component prefix() {
        String caller = next.get();
        next.remove();
        if (prefixes.isEmpty()) return getMeteorPrefix();
        if (caller == null) {
            caller = StackWalker.getInstance().walk(frames -> frames.map(StackWalker.StackFrame::getClassName)
                    .filter(name -> !name.equals(ChatUtils.class.getName())).findFirst().orElse(""));
        }

        String match = null;
        for (String key : prefixes.keySet()) {
            if (caller.startsWith(key) && (match == null || key.length() > match.length())) match = key;
        }
        var supplier = match == null ? null : prefixes.get(match);
        if (supplier != null) {
            try {
                var custom = supplier.get();
                if (custom != null) return custom;
            } catch (RuntimeException | LinkageError error) {
                meteordevelopment.meteorcompat.BugNotifier.report(match + " / prefix", error);
            }
        }
        return getMeteorPrefix();
    }

    static String format(String message, Object... args) {
        String text = message;
        if (args != null && args.length > 0) {
            try {
                text = String.format(text, args);
            } catch (RuntimeException ignored) {
                // addons occasionally pass a pre-formatted string with stray %
            }
        }
        return text;
    }
}
