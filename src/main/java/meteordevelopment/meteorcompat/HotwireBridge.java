package meteordevelopment.meteorcompat;

import dev.moon.hotwire.api.ApiStatus;
import dev.moon.hotwire.api.HotwireApi;
import dev.moon.hotwire.api.ModLifecycleListener;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import net.ccbluex.liquidbounce.event.EventListener;
import net.fabricmc.loader.api.FabricLoader;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Loaded only when Hotwire is installed. Fabric owns the classes and entrypoint instances. */
final class HotwireBridge implements ModLifecycleListener, EventListener {
    private final Set<String> pending = new HashSet<>();
    private final HotwireApi api = HotwireApi.getInstance();

    static Runnable install(MeteorCompatAddon owner) {
        var bridge = new HotwireBridge();
        owner.registerListeners(bridge);
        bridge.onTick(() -> bridge.tick(owner));
        var registration = bridge.api.addLifecycleListener(bridge);
        MeteorClient.LOG.info("Listening for Meteor add-ons installed by Hotwire");
        return () -> {
            registration.remove();
            bridge.unregister();
        };
    }

    @Override public void finishStart(List<String> ids, boolean ok) {
        // A later step can roll back the same addition with finishStart(ids, false).
        if (ok) pending.addAll(ids);
        else pending.removeAll(ids);
    }

    @Override public void finishOn(List<String> ids) { pending.addAll(ids); }
    @Override public void finishOff(List<String> ids) { pending.removeAll(ids); }

    private void tick(MeteorCompatAddon owner) {
        if (pending.isEmpty()) return;
        try {
            if (api.getStatus().state() != ApiStatus.State.READY) return;
            var ids = Set.copyOf(pending);
            pending.clear();
            var entries = FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)
                    .stream().filter(entry -> {
                        var id = entry.getProvider().getMetadata().getId();
                        return ids.contains(id) && api.findMod(id).map(mod -> mod.on()).orElse(false);
                    }).toList();
            if (!entries.isEmpty()) owner.startLate(entries);
        } catch (Exception | LinkageError failure) {
            pending.clear();
            BugNotifier.lb("Hotwire", failure);
        }
    }
}
