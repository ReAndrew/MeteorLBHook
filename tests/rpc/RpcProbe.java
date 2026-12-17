import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import meteordevelopment.discordipc.DiscordIPC;
import meteordevelopment.discordipc.RichPresence;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.meteor.ModuleBindChangedEvent;
import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.DiscordPresence;
import meteordevelopment.meteorcompat.PresenceBridge;
import meteordevelopment.meteorcompat.WidgetBridge;
import net.ccbluex.discordipc.*;
import net.ccbluex.liquidbounce.config.ConfigSystem;
import net.ccbluex.liquidbounce.config.gson.GsonInstanceKt;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalSettingsRichPresence;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.ccbluex.liquidbounce.utils.input.InputBind;
import net.minecraft.client.KeyMapping;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

/** Runs in Knot, with real LB and Numby mixins and a local, in-memory Discord transport. */
public class RpcProbe {
    private static class Pipe implements DiscordIpcTransport {
        final List<DiscordIpcFrame> frames = new CopyOnWriteArrayList<>();
        final CountDownLatch closed = new CountDownLatch(1);
        boolean handshake = true;
        public boolean isOpen() { return closed.getCount() > 0; }
        public void close() { closed.countDown(); }
        public void write(DiscordIpcFrame frame) { frames.add(frame); }
        public DiscordIpcFrame read() {
            if (handshake) {
                handshake = false;
                var ready = new JsonObject();
                ready.addProperty("cmd", "DISPATCH");
                ready.addProperty("evt", "READY");
                return new DiscordIpcFrame(DiscordIpcFrame.Opcode.FRAME, ready);
            }
            try { closed.await(); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            return new DiscordIpcFrame(DiscordIpcFrame.Opcode.CLOSE, new JsonObject());
        }
        JsonObject latest() {
            return frames.getLast().payload().getAsJsonObject("args").getAsJsonObject("activity");
        }
    }

    private static Value<?> get(ValueGroup group, String name) {
        return Arrays.stream(group.getContainedValues()).filter(v -> v.getName().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError("Missing " + name));
    }

