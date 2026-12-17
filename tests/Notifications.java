package meteordevelopment.meteorcompat;

import net.ccbluex.liquidbounce.event.events.NotificationEvent;
import java.util.concurrent.TimeUnit;

public class Notifications {
    public static void main(String[] args) {
        var failure = new NullPointerException("private details");
        for (int i = 0; i < 100; i++) BugNotifier.report("TestModule", failure);
        BugNotifier.lb("TestModule", failure);
        var first = BugNotifier.next(0);
        assert first.getSeverity() == NotificationEvent.Severity.ERROR;
        assert first.getTitle().equals("MCL Addon Error");
        assert first.getMessage().equals("ERROR: NullPointerException. check logs");
        assert !first.getMessage().contains("private details");
        assert BugNotifier.next(1) == null;
        var second = BugNotifier.next(TimeUnit.SECONDS.toNanos(4));
        assert second.getTitle().equals("MCL LB Error");
        assert second.getMessage().equals(first.getMessage());
        assert BugNotifier.next(TimeUnit.SECONDS.toNanos(8)) == null;
        System.out.println("Notification test passed");
    }
}
