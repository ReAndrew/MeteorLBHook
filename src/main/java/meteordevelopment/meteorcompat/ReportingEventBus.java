package meteordevelopment.meteorcompat;

import meteordevelopment.orbit.EventBus;
import meteordevelopment.orbit.ICancellable;

/** Orbit dispatches cancellable and ordinary events via separate overloads. */
public final class ReportingEventBus extends EventBus {
    @Override public <T> T post(T event) {
        try { return super.post(event); }
        catch (Exception | LinkageError failure) {
            BugNotifier.report(event.getClass().getSimpleName(), failure);
            return event;
        }
    }
    @Override public <T extends ICancellable> T post(T event) {
        try { return super.post(event); }
        catch (Exception | LinkageError failure) {
            BugNotifier.report(event.getClass().getSimpleName(), failure);
            return event;
        }
    }
}
