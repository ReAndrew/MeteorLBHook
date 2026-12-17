package meteordevelopment.meteorcompat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Called from the body of every generated stub method (see tools/stublog). Logs each stub once,
 * the first time an add-on actually reaches it, so "does nothing" shows up in latest.log.
 */
public final class StubLog {
    private static final Logger LOG = LoggerFactory.getLogger("meteor-compat");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private StubLog() {}

    public static void hit(String method) {
        if (SEEN.add(method)) LOG.warn("[stub] {} is not implemented in meteor-compat yet, call ignored", method);
    }
}
