package meteordevelopment.meteorclient.systems.modules;

import meteordevelopment.meteorclient.MeteorClient;
import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.modules.combat.AnchorAura;
import meteordevelopment.meteorclient.systems.modules.combat.Criticals;
import meteordevelopment.meteorclient.systems.modules.combat.CrystalAura;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.systems.modules.misc.BetterChat;
import meteordevelopment.meteorclient.systems.modules.misc.DiscordPresence;
import meteordevelopment.meteorclient.systems.modules.misc.InventoryTweaks;
import meteordevelopment.meteorclient.systems.modules.movement.Anchor;
import meteordevelopment.meteorclient.systems.modules.movement.Blink;
import meteordevelopment.meteorclient.systems.modules.movement.Flight;
import meteordevelopment.meteorclient.systems.modules.movement.NoFall;
import meteordevelopment.meteorclient.systems.modules.movement.elytrafly.ElytraFly;
import meteordevelopment.meteorclient.systems.modules.player.AntiHunger;
import meteordevelopment.meteorclient.systems.modules.misc.Notebot;
import meteordevelopment.meteorclient.systems.modules.player.AutoEat;
import meteordevelopment.meteorclient.systems.modules.player.ChestSwap;
import meteordevelopment.meteorclient.systems.modules.player.Reach;
import meteordevelopment.meteorclient.systems.modules.render.ESP;
import meteordevelopment.meteorclient.systems.modules.render.BetterTooltips;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.systems.modules.render.NoRender;
import meteordevelopment.meteorclient.systems.modules.render.WaypointsModule;
import meteordevelopment.meteorclient.systems.modules.render.ItemHighlight;
import meteordevelopment.meteorclient.systems.modules.render.Nametags;
import meteordevelopment.meteorclient.systems.modules.render.Tracers;
import meteordevelopment.meteorclient.systems.modules.render.blockesp.BlockESP;
import meteordevelopment.meteorclient.systems.modules.world.PacketMine;
import meteordevelopment.meteorclient.systems.modules.world.Timer;
import meteordevelopment.meteorcompat.MeteorCompatAddon;
import net.ccbluex.liquidbounce.features.module.ClientModule;
import net.ccbluex.liquidbounce.features.module.ModuleManager;
import meteordevelopment.meteorcompat.SettingBridge;
import com.mojang.datafixers.util.Pair;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The Meteor module registry. Every added module is registered into LiquidBounce. */
public class Modules extends System<Modules> {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("meteor-compat");
    private static final List<Category> CATEGORIES = new ArrayList<>();
    private static Modules instance;

    private final Map<Class<? extends Module>, Module> moduleInstances = new LinkedHashMap<>();
    private final Map<Class<? extends Module>, Module> builtins = new HashMap<>();
    private final Map<String, Module> nativeViews = new HashMap<>();
    private final Map<Category, List<Module>> groups = new LinkedHashMap<>();
    private Module moduleToBind;
    private boolean awaitingKeyRelease;

    public Modules() {
        super("modules");
    }

    public static Modules get() {
        if (instance == null) instance = new Modules();
        return instance;
    }

    @Override
    public void init() {}

    public static void registerCategory(Category category) {
        if (!CATEGORIES.contains(category)) CATEGORIES.add(category);
        meteordevelopment.meteorcompat.CompatCategories.get(category);
    }

    public static Iterable<Category> loopCategories() {
        return CATEGORIES;
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> klass) {
        Module module = moduleInstances.get(klass);
        if (module == null) module = builtin(klass);
        return (T) module;
    }

    /** These adapters do not register duplicate modules. LiquidBounce owns their state. */
    private static final Map<Class<? extends Module>, String> LB_EQUIVALENT = Map.ofEntries(
            Map.entry(Flight.class, "Fly"),
            Map.entry(NoFall.class, "NoFall"),
            Map.entry(AntiHunger.class, "AntiHunger"),
            Map.entry(Timer.class, "Timer"),
            Map.entry(KillAura.class, "KillAura"),
            Map.entry(Freecam.class, "FreeCam"),
            Map.entry(Criticals.class, "Criticals"),
            Map.entry(Blink.class, "Blink"),
            Map.entry(ElytraFly.class, "ElytraFly"),
            Map.entry(InventoryTweaks.class, "BetterInventory"),
            Map.entry(NoRender.class, "AntiBlind"),
            Map.entry(ESP.class, "ESP"),
            Map.entry(Nametags.class, "Nametags"),
            Map.entry(Tracers.class, "Tracers"),
            Map.entry(BlockESP.class, "BlockESP"),
            Map.entry(PacketMine.class, "PacketMine"),
            Map.entry(Anchor.class, "Anchor"),
            Map.entry(Reach.class, "Reach"),
            Map.entry(BetterChat.class, "BetterChat"),
            Map.entry(Notebot.class, "Notebot"),
            Map.entry(CrystalAura.class, "CrystalAura"),
            Map.entry(AnchorAura.class, "AnchorAura"),
            Map.entry(ChestSwap.class, "ElytraSwap"));

