package meteordevelopment.meteorclient.systems.proxies;

import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorcompat.BugNotifier;
import net.ccbluex.liquidbounce.features.misc.proxy.ProxyManager;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** LB owns routing. Only add-on supplied records are serialized by this system. */
public class Proxies extends System<Proxies> implements Iterable<Proxy> {
    private static final Proxies INSTANCE = new Proxies();
    private final List<Proxy> entries = new ArrayList<>();
    public final Settings settings = new Settings();

    public Proxies() { super(null); }
    @Override public String getName() { return "proxies"; }
    public static Proxies get() { return INSTANCE; }

    private static Proxy display(net.ccbluex.liquidbounce.features.misc.proxy.Proxy proxy, boolean enabled) {
        // LB also accepts HTTP and treats an unspecified protocol as SOCKS5.
        if (proxy.getType() == net.ccbluex.liquidbounce.features.misc.proxy.Proxy.Type.HTTP) return null;
        return new Proxy.Builder().address(proxy.getHost()).port(proxy.getPort())
                .name(proxy.getHost() + ":" + proxy.getPort()).enabled(enabled).build();
    }

    private List<Proxy> view() {
        if (this != INSTANCE || Minecraft.getInstance() == null) return entries;
        var result = new ArrayList<Proxy>();
        try {
            var manager = ProxyManager.INSTANCE;
            var active = manager.getCurrentProxy();
            // The saved list is an internal Kotlin property. Use its public LB config value.
            for (var value : manager.getContainedValues()) {
                if (!value.getName().equals(manager.getName()) || !(value.get() instanceof List<?> list)) continue;
                for (var row : List.copyOf(list)) {
                    if (!(row instanceof net.ccbluex.liquidbounce.features.misc.proxy.Proxy source)) continue;
                    var proxy = display(source, active != null && source.isSameAs(active));
                    if (proxy != null) result.add(proxy);
                }
            }
        } catch (RuntimeException | LinkageError error) {
            BugNotifier.lb("ProxyManager", error);
        }
        for (var entry : entries) if (!result.contains(entry)) result.add(entry);
        return result;
    }

    public boolean add(Proxy proxy) {
        var list = view();
        if (proxy == null || list.contains(proxy)) return false;
        if (list.isEmpty()) proxy.enabled.set(true);
        entries.add(proxy);
        if (proxy.enabled.get()) setEnabled(proxy, true);
        return true;
    }

    public void remove(Proxy proxy) { entries.remove(proxy); }
    public void checkProxies(boolean all) {
        throw new UnsupportedOperationException("Use the LiquidBounce proxy manager for connection tests");
    }
    public boolean isEmpty() { return view().isEmpty(); }
    public int size() { return view().size(); }
    public Proxy getEnabled() {
        if (this == INSTANCE && Minecraft.getInstance() != null) {
            try {
                var current = ProxyManager.INSTANCE.getCurrentProxy();
                if (current != null) return display(current, true);
            } catch (RuntimeException | LinkageError error) {
                BugNotifier.lb("ProxyManager", error);
            }
        }
        for (var entry : entries) if (entry.enabled.get()) return entry;
        return null;
    }
    public void setEnabled(Proxy proxy, boolean enabled) {
        for (var entry : entries) entry.enabled.set(enabled && entry.equals(proxy));
    }

    @Override public Iterator<Proxy> iterator() { return view().iterator(); }
    @Override public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.put("proxies", NbtUtils.listToTag(entries));
        return tag;
    }
    @Override public Proxies fromTag(CompoundTag tag) {
        entries.clear();
        for (var element : tag.getListOrEmpty("proxies")) {
            if (element instanceof CompoundTag row) entries.add(new Proxy(row));
        }
        return this;
    }
}