    private static JsonObject setting(JsonObject parent, String name, String type) {
        var child = parent.getAsJsonArray("value").asList().stream()
                .map(v -> v.getAsJsonObject()).filter(v -> name.equals(v.get("name").getAsString()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing " + name + " in " + parent));
        assert child.get("valueType").getAsString().equals(type) : child;
        return child;
    }

    private static void checkTheme(ValueGroup host, boolean numby) {
        var config = ConfigSystem.INSTANCE;
        var interop = GsonInstanceKt.getInteropGson();
        var settings = config.serializeValueGroup(host, interop);
        var controls = setting(settings, "Meteor", "TOGGLEABLE");
        var enabled = setting(controls, "Enabled", "BOOLEAN");
        assert controls.getAsJsonArray("value").get(0) == enabled;
        assert !enabled.get("value").getAsBoolean();
        for (int line = 1; line <= 2; line++) {
            var prefix = "line-" + line + "-";
            setting(controls, prefix + "messages", "MUTABLE_LIST");
            setting(controls, prefix + "select-mode", "CHOOSE");
            setting(controls, prefix + "update-delay", "INT");
        }
        if (numby) setting(controls, "numby-details", "BOOLEAN");
        assert !controls.toString().contains("numby-image");
        var delay = setting(controls, "line-1-update-delay", "INT");
        int original = delay.get("value").getAsInt();
        delay.addProperty("value", 35);
        config.deserializeValueGroup(host, settings.toString(), GsonInstanceKt.getFileGson());
        assert get((ValueGroup) get(host, "Meteor"), "line-1-update-delay").get().equals(35);
        delay.addProperty("value", original);
        config.deserializeValueGroup(host, settings);
        System.out.println("ClickGUI RichPresence round trip passed");
    }

    private static KeyInputEvent release(int code, int modifiers) {
        return KeyInputEvent.get(new net.minecraft.client.input.KeyEvent(code, 0, modifiers), KeyAction.Release);
    }

    private static void checkModuleBinds() {
        var module = new meteordevelopment.meteorclient.systems.modules.Module(
                meteordevelopment.meteorcompat.StandIns.CATEGORY, "test-binds", "Fixture") {};
        var registry = Modules.get();
        var keyboard = Keybind.fromKeys(InputConstants.KEY_G, InputConstants.MOD_CONTROL | InputConstants.MOD_ALT);
        var mouse = Keybind.fromButton(InputConstants.MOUSE_BUTTON_MIDDLE);
        var observer = new Object() {
            int updates;
            @meteordevelopment.orbit.EventHandler
            private void changed(ModuleBindChangedEvent event) { if (event.module == module) updates++; }
        };
        MeteorClient.EVENT_BUS.subscribe(observer);
        try {
            module.keybind.set(keyboard);
            assert module.getBind().boundKey().equals(keyboard.key) : "Meteor bind did not reach LB";
            assert module.getBind().modifiers().equals(Set.of(InputBind.Modifier.CONTROL, InputBind.Modifier.ALT));
            module.keybind.set(module.keybind);
            module.keybind.copy().reset();
            assert module.keybind.equals(keyboard) && observer.updates == 1;
            module.getBindValue().set(new InputBind(mouse.key, InputBind.BindAction.HOLD, Set.of()));
            assert module.keybind.equals(mouse) && module.toggleOnBindRelease && observer.updates == 2;
            module.keybind.fromTag(keyboard.toTag());
            assert module.getBind().boundKey().equals(keyboard.key) && module.getBind().action() == InputBind.BindAction.HOLD;
            module.getBindValue().set(new InputBind(mouse.key, InputBind.BindAction.SMART, Set.of()));
            assert !module.toggleOnBindRelease && module.getBind().action() == InputBind.BindAction.SMART;
            registry.setModuleToBind(module);
            registry.awaitKeyRelease();
            assert !MeteorClient.EVENT_BUS.post(release(InputConstants.KEY_G, 0)).isCancelled();
            assert !MeteorClient.EVENT_BUS.post(release(InputConstants.KEY_RETURN, 0)).isCancelled();
            assert registry.isBinding() && module.keybind.equals(mouse);
            var input = new net.ccbluex.liquidbounce.event.events.KeyboardKeyEvent(keyboard.key, 'g',
                    InputConstants.KEY_G, InputConstants.RELEASE, InputConstants.MOD_CONTROL | InputConstants.MOD_ALT, null);
            net.ccbluex.liquidbounce.event.EventManager.INSTANCE.callEvent(input);
            assert !registry.isBinding() && module.keybind.equals(keyboard);
            assert module.getBind().action() == InputBind.BindAction.SMART && observer.updates == 5;
            registry.setModuleToBind(module);
            var button = new net.minecraft.client.input.MouseButtonInfo(InputConstants.MOUSE_BUTTON_MIDDLE, 0);
            var event = MouseClickEvent.get(new net.minecraft.client.input.MouseButtonEvent(0, 0, button), KeyAction.Release);
            assert MeteorClient.EVENT_BUS.post(event).isCancelled() && module.keybind.equals(mouse);
            registry.setModuleToBind(module);
            assert MeteorClient.EVENT_BUS.post(release(InputConstants.KEY_ESCAPE, 0)).isCancelled();
            assert !module.keybind.isSet() && module.getBind().isUnbound() && observer.updates == 7;
        } finally {
            registry.setModuleToBind(null);
            MeteorClient.EVENT_BUS.unsubscribe(observer);
        }
        System.out.println("Module keybind and capture round trip passed");
    }

    private static final class ProbeEvent {}

    private static class LifecycleModule extends meteordevelopment.meteorclient.systems.modules.Module {
        int starts, stops, events;
        LifecycleModule(String name, boolean menu) {
            super(meteordevelopment.meteorcompat.StandIns.CATEGORY, name, "Lifecycle test");
            runInMainMenu = menu;
        }
        @Override public void onActivate() { starts++; }
        @Override public void onDeactivate() { stops++; }
        @meteordevelopment.orbit.EventHandler
        private void event(ProbeEvent event) { events++; }
        @meteordevelopment.orbit.EventHandler
        private void wheel(meteordevelopment.meteorclient.events.meteor.MouseScrollEvent event) { event.cancel(); }
    }

    private static void checkLifecycle(net.minecraft.client.Minecraft mc) throws Exception {
        var registry = Modules.get();
        var menu = new LifecycleModule("menu-probe", true) {};
        var world = new LifecycleModule("world-probe", false);
        registry.add(menu);
        registry.add(world);
        var events = net.ccbluex.liquidbounce.event.EventManager.INSTANCE;
        menu.enable();
        world.enable();
        var scroll = new net.ccbluex.liquidbounce.event.events.MouseScrollEvent(0, 1);
        events.callEvent(scroll);
        assert scroll.isCancelled();
        MeteorClient.EVENT_BUS.post(new ProbeEvent());
        assert menu.starts == 1 && menu.events == 1 : "menu module stayed inactive";
        assert world.starts == 0 && world.isActive() && world.events == 0 : "world module ran in menu";
        for (int i = 1; i <= 2; i++) {
            mc.level = testLevel();
            events.callEvent(new net.ccbluex.liquidbounce.event.events.WorldChangeEvent(mc.level));
            assert world.starts == i - 1 : "started before player was ready";
            createPlayer(mc);
            events.callEvent(net.ccbluex.liquidbounce.event.events.GameTickEvent.INSTANCE);
            world.onToggled(true); // LB replays enabled configuration on first entry.
            menu.onToggled(true);
            MeteorClient.EVENT_BUS.post(new ProbeEvent());
            assert menu.starts == 1 && world.starts == i && world.events == i : "double activation or subscription";
            events.callEvent(new net.ccbluex.liquidbounce.event.events.WorldChangeEvent(null));
            mc.player = null;
            mc.level = null;
            MeteorClient.EVENT_BUS.post(new ProbeEvent());
            assert world.getEnabled() && world.stops == i && world.events == i : "world listener leaked";
            assert menu.stops == 0 && menu.events == 1 + 2 * i : "menu listener lost";
        }
        menu.disable();
        world.disable();
        MeteorClient.EVENT_BUS.post(new ProbeEvent());
        assert menu.stops == 1 && menu.events == 5 && world.stops == 2 && !world.isActive();
        var single = new LifecycleModule("one-shot", true) {
            @Override public void onActivate() { super.onActivate(); toggle(); }
        };
        registry.add(single);
        single.enable();
        assert single.starts == 1 && single.stops == 1 && !single.getEnabled() && !single.isActive();
        System.out.println("Menu and repeated world lifecycle round trip passed");
    }

    private static void checkWidgets() {
        var theme = GuiThemes.get();
        var list = theme.verticalList();
        list.add(theme.label("Message"));
        var text = list.add(theme.textBox("original")).widget();
        var choice = list.add(theme.dropdown(new String[]{"One", "Two"}, "One")).widget();
        var pos = list.add(theme.blockPosEdit(net.minecraft.core.BlockPos.ZERO)).widget();
        int[] edits = {0, 0};
        pos.action = () -> edits[0]++;
        pos.actionOnRelease = () -> edits[1]++;
        var keyboard = Keybind.fromKeys(InputConstants.KEY_G, InputConstants.MOD_CONTROL | InputConstants.MOD_ALT);
        var mouse = Keybind.fromButton(InputConstants.MOUSE_BUTTON_MIDDLE);
        var originalKey = keyboard.copy();
        var originalMouse = mouse.copy();
        list.add(theme.keybind(keyboard));
        list.add(theme.keybind(mouse));
        var button = list.add(theme.button("Run")).widget();
        int[] clicks = {0};
        button.action = () -> clicks[0]++;
        var parent = new ValueGroup("Example");
        parent.tree(WidgetBridge.group("Widgets", list, Runnable::run));
        var config = ConfigSystem.INSTANCE;
        var interop = GsonInstanceKt.getInteropGson();
        var file = GsonInstanceKt.getFileGson();
        var request = config.serializeValueGroup(parent, interop);
        var widgets = setting(request, "Widgets", "CONFIGURABLE");
        setting(widgets, "Message", "TEXT").addProperty("value", "edited");
        setting(widgets, "Choice", "CHOOSE").addProperty("value", "Two");
        var first = setting(widgets, "Keybind", "BIND");
        var second = setting(widgets, "Keybind 2", "BIND");
        var previous = first.get("value");
        first.add("value", second.get("value"));
        second.add("value", previous);
        setting(widgets, "Position", "VECTOR3_I").getAsJsonObject("value").addProperty("x", -21);
        setting(widgets, "Run", "BOOLEAN").addProperty("value", true);
        config.deserializeValueGroup(parent, request.toString(), file);
        assert clicks[0] == 1 : "ClickGUI button was ignored";
        assert text.get().equals("edited") && choice.get().equals("Two");
        assert pos.get().equals(new net.minecraft.core.BlockPos(-21, 0, 0));
        var x = (meteordevelopment.meteorclient.gui.widgets.input.WTextBox)pos.cells.getFirst().widget();
        assert x.get().equals("-21") && edits[0] == 1 && edits[1] == 1;
        x.set("2147483648");
        x.setFocused(false);
        assert x.get().equals("-21") && edits[0] == 1 && edits[1] == 1;
        x.set("-55");
        x.setFocused(false);
        assert pos.get().getX() == -55 && edits[0] == 2 && edits[1] == 2;
        x.set("***");
        var masked = get(WidgetBridge.group("Hidden", pos, Runnable::run), "Position");
        assert masked.get().equals("***") : "masked coordinates were serialized";
        assert keyboard.equals(originalMouse) && mouse.equals(originalKey) : widgets;
        var response = setting(config.serializeValueGroup(parent, interop), "Widgets", "CONFIGURABLE");
        assert setting(response, "Run", "BOOLEAN").get("value").getAsBoolean();
        config.deserializeValueGroup(parent, request.toString(), file);
        assert clicks[0] == 1 : "replayed button on duplicate panel submission";
        var saved = config.serializeValueGroup(parent, file);
        assert !saved.toString().contains("Run") && !saved.toString().contains("edited") : saved;
        config.deserializeValueGroup(parent, saved);
        assert clicks[0] == 1;
        setting(widgets, "Run", "BOOLEAN").addProperty("value", false);
        widgets.remove("valueType");
        config.deserializeValueGroup(parent, request);
        assert clicks[0] == 1;
        System.out.println("ClickGUI widget round trip passed");
    }

    private static void checkNumbyTab(net.minecraft.client.Minecraft minecraft) throws Exception {
        var tabs = (ValueGroup)get(GlobalManager.INSTANCE, "Meteor Tabs");
        var config = ConfigSystem.INSTANCE;
        var response = config.serializeValueGroup(tabs, GsonInstanceKt.getInteropGson());
        var quick = setting(response, "Quick Settings", "CONFIGURABLE");
        var names = List.of("Toggle HUD", "Toggle Pause on Lost Focus", "Toggle Skip Multiplayer Warning",
                "Toggle Smooth Camera", "Toggle Advanced Tooltips", "Normal", "Command", "Hidden");
        assert quick.getAsJsonArray("value").size() == names.size() : quick;
        for (var name : names) assert !setting(quick, name, "BOOLEAN").get("value").getAsBoolean();
        assert !minecraft.options.smoothCamera;
        setting(quick, "Toggle Smooth Camera", "BOOLEAN").addProperty("value", true);
        config.deserializeValueGroup(tabs, response.toString(), GsonInstanceKt.getFileGson());
        assert minecraft.options.smoothCamera;
        var updated = config.serializeValueGroup(tabs, GsonInstanceKt.getInteropGson());
        var updatedTab = setting(updated, "Quick Settings", "CONFIGURABLE");
        assert setting(updatedTab, "Toggle Smooth Camera", "BOOLEAN").get("value").getAsBoolean();
        config.deserializeValueGroup(tabs, updated);
        assert minecraft.options.smoothCamera;
        setting(updatedTab, "Toggle Smooth Camera", "BOOLEAN").addProperty("value", false);
        config.deserializeValueGroup(tabs, updated);
        assert !minecraft.options.smoothCamera;
        assert !config.serializeValueGroup(tabs, GsonInstanceKt.getFileGson()).toString().contains("Toggle HUD");
        System.out.println("Numby Quick Settings round trip passed");
    }

    private static void createPlayer(net.minecraft.client.Minecraft minecraft) throws Exception {
        minecraft.player = empty(net.minecraft.client.player.LocalPlayer.class);
        var entity = net.minecraft.world.entity.Entity.class;
        var spawn = new net.minecraft.core.BlockPos(5, 64, -2);
        setField(entity, minecraft.player, "blockPosition", spawn);
        setField(entity, minecraft.player, "position", net.minecraft.world.phys.Vec3.atBottomCenterOf(spawn));
        setField(entity, minecraft.player, "deltaMovement", net.minecraft.world.phys.Vec3.ZERO);
        setField(entity, minecraft.player, "bb", new net.minecraft.world.phys.AABB(spawn));
        setField(entity, minecraft.player, "level", minecraft.level);
        setField(net.minecraft.world.entity.player.Player.class, minecraft.player, "inventory",
                new net.minecraft.world.entity.player.Inventory(minecraft.player, new net.minecraft.world.entity.EntityEquipment()));
    }

    private static void checkWorldWidgets(net.minecraft.client.Minecraft minecraft, boolean meteorist) throws Exception {
        var config = ConfigSystem.INSTANCE;
        var interop = GsonInstanceKt.getInteropGson();
        minecraft.level = testLevel();
        createPlayer(minecraft);
        WidgetBridge.tick();
        WidgetBridge.tick();
        var supported = new HashSet<>(Files.readAllLines(Path.of("theme-types.txt")));
        var unsupported = new ArrayList<String>();
        var missing = new ArrayList<String>();
        int bound = 0;
        int visible = 0;
        for (var module : Modules.get().getAll()) {
            var names = new HashSet<String>();
            for (var value : module.getContainedValues()) names.add(value.getName());
            names.remove("enabled");
            for (var group : module.settings) for (var setting : group) {
                var qualified = group.name.toLowerCase(Locale.ROOT).replace(' ', '-') + "-" + setting.name;
                if (names.remove(setting.name) || names.remove(qualified)) bound++;
                else missing.add(module.name + "/" + setting.name + " " + setting.getClass().getSimpleName());
            }
            var settings = config.serializeValueGroup(module, interop);
            visible += checkControls(settings, supported, unsupported);
            config.deserializeValueGroup(module, settings.toString(), GsonInstanceKt.getFileGson());
            var after = config.serializeValueGroup(module, interop);
            assert after.equals(settings) : "ClickGUI changed an untouched module " + module.name;
        }
        if (meteorist || Modules.get().getCount() > test.mcl.AddonVersions.MCL_MODULES) {
            var tabs = (ValueGroup) get(GlobalManager.INSTANCE, "Meteor Tabs");
            visible += checkControls(config.serializeValueGroup(tabs, interop), supported, unsupported);
        }
        assert unsupported.isEmpty() : unsupported;
        System.out.println("ClickGUI bound " + bound + " module settings, missing " + missing);
        assert missing.isEmpty() : missing;
        System.out.println("ClickGUI checked " + visible + " controls");
        if (meteorist) {
            var instructions = Modules.get().get("instructions");
            var debug = (meteordevelopment.meteorclient.settings.BoolSetting) instructions.settings.get("print-debug-info");
            var control = get(instructions, "print-debug-info");
            assert control.getKey() != null && !control.getKey().isBlank() : "late LB key";
            debug.set(true);
            assert Boolean.TRUE.equals(control.get()) : "add-on edit was lost by ClickGUI";
            var debugConfig = config.serializeValueGroup(instructions, GsonInstanceKt.getFileGson());
            debug.reset();
            assert Boolean.FALSE.equals(control.get()) : "add-on reset was lost by ClickGUI";
            config.deserializeValueGroup(instructions, debugConfig);
            assert debug.get() : "LB failed to restore an add-on edit";
            debug.reset();
            var walker = Modules.get().get("walkerist");
            var settings = config.serializeValueGroup(walker, interop);
            var group = setting(settings, "Meteor Widgets", "CONFIGURABLE");
            setting(group, "Position", "VECTOR3_I");
            setting(group, "Add", "BOOLEAN");
            var tabs = (ValueGroup) get(GlobalManager.INSTANCE, "Meteor Tabs");
            var bindings = setting(config.serializeValueGroup(tabs, interop), "Keybinds", "CONFIGURABLE");
            setting(bindings, "show-meteor-binds", "BOOLEAN");
            setting(bindings, "show-minecraft-binds", "BOOLEAN");
        }
        checkNavigation();
        minecraft.player = null;
        minecraft.level = null;
        WidgetBridge.tick();
        for (var module : Modules.get().getAll())
            assert Arrays.stream(module.getContainedValues()).noneMatch(v -> v.getName().equals("Meteor Widgets"));
        System.out.println("World widgets and module settings round trip passed");
    }

    private static void checkNavigation() {
        var path = meteordevelopment.meteorclient.pathing.PathManagers.get();
        var walk = net.ccbluex.liquidbounce.features.module.modules.player.ModuleAutoWalk.INSTANCE;
        var target = new net.minecraft.core.BlockPos(1, 72, -3);
        assert !walk.getEnabled() && !path.isPathing();
        path.moveTo(target);
        assert path.isPathing() && walk.getEnabled();
        path.pause();
        assert !walk.getEnabled();
        path.resume();
        assert path.isPathing() && walk.getEnabled();
        path.stop();
        assert !path.isPathing() && !walk.getEnabled();
        walk.goTo(net.minecraft.world.phys.Vec3.atCenterOf(target));
        path.moveTo(target.above());
        assert !path.isPathing();
        path.stop();
        assert walk.getEnabled();
        walk.setEnabled(false);
        path.moveTo(target);
        walk.goTo(net.minecraft.world.phys.Vec3.atCenterOf(target.above()));
        assert !path.isPathing();
        path.stop();
        assert walk.getEnabled();
        walk.setEnabled(false);
        System.out.println("LB AutoWalk ownership round trip passed");
    }

    private static int checkControls(JsonObject group, Set<String> supported, List<String> unsupported) {
        int count = 0;
        var seen = new HashSet<String>();
        for (var child : group.getAsJsonArray("value")) {
            var entry = child.getAsJsonObject();
            var name = entry.get("name").getAsString();
            String type = entry.get("valueType").getAsString();
            assert seen.add(name) : group.get("name") + " duplicated " + name;
            if (!supported.contains(type)) unsupported.add(group.get("name") + "/" + name + " " + type);
            if (type.equals("CONFIGURABLE") || type.equals("TOGGLEABLE"))
                count += checkControls(entry, supported, unsupported);
            else count++;
        }
        return count;
    }

    private static net.minecraft.client.multiplayer.ClientLevel testLevel() throws Exception {
        var level = empty(net.minecraft.client.multiplayer.ClientLevel.class);
        var data = new net.minecraft.client.multiplayer.ClientLevel.ClientLevelData(
                net.minecraft.world.Difficulty.PEACEFUL, false, false);
        setField(level.getClass(), level, "clientLevelData", data);
        setField(level.getClass(), level, "players", new ArrayList<>());
        setField(net.minecraft.world.level.Level.class, level, "levelData", data);
        return level;
    }

    private static void setField(Class<?> type, Object instance, String name, Object value) throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }

    // A headless probe has no window or GPU. Only the empty main-menu fields are needed.
    private static <T> T empty(Class<T> type) throws Exception {
        var unsafe = Class.forName("sun.misc.Unsafe");
        var instance = unsafe.getDeclaredField("theUnsafe");
        instance.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(instance.get(null), type));
    }