    private Module builtin(Class<? extends Module> klass) {
        if (!klass.getName().startsWith("meteordevelopment.meteorclient.systems.modules.")) return null;
        if (builtins.containsKey(klass)) return builtins.get(klass);
        Module made = null;
        try {
            made = klass.getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            Throwable c = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            LOG.warn("No stand-in for built-in module {}: {}", klass.getSimpleName(), c.toString(), c);
        }
        if (made != null) {
            String lb = LB_EQUIVALENT.get(klass);
            if (lb != null) made.attachProxy(ModuleManager.INSTANCE.get(lb));
        }
        builtins.put(klass, made);
        return made;
    }

    public void refreshBuiltins() {
        for (Module m : builtins.values()) {
            if (m != null) {
                try { m.refreshProxy(); } catch (Throwable t) { meteordevelopment.meteorcompat.BugNotifier.report(m.name + " / обновление", t); }
            }
        }
    }

    public <T extends Module> Optional<T> getOptional(Class<T> klass) {
        return Optional.ofNullable(get(klass));
    }

    private static String key(String name) {
        return name.replace("-", "").replace(" ", "");
    }

    public Module get(String name) {
        if (name == null || name.isBlank()) return null;
        for (var module : moduleInstances.values()) {
            if (module.name.equalsIgnoreCase(name) || module.title.equalsIgnoreCase(name)) return module;
        }
        for (var module : moduleInstances.values()) {
            for (var alias : module.aliases) if (name.equalsIgnoreCase(alias)) return module;
        }

        String query = key(name);
        if (query.isEmpty()) return null;
        if (query.equalsIgnoreCase("DiscordPresence")) return get(DiscordPresence.class);
        if (query.equalsIgnoreCase("Waypoints")) return get(WaypointsModule.class);
        if (query.equalsIgnoreCase("ItemHighlight")) return get(ItemHighlight.class);
        if (query.equalsIgnoreCase("BetterTooltips")) return get(BetterTooltips.class);
        // AutoEat is a sub-group of SmartEat. Binding it to the parent would change unrelated settings.
        if (query.equalsIgnoreCase("AutoEat")) return get(AutoEat.class);
        var manager = ModuleManager.INSTANCE;
        var target = manager.get(query);
        if (target == null) {
            for (var candidate : manager) {
                if (candidate.getAliases().stream().anyMatch(query::equalsIgnoreCase)) {
                    target = candidate;
                    break;
                }
            }
        }
        if (target instanceof Module addon) return addon;
        for (var entry : LB_EQUIVALENT.entrySet()) {
            if (entry.getKey().getSimpleName().equalsIgnoreCase(query)
                    || target != null && entry.getValue().equalsIgnoreCase(target.getName())) return get(entry.getKey());
        }
        if (target == null) return null;

        // A lookup must never register a second module or a second set of controls.
        var view = nativeViews.get(target.getName());
        if (view == null || view.proxy != target) {
            view = new Module(new Category(target.getCategory().getTag()), target.getName(),
                    target.getName(), target.getAliases().toArray(String[]::new)) {};
            view.attachProxy(target);
            nativeViews.put(target.getName(), view);
        }
        return view;
    }

    public boolean isActive(Class<? extends Module> klass) {
        Module module = get(klass);
        return module != null && module.isActive();
    }

    public List<Module> getGroup(Category category) {
        return groups.computeIfAbsent(category, c -> new ArrayList<>());
    }

    public Collection<Module> getAll() {
        return moduleInstances.values();
    }

    public int getCount() {
        return moduleInstances.size();
    }

    public Collection<Module> getActive() {
        return moduleInstances.values().stream().filter(Module::isActive).toList();
    }

