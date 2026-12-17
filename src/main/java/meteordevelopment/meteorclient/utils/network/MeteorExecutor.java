package meteordevelopment.meteorclient.utils.network;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MeteorExecutor {
    public static ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "Meteor Executor");
        t.setDaemon(true);
        return t;
    });

    public static void init() {}

    public static void execute(Runnable task) { executor.execute(task); }
}
