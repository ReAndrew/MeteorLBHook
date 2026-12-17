package meteordevelopment.meteorcompat;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.concurrent.TimeUnit;
import net.ccbluex.liquidbounce.event.EventManager;
import net.ccbluex.liquidbounce.event.events.NotificationEvent;
import org.slf4j.LoggerFactory;

/** Collect errors from any thread. Only publish from the game tick when the HUD is available. */
public final class BugNotifier {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("meteor-compat");
    private static final LinkedHashMap<String, Long> recent = new LinkedHashMap<>();
    private record Notice(String title, String kind) {}
    private static final ArrayDeque<Notice> queue = new ArrayDeque<>();
    private static final long REPEAT = TimeUnit.SECONDS.toNanos(60);
    private static final long GAP = TimeUnit.SECONDS.toNanos(4);
    private static long last;
    private static boolean sent;

    private BugNotifier() {}

    public static void report(String context, Throwable error) {
        report("MCL Addon Error", context, error);
    }

    public static void lb(String context, Throwable error) {
        report("MCL LB Error", context, error);
    }

    @SuppressWarnings("removal")
    private static void report(String title, String context, Throwable error) {
        if (error instanceof VirtualMachineError fatal) throw fatal;
        if (error instanceof ThreadDeath fatal) throw fatal;
        String kind = error.getClass().getSimpleName();
        var notice = new Notice(title, kind);
        String key = title + " " + context + " (" + kind + ")";
        synchronized (queue) {
            long now = System.nanoTime();
            Long previous = recent.get(key);
            if (previous != null && now - previous < REPEAT) return;
            recent.putLast(key, now);
            if (recent.size() > 128) recent.pollFirstEntry();
            if (queue.size() < 8 && !queue.contains(notice)) queue.addLast(notice);
        }
        LOG.error("{}: {}", title, context, error);
    }

    static NotificationEvent next(long now) {
        synchronized (queue) {
            if (queue.isEmpty() || (sent && now - last < GAP)) return null;
            last = now;
            sent = true;
            var notice = queue.removeFirst();
            return new NotificationEvent(notice.title(), "ERROR: " + notice.kind() + ". check logs", NotificationEvent.Severity.ERROR);
        }
    }

    static void tick() {
        var event = next(System.nanoTime());
        if (event == null) return;
        try {
            EventManager.INSTANCE.callEvent(event);
        } catch (RuntimeException | LinkageError failure) {
            LOG.warn("LiquidBounce notification failed", failure);
        }
    }
}