    public void add(Module module) {
        if (module == null) return;
        if (moduleInstances.putIfAbsent(module.getClass(), module) != null) {
            MeteorClient.LOG.warn("Module {} is already registered", module.getClass().getName());
            return;
        }

        groups.computeIfAbsent(module.category, c -> new ArrayList<>()).add(module);
        MeteorClient.LOG.info("Registering Meteor module {}", module.name);

        SettingBridge.attach(module);
        meteordevelopment.meteorcompat.WidgetBridge.attach(module);
        MeteorCompatAddon.registerModule(module);
        module.attachLifecycle();
    }

    public void worldChanged(boolean ready) {
        if (!ready) setModuleToBind(null);
        for (var module : List.copyOf(getAll())) module.syncLifecycle(ready);
    }

    public void stop() {
        setModuleToBind(null);
        for (var module : List.copyOf(getAll())) module.stopCallbacks();
    }

    public void setModuleToBind(Module module) {
        if (moduleToBind == null && module != null) MeteorClient.EVENT_BUS.subscribe(this);
        if (moduleToBind != null && module == null) MeteorClient.EVENT_BUS.unsubscribe(this);
        moduleToBind = module;
        if (module == null) awaitingKeyRelease = false;
    }

    public void awaitKeyRelease() {
        awaitingKeyRelease = true;
    }

    public boolean isBinding() {
        return moduleToBind != null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void captureKey(KeyInputEvent event) {
        if (event.action != KeyAction.Release) return;
        if (awaitingKeyRelease) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)
                awaitingKeyRelease = false;
            return;
        }
        if (capture(true, event.key(), event.modifiers())) event.cancel();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private void captureMouse(MouseClickEvent event) {
        if (event.action == KeyAction.Release && !awaitingKeyRelease && capture(false, event.button(), 0))
            event.cancel();
    }

    private boolean capture(boolean keyboard, int value, int modifiers) {
        if (moduleToBind == null) return false;
        var keys = moduleToBind.keybind;
        boolean reset = keyboard && value == InputConstants.KEY_ESCAPE;
        if (!reset && !keys.canBindTo(keyboard, value, modifiers)) return false;
        setModuleToBind(null);
        if (reset) keys.reset();
        else keys.set(keyboard, value, modifiers);
        return true;
    }

    public void disableAll() {
        for (Module module : new ArrayList<>(moduleInstances.values())) module.disable();
    }

    public void sortModules() {
        for (List<Module> group : groups.values()) group.sort(Comparator.comparing(module -> module.title));
    }

    public List<Pair<Module, String>> searchTitles(String text) {
        if (text == null || text.isBlank()) return List.of();
        String query = text.toLowerCase(Locale.ROOT);
        List<Pair<Module, String>> result = new ArrayList<>();

        for (Module module : moduleInstances.values()) {
            if (module.title.toLowerCase(Locale.ROOT).contains(query)) {
                result.add(new Pair<>(module, module.title));
                continue;
            }
            for (String alias : module.aliases) {
                if (alias.toLowerCase(Locale.ROOT).contains(query)) {
                    result.add(new Pair<>(module, alias));
                    break;
                }
            }
        }

        return result;
    }

    public Set<Module> searchSettingTitles(String text) {
        if (text == null || text.isBlank()) return Set.of();
        String query = text.toLowerCase(Locale.ROOT);
        Set<Module> result = new LinkedHashSet<>();

        for (Module module : moduleInstances.values()) {
            outer:
            for (SettingGroup group : module.settings) {
                for (Setting<?> setting : group) {
                    if (setting.name.toLowerCase(Locale.ROOT).contains(query)) {
                        result.add(module);
                        break outer;
                    }
                }
            }
        }

        return result;
    }

    @Override
    public CompoundTag toTag() {
        var tag = new CompoundTag();
        var entries = new ListTag();
        for (Module module : List.copyOf(getAll())) {
            if (!module.serialize) continue;
            var entry = module.toTag();
            if (entry != null) entries.add(entry);
        }
        tag.put("modules", entries);
        return tag;
    }

    @Override
    public Modules fromTag(CompoundTag tag) {
        // Add-ons can redirect this lookup to migrate renamed modules. Native LB modules
        // also have aliases in get(String), but belong exclusively to the LB profile.
        for (var entry : tag.getListOrEmpty("modules")) {
            if (!(entry instanceof CompoundTag data)) continue;
            Module module = get(data.getStringOr("name", ""));
            if (module == null || !module.serialize || moduleInstances.get(module.getClass()) != module) continue;
            module.fromTag(data);
        }
        return this;
    }
}