    @SuppressWarnings("unchecked")
    public static void run() throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var minecraft = empty(net.minecraft.client.Minecraft.class);
        setField(minecraft.getClass(), null, "instance", minecraft);
        setField(minecraft.getClass(), minecraft, "gameThread", Thread.currentThread());
        setField(minecraft.getClass(), minecraft, "options", empty(net.minecraft.client.Options.class));
        minecraft.options.languageCode = "en_us";
        var keys = new ArrayList<KeyMapping>();
        for (var field : net.minecraft.client.Options.class.getFields()) {
            if (field.getType() != KeyMapping.class) continue;
            var key = new KeyMapping("test." + field.getName(), 65 + keys.size(), KeyMapping.Category.GAMEPLAY);
            setField(minecraft.options.getClass(), minecraft.options, field.getName(), key);
            keys.add(key);
        }
        setField(minecraft.options.getClass(), minecraft.options, "keyMappings", keys.toArray(KeyMapping[]::new));
        var window = empty(com.mojang.blaze3d.platform.Window.class);
        setField(minecraft.getClass(), minecraft, "window", window);
        setField(window.getClass(), window, "framebufferWidth", 1280);
        setField(window.getClass(), window, "width", 1280);
        var host = GlobalSettingsRichPresence.INSTANCE;
        var legacy = JsonParser.parseString(Files.readString(Path.of("legacy-fields.json"))).getAsJsonObject();
        var original = host.getContainedValues();
        for (var key : legacy.getAsJsonArray("fields")) get(host, key.getAsString());
        if (!RpcProbe.class.desiredAssertionStatus()) throw new IllegalStateException("Assertions disabled");
        var manager = net.ccbluex.liquidbounce.features.addon.AddonManager.INSTANCE;
        manager.discover();
        manager.registerCategories();
        manager.initializeAddons();
        var addon = (meteordevelopment.meteorcompat.MeteorCompatAddon) manager.get("meteor-client");
        assert addon != null && addon.getState() == net.ccbluex.liquidbounce.features.addon.AddonState.LOADED;
        PresenceBridge.install(addon);
        boolean numbyInstalled = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("numbyhack");
        boolean meteorist = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("meteorist");
        int expectedCount = test.mcl.AddonVersions.expectedModules();
        System.out.println("Registered modules " + Modules.get().getCount());
        assert Modules.get().getCount() == expectedCount : expectedCount;
        assert addon.getRegisteredModules$net_ccbluex_liquidbounce().size() == expectedCount;
        assert host.getContainedValues().length == original.length + 1;
        for (var field : original) assert get(host, field.getName()) == field;
        var controls = (ToggleableValueGroup)get(host, "Meteor");
        var module = Modules.get().get(DiscordPresence.class);
        assert !controls.getEnabled() && !module.isActive();
        var numby = numbyInstalled ? (Value<Boolean>)get(controls, "numby-details") : null;
        assert !numbyInstalled || numby.get();
        if (numbyInstalled) {
            var chest = Modules.get().get(meteordevelopment.meteorclient.systems.modules.player.ChestSwap.class);
            assert chest != null && chest.settings.get("perfer-enchanted") != null : "ChestSwap mixin";
        }
        checkTheme(host, numbyInstalled);
        checkModuleBinds();
        checkWidgets();
        if (numbyInstalled) checkNumbyTab(minecraft);
        checkWorldWidgets(minecraft, meteorist);
        var config = ConfigSystem.INSTANCE;
        var fileGson = GsonInstanceKt.getFileGson();
        var oldConfig = config.serializeValueGroup(host, fileGson);
        oldConfig.getAsJsonArray("value").asList().removeIf(v ->
                v.getAsJsonObject().get("name").getAsString().equals("Meteor"));
        config.deserializeValueGroup(host, oldConfig);
        assert !controls.getEnabled();
        var messages = (Value<List<String>>)get(controls, "line-1-messages");
        messages.set(new ArrayList<>(List.of("Status {1+1}", "Second")));
        if (numbyInstalled) numby.set(false);
        var saved = config.serializeValueGroup(host, fileGson);
        messages.set(new ArrayList<>());
        if (numbyInstalled) numby.set(true);
        config.deserializeValueGroup(host,saved);
        assert (!numbyInstalled || !numby.get()) && messages.get().equals(List.of("Status {1+1}", "Second")) : saved;
        if (numbyInstalled) numby.set(true);
        System.out.println("Older settings and configuration round trip passed");
        var field = GlobalSettingsRichPresence.class.getDeclaredField("ipcClient");
        field.setAccessible(true);
        assert field.get(null) == null;
        var pipe = new Pipe();
        try (var executor = Executors.newSingleThreadExecutor();
             var client = new DiscordIpcClient(42, DiscordIpcPlatform.UNIX, executor,
                    () -> List.of("in-memory"), ignored -> pipe)) {
            field.set(null, client);
            client.connect();
            assert pipe.frames.size() == 1 && pipe.frames.getFirst().payload().get("client_id").getAsString().equals("42");
            var defaults = new DiscordActivity();
            var base = defaults.copy(defaults.type(), defaults.statusDisplayType(), "LB state", "LB details",
                    Instant.ofEpochSecond(123456), new DiscordActivity.Image("logo", "LB"),
                    new DiscordActivity.Image("small", "Small"), List.of(new DiscordActivity.Button("LB","https://liquidbounce.net")));
            PresenceBridge.tick();
            client.sendActivity(base);
            JsonObject before = pipe.latest().deepCopy();
            assert before.get("details").getAsString().equals("LB details");
            controls.setEnabled(true);
            net.ccbluex.liquidbounce.event.EventManager.INSTANCE.callEvent(
                    net.ccbluex.liquidbounce.event.events.GameTickEvent.INSTANCE);
            assert module.isActive() && DiscordIPC.isConnected();
            meteordevelopment.meteorcompat.EventBridge.endTick();
            client.sendActivity(base);
            String menu = numbyInstalled ? "Number81 on top!" : "LB details";
            assert pipe.latest().get("details").getAsString().equals(menu) : pipe.latest();
            assert pipe.latest().get("state").equals(before.get("state"));
            if (numbyInstalled) numby.set(false);
            MeteorClient.EVENT_BUS.post(new TickEvent.Post());
            client.sendActivity(base);
            assert pipe.latest().equals(before) : pipe.latest();
            {
                minecraft.level = testLevel();
                minecraft.player = empty(net.minecraft.client.player.LocalPlayer.class);
                ((Value<Integer>)get(controls, "line-1-update-delay")).set(10);
                var states = (Value<List<String>>)get(controls, "line-2-messages");
                states.set(new ArrayList<>(List.of("Example")));
                MeteorClient.EVENT_BUS.post(new TickEvent.Post());
                client.sendActivity(base);
                assert pipe.latest().get("details").getAsString().equals("Status 2") : pipe.latest();
                assert pipe.latest().get("state").getAsString().equals("Example") : pipe.latest();
                for (int i=0; i<10; i++) MeteorClient.EVENT_BUS.post(new TickEvent.Post());
                client.sendActivity(base);
                assert pipe.latest().get("details").getAsString().equals("Second");
                if (numbyInstalled) {
                    numby.set(true);
                    states.set(new ArrayList<>(List.of("Numby text")));
                    MeteorClient.EVENT_BUS.post(new TickEvent.Post());
                    client.sendActivity(base);
                    assert pipe.latest().get("details").getAsString().equals("Numby text") : pipe.latest();
                    assert pipe.latest().get("state").equals(before.get("state"));
                    numby.set(false);
                }
                messages.set(new ArrayList<>());
                states.set(new ArrayList<>());
                MeteorClient.EVENT_BUS.post(new TickEvent.Post());
                client.sendActivity(base);
                assert pipe.latest().equals(before);
                minecraft.player = null;
                minecraft.level = null;
                System.out.println("Both in-world presence lines and fallback passed");
            }
            int[] notifications = new int[2];
            DiscordIPC.setOnError((code, message) -> notifications[1]++);
            assert DiscordIPC.start(197L, () -> notifications[0]++);
            PresenceBridge.tick();
            PresenceBridge.tick();
            assert notifications[0] == 1;
            field.set(null,null);
            PresenceBridge.tick();
            PresenceBridge.tick();
            assert !DiscordIPC.isConnected() && notifications[1] == 1;
            field.set(null, client);
            PresenceBridge.tick();
            assert DiscordIPC.isConnected();
            var payload = new RichPresence();
            payload.setDetails("Custom");
            payload.setState("MCL");
            payload.setStart(1);
            payload.setLargeImage("wrong", "wrong");
            DiscordIPC.setActivity(payload);
            payload.setDetails("later mutation");
            client.sendActivity(base);
            var expected = before.deepCopy();
            expected.addProperty("details", "Custom");
            expected.addProperty("state", "MCL");
            assert pipe.latest().equals(expected) : pipe.latest();
            int count = pipe.frames.size();
            client.sendActivity(base);
            assert pipe.frames.size() == count;
            controls.setEnabled(false);
            PresenceBridge.tick();
            assert !module.isActive() && !DiscordIPC.isConnected();
            assert client.getState() == DiscordIpcClient.State.CONNECTED;
            client.sendActivity(base);
            assert pipe.latest().equals(before);
            assert pipe.frames.stream().filter(f -> f.opcode() == DiscordIpcFrame.Opcode.HANDSHAKE).count() == 1;
            controls.setEnabled(true);
            PresenceBridge.tick();
            assert module.isActive();
            host.setEnabled(false);
            PresenceBridge.tick();
            assert !module.isActive() && !DiscordIPC.isConnected();
            assert notifications[1] == 1;
            assert client.getState() == DiscordIpcClient.State.CONNECTED;
            checkLifecycle(minecraft);
            meteordevelopment.meteorcompat.LateProbe.check(addon);
            manager.notifyStopping();
            System.out.println("One handshake, text overrides, reconnect and LB restoration passed");
        } finally {
            field.set(null, null);
        }
    }
}
