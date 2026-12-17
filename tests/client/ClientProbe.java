package test.mcl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.*;
import meteordevelopment.meteorclient.renderer.text.Font;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.systems.accounts.Accounts;
import meteordevelopment.meteorclient.systems.accounts.AccountType;
import meteordevelopment.meteorclient.systems.proxies.Proxies;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.elements.TextHud;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.DiscordPresence;
import meteordevelopment.meteorclient.systems.modules.render.WaypointsModule;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.world.Dimension;
import meteordevelopment.meteorclient.utils.world.BlockIterator;
import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.ICancellable;
import net.ccbluex.liquidbounce.event.EventListener;
import net.ccbluex.liquidbounce.event.events.NotificationEvent;
import net.ccbluex.liquidbounce.features.command.CommandManager;
import net.ccbluex.liquidbounce.features.account.AccountManager;
import net.ccbluex.liquidbounce.features.account.MinecraftAccount;
import net.ccbluex.liquidbounce.features.misc.proxy.Proxy;
import net.ccbluex.liquidbounce.features.misc.proxy.ProxyManager;
import net.ccbluex.liquidbounce.integration.screen.CustomScreenType;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomMinecraftScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ClientProbe extends MeteorAddon implements EventListener {
    private final List<String> notices = new ArrayList<>();
    private int stage, ticks, blocks, firstOnly, finishes, commands, lastNoticeTick;
    private volatile boolean screenshot;
    private boolean clicked;
    private int windowActions, windowClosures, locationChanges;
    private net.minecraft.core.BlockPos selected;
    private Font font;
    private MeshBuilder glyphs;
    private int textFrames;
    private GuiRenderer panel;

    private void checkClip(Render2DEvent event) {
        var graphics = event.graphics;
        int x = event.screenWidth - 58, y = event.screenHeight - 42;
        if (panel == null) {
            panel = new GuiRenderer();
            panel.theme = GuiThemes.get();
            panel.begin(graphics);
            panel.scissorStart(x, y, 8, 8);
            var expected = new IllegalStateException("local clip probe");
            panel.post(() -> { throw expected; });
            try {
                panel.end();
                throw new AssertionError("post task skipped");
            } catch (IllegalStateException e) {
                require(e == expected, "unexpected renderer exception");
            }
            require(Renderer2D.graphics == graphics && graphics.containsPointInScissor(0, 0), "leaked clip");
        }
        var order = new StringBuilder();
        panel.begin(graphics);
        panel.absolutePost(() -> order.append('3'));
        panel.scissorStart(x, y, 50, 14);
        panel.post(() -> order.append('2'));
        panel.scissorStart(x + 4, y + 1, 60, 12);
        panel.post(() -> order.append('1'));
        // The two scissors intersect in a 46 by 12 rectangle. Text must be on top.
        panel.quad(x - 8, y - 3, 72, 22, new Color(74, 53, 161));
        panel.text("ClickGUI", x + 6, y + 3, new Color(255, 255, 255), false);
        panel.scissorEnd();
        panel.scissorEnd();
        panel.end();
        require(order.toString().equals("123") && Renderer2D.graphics == graphics, "scissor callbacks " + order);
    }

    @EventHandler
    private void checkText(Render2DEvent event) throws Exception {
        if (stage != 4) return;
        if (CefDriver.enabled() && (notices.size() < 2 || ticks - lastNoticeTick < 70)) return;
        checkClip(event);
        if (font == null) {
            new ExtendedRenderPipelineBuilder();
            font = new Font(Fonts.DEFAULT_FONT.readToDirectByteBuffer(), 24);
            glyphs = new MeshBuilder(MeteorRenderPipelines.UI_TEXT);
        }
        var text = "MCL 26.3";
        var width = font.getWidth(text, text.length()) * 0.6;
        require(width > 12 && font.getHeight() == 24, "Inter font metrics");
        double left = event.screenWidth - width - 8;
        double top = event.screenHeight - 25;
        event.graphics.fill((int)left - 4, (int)top - 2, event.screenWidth - 4, event.screenHeight - 6, 0xff121212);
        glyphs.begin();
        double end = font.render(glyphs, text, left, top, new Color(0, 255, 212, 255), 0.6);
        require(Math.abs(end - left - width) < 0.001, "glyph width");
        MeshRenderer.begin().attachments(Minecraft.getInstance().gameRenderer.mainRenderTarget())
                .pipeline(MeteorRenderPipelines.UI_TEXT).mesh(glyphs)
                .sampler("u_Texture", font.texture.getTextureView(), font.texture.getSampler()).end();
        if (++textFrames == 2) MeteorClient.LOG.info("MCL TEST Inter glyphs submitted");
    }

    private static final class MCL_EXPECTED implements ICancellable {
        private boolean cancelled;
        public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
        public boolean isCancelled() { return cancelled; }
    }
    private int recovered;
    private int last;
    private int chatEvents;

    @EventHandler
    private void editChat(meteordevelopment.meteorclient.events.game.SendMessageEvent message) {
        chatEvents++;
        if (message.message.equals("mcl sample")) message.message = "mcl edited";
        if (message.message.equals("mcl cancel")) message.cancel();
        if (message.message.equals("mcl command")) message.message = "/unwanted";
    }

    private void checkChat() {
        var collected = new ArrayList<String>();
        var screen = new net.minecraft.client.gui.screens.ChatScreen("", false) {
            @Override public String normalizeChatMessage(String text) {
                collected.add(text);
                // Stop before Minecraft can dispatch commands or send any messages.
                return "";
            }
        };
        screen.init(400, 270);
        chatEvents = 0;
        for (String message : List.of("mcl sample", "mcl cancel", "mcl command", "mcl unchanged"))
            screen.handleChatInput(message, false);
        require(chatEvents == 4 && collected.equals(List.of("mcl edited", "mcl command", "mcl unchanged")),
                "chat edits or cancellation " + chatEvents + " " + collected);
        MeteorClient.LOG.info("MCL TEST local chat editing and cancellation passed");
    }

    @EventHandler(priority = 10)
    private void fail(MCL_EXPECTED event) { throw new NullPointerException("test"); }
    @EventHandler
    private void recover(MCL_EXPECTED event) { recovered++; event.cancel(); }
    @EventHandler(priority = -10)
    private void afterCancel(MCL_EXPECTED event) { last++; }

    private boolean themeComplete(Minecraft mc) throws Exception {
        if (!Boolean.getBoolean("mcl.theme")) return true;
        var hud = Hud.get();
        var numby = (TextHud) hud.mounted(hud.find("numby-text"));
        var lag = hud.mounted(hud.find("lag-notifier"));
        if (ticks == 15) {
            numby.text.set("Before preset");
            require(!mc.options.smoothCamera, "unexpected camera state");
            var theme = GuiThemes.get();
            var window = new WindowScreen(theme, "Sample") {
                @Override public void initWidgets() {
                    add(theme.button("Sample action")).widget().action = () -> windowActions++;
                    add(theme.label("Test point"));
                    var pos = add(theme.blockPosEdit(net.minecraft.core.BlockPos.ZERO)).widget();
                    pos.action = () -> locationChanges++;
                    pos.actionOnRelease = () -> selected = pos.get();
                }
            };
            window.onClosed(() -> windowClosures++);
            mc.gui.setScreen(window);
            require(theme.isModulesScreen(mc.gui.screen()), "Meteor screen did not open LB ClickGUI");
            require(windowClosures == 0, "window closed during handover");
            Files.createFile(Path.of("clickgui.open"));
        }
        require(!Files.exists(Path.of("theme.failed")), "see theme.log");
        if (CefDriver.enabled()) CefDriver.tick(mc);
        BindProbe.tick(mc);
        var walker = Modules.get().get("walkerist");
        if (walker != null) {
            require(!walker.isActive(), "Walkerist should remain off during queue edits");
            if (!walker.settings.get("auto-play", Boolean.class).get() && !Files.exists(Path.of("walker.ready")))
                Files.createFile(Path.of("walker.ready"));
        }
        if (lag == null && !Files.exists(Path.of("hud.hidden"))) Files.createFile(Path.of("hud.hidden"));
        if (numby.text.get().equals("Edited preset") && !Files.exists(Path.of("hud.edited")))
            Files.createFile(Path.of("hud.edited"));
        if (lag != null && !lag.settings.get("shadow", Boolean.class).get()
                && numby.text.get().equals("Kills: #1{numbyhack.kills}") && !Files.exists(Path.of("hud.changed"))) {
            Files.createFile(Path.of("hud.changed"));
            MeteorClient.LOG.info("MCL TEST ClickGUI changed HUD visibility, shadow and live preset");
        }
        var rpc = Modules.get().get(DiscordPresence.class);
        require(ticks < 1600, "theme timed out, camera=" + mc.options.smoothCamera + ", Meteor=" + rpc.getEnabled());
        var confetti = Modules.get().get("confetti");
        if (!clicked && mc.options.smoothCamera && rpc.getEnabled() && confetti.isActive() && windowActions == 1) {
            clicked = true;
            Files.createFile(Path.of("game.changed"));
        }
        if (CefDriver.enabled() && Files.exists(Path.of("shared.done"))) {
            if (!Files.exists(Path.of("cached.open")) && clicked && !mc.options.smoothCamera
                    && !rpc.getEnabled() && !confetti.isActive()) {
                require(windowActions == 1 && windowClosures == 0, "temporary window action repeated");
                mc.gui.setScreen(null);
                net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui.INSTANCE.onEnabled();
                require(mc.gui.screen() instanceof net.ccbluex.liquidbounce.integration.screen.impl.CustomStandaloneMinecraftScreen,
                        "default cached ClickGUI unavailable");
                Files.createFile(Path.of("cached.open"));
            }
            if (Files.exists(Path.of("cached.read")) && !Files.exists(Path.of("cached.late"))) {
                mc.gui.setScreen(null);
                hud.register(HudBatchProbe.INFO);
                net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui.INSTANCE.onEnabled();
                Files.createFile(Path.of("cached.late"));
            }
            if (Files.exists(Path.of("cached.command")) && !Files.exists(Path.of("cached.reopen"))) {
                mc.gui.setScreen(null);
                CommandManager.INSTANCE.execute("meteorhud remove lag-notifier");
                require(hud.mounted(hud.find("lag-notifier")) == null, "chat command did not hide lag overlay");
                net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui.INSTANCE.onEnabled();
                Files.createFile(Path.of("cached.reopen"));
            }
        }
        if (!Files.exists(Path.of("theme.passed"))) return false;
        if (!clicked || mc.options.smoothCamera || rpc.getEnabled() || confetti.isActive()) return false;
        require(numby.text.get().equals("Kills: #1{numbyhack.kills}"), "later GUI edit lost the preset");
        if (walker != null) require(walker.settings.get("auto-play", Boolean.class).get(), "Walkerist auto-play not restored");
        BindProbe.verify();
        require(locationChanges == 1 && selected != null, "Locate callbacks " + locationChanges);
        require(selected.equals(mc.player.blockPosition()) || mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && selected.equals(hit.getBlockPos()), "Locate returned unexpected coordinates");
        MeteorClient.LOG.info("MCL TEST native Locate and coordinate callbacks passed");
        require(windowActions == 1 && windowClosures == (CefDriver.enabled() ? 1 : 0), "window action repeated");
        if (CefDriver.enabled()) {
            CommandManager.INSTANCE.execute("meteorhud add lag-notifier");
            hud.add(HudBatchProbe.INFO);
            MeteorClient.LOG.info("MCL TEST cached native ClickGUI and HUD command on reopen passed, including late registration");
        }
        mc.gui.setScreen(null);
        MeteorClient.LOG.info("MCL TEST ClickGUI module, action and RichPresence switches passed");
        return true;
    }

    @Override public String getPackage() { return "test.mcl"; }

    @Override public void onInitialize() {
        if (Boolean.getBoolean("mcl.theme") && !CefDriver.enabled()) FirefoxBackend.register();
        NoRenderProbe.addControls();
        MeteorClient.EVENT_BUS.subscribe(this);
        on(NotificationEvent.class, event -> {
            if (event.getTitle().startsWith("MCL ")) {
                notices.add(event.getTitle() + " " + event.getMessage());
                lastNoticeTick = ticks;
            }
        });
        Commands.add(new Command("mcltest", "Test the local command source", "mclalias") {
            @Override public void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder) {
                builder.requires(source -> source == mc.getConnection().getSuggestionsProvider())
                        .then(literal("check").then(argument("word", StringArgumentType.word())
                                .suggests((context, suggestions) -> {
                                    require(context.getSource() == mc.getConnection().getSuggestionsProvider(), "suggestion source");
                                    return suggestions.suggest("AbC").buildFuture();
                                })
                                .executes(context -> {
                                    require(context.getSource() == mc.getConnection().getSuggestionsProvider(), "command source");
                                    require(StringArgumentType.getString(context, "word").equals("AbC"), "argument case");
                                    commands++;
                                    return SINGLE_SUCCESS;
                                })));
            }
        });
    }

    private static void require(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    @SuppressWarnings("unchecked")
    private static void checkWaypoints() {
        var entries = Waypoints.get();
        require(entries.isEmpty(), "test profile already has waypoints");
        var pos = new net.minecraft.core.BlockPos(-12, 77, 254);
        var point = new Waypoint.Builder().name("Fixture").pos(pos).dimension(Dimension.Nether).build();
        point.opposite.set(false);
        require(entries.add(point) && !entries.add(point), "waypoint insertion");
        try {
            var saved = entries.toTag();
            entries.fromTag(saved);
            var restored = entries.get("Fixture");
            require(restored != null && restored != point && point.equals(restored) && restored.pos.get().equals(pos),
                    "waypoint identity or position");
            require(restored.dimension.get() == Dimension.Nether && !Waypoints.checkDimension(restored),
                    "opposite dimension disabled");
            restored.opposite.set(true);
            require(Waypoints.checkDimension(restored), "opposite dimension enabled");
            var adapter = Modules.get().get(WaypointsModule.class);
            require(adapter != null && adapter == Modules.get().get("waypoints"), "waypoint module lookup");
            var widgets = meteordevelopment.meteorcompat.WidgetBridge.group("Waypoints",
                    adapter.getWidget(GuiThemes.get()), Runnable::run).getContainedValues();
            require(widgets.length == 2 && widgets[0].getName().equals("Fixture"), "waypoint controls");
            ((net.ccbluex.liquidbounce.config.types.Value<Boolean>) widgets[0]).set(false);
            require(!restored.visible.get(), "waypoint visibility control");
            MeteorClient.LOG.info("MCL TEST waypoint NBT, dimension and LB controls passed");
        } finally {
            entries.remove(point);
        }
    }

    private static void checkLagIndicator() throws ReflectiveOperationException {
        var hud = Hud.get();
        var info = hud.find("lag-notifier");
        require(info != null, "lag indicator registration");
        var element = hud.add(info);
        var rate = meteordevelopment.meteorclient.utils.world.TickRate.INSTANCE;
        var last = rate.getClass().getDeclaredField("lastTimePacket");
        last.setAccessible(true);
        long previous = last.getLong(rate);
        try {
            last.setLong(rate, System.currentTimeMillis() - 5000);
            element.render(meteordevelopment.meteorclient.systems.hud.HudRenderer.INSTANCE);
            require(element.getWidth() > 0 && element.getHeight() > 0, "lag label missing");
            last.setLong(rate, System.currentTimeMillis());
            element.render(meteordevelopment.meteorclient.systems.hud.HudRenderer.INSTANCE);
            require(element.getHeight() == 0, "stale lag warning");
            MeteorClient.LOG.info("MCL TEST lag indicator and recovery passed");
        } finally {
            last.setLong(rate, previous);
            hud.remove(info);
        }
    }

    private static void checkManagers() throws ReflectiveOperationException {
        var lb = AccountManager.INSTANCE.getAccounts();
        var accounts = Accounts.get();
        var manager = ProxyManager.INSTANCE;
        var saved = manager.getProxies$net_ccbluex_liquidbounce();
        var proxies = Proxies.get();
        require(lb.isEmpty() && saved.isEmpty() && manager.getCurrentProxy() == null, "expected isolated test profile");
        var profile = MinecraftAccount.class.getDeclaredMethod("setProfile", com.mojang.authlib.GameProfile.class);
        profile.setAccessible(true);
        try {
            lb.addAll(List.of(new net.ccbluex.liquidbounce.features.account.CrackedAccount(),
                    new net.ccbluex.liquidbounce.features.account.MicrosoftAccount(),
                    new net.ccbluex.liquidbounce.features.account.AlteningAccount(),
                    new net.ccbluex.liquidbounce.features.account.SessionAccount()));
            require(accounts.size() == 0, "unresolved LB profiles");
            var types = List.of(AccountType.Cracked, AccountType.Microsoft, AccountType.TheAltening, AccountType.Session);
            for (int i = 0; i < lb.size(); i++) profile.invoke(lb.get(i), net.minecraft.core.UUIDUtil.createOfflineProfile("Demo" + i));
            require(accounts.size() == types.size(), "resolved LB profiles");
            int index = 0;
            for (var entry : accounts) {
                require(entry.getType() == types.get(index) && accounts.exists(entry), "account type");
                require(entry.getUsername().equals("Demo" + index) && entry.getCache().uuid.equals(
                        lb.get(index).getProfile().id().toString()), "profile metadata");
                accounts.add(entry);
                entry.getCache().username = "Edited";
                index++;
            }
            require(accounts.iterator().next().getUsername().equals("Demo0"), "profile metadata must be detached");
            require(accounts.toTag().getListOrEmpty("accounts").isEmpty(), "native profiles in NBT");
            lb.removeFirst();
            require(accounts.size() == 3, "removed profile still visible");
            var socks = new Proxy("fixture.invalid", 1234, new Proxy.Credentials("example", "test-only"),
                    Proxy.Type.SOCKS5, false, false, false, null, false);
            var http = new Proxy("http.invalid", 3128, null, Proxy.Type.HTTP, false, false, false, null, false);
            saved.addAll(List.of(socks, http));
            require(proxies.size() == 1 && proxies.getEnabled() == null, "SOCKS proxy list");
            manager.setProxy(socks);
            var selected = proxies.getEnabled();
            require(selected != null && selected.address.get().equals("fixture.invalid") && selected.port.get() == 1234
                    && selected.username.get().isEmpty() && selected.password.get().isEmpty(), "sanitized proxy");
            require(proxies.iterator().next().enabled.get() && !proxies.add(selected), "active proxy or duplicate");
            require(proxies.toTag().getListOrEmpty("proxies").isEmpty(), "native proxies in NBT");
            manager.setProxy(http);
            require(proxies.getEnabled() == null && !proxies.iterator().next().enabled.get(), "HTTP is not SOCKS");
        } finally {
            manager.setProxy(Proxy.NONE);
            saved.clear();
            lb.clear();
        }
        require(accounts.size() == 0 && proxies.isEmpty() && proxies.getEnabled() == null, "stale LB entries");
        if (Boolean.getBoolean("mcl.theme")) {
            var gui = Minecraft.getInstance().gui;
            var theme = GuiThemes.get();
            gui.setScreen(new meteordevelopment.meteorclient.gui.screens.accounts.AccountsScreen(theme));
            require(gui.screen() instanceof CustomMinecraftScreen s && s.getScreenType() == CustomScreenType.ALT_MANAGER,
                    "native AltManager route");
            gui.setScreen(theme.proxiesScreen());
            require(gui.screen() instanceof CustomMinecraftScreen s && s.getScreenType() == CustomScreenType.PROXY_MANAGER,
                    "native ProxyManager route");
            gui.setScreen(new meteordevelopment.meteorclient.gui.screens.ProxiesImportScreen(theme, new java.io.File("absent")));
            require(gui.screen() instanceof CustomMinecraftScreen s && s.getScreenType() == CustomScreenType.PROXY_MANAGER,
                    "proxy import must use the native manager");
            gui.setScreen(null);
            checkStandaloneSetting();
            checkTab();
            if (FabricLoader.getInstance().isModLoaded("meteorist")) checkModulePanel();
        }
        MeteorClient.LOG.info("MCL TEST native account and proxy managers passed");
    }

    @SuppressWarnings("unchecked")
    private static void checkModulePanel() {
        var theme = GuiThemes.get();
        var gui = Minecraft.getInstance().gui;
        var module = Modules.get().get("instructions");
        var debug = (meteordevelopment.meteorclient.settings.BoolSetting)module.settings.get("print-debug-info");
        var screen = theme.moduleScreen(module);
        gui.setScreen(screen);
        require(theme.isModulesScreen(gui.screen()), "module settings did not reach LB");
        var global = net.ccbluex.liquidbounce.features.global.GlobalManager.INSTANCE;
        var panel = java.util.Arrays.stream(global.getContainedValues())
                .filter(v -> v.getName().equals("Meteor / " + module.title))
                .map(net.ccbluex.liquidbounce.config.types.group.ValueGroup.class::cast).findFirst().orElseThrow();
        var edit = (net.ccbluex.liquidbounce.config.types.Value<Boolean>)java.util.Arrays.stream(panel.getContainedValues())
                .filter(v -> v.getName().equals(debug.name)).findFirst().orElseThrow();
        var original = java.util.Arrays.stream(module.getContainedValues())
                .filter(v -> v.getName().equals(debug.name)).findFirst().orElseThrow();
        require(!edit.isPersistent() && original.isPersistent(), "module setting persistence changed");
        edit.set(true);
        require(debug.get() && Boolean.TRUE.equals(original.get()) && screen.toClipboard(), "copy settings");
        debug.reset();
        require(!edit.get() && !debug.get(), "panel reset");
        require(!theme.moduleScreen(Modules.get().get("confetti")).fromClipboard(), "unrelated module accepted paste");
        require(screen.fromClipboard() && debug.get() && edit.get() && Boolean.TRUE.equals(original.get()), "paste settings");
        debug.reset();
        gui.setScreen(null);
        meteordevelopment.meteorcompat.WindowBridge.tick();
        require(!global.get().contains(panel), "module settings panel leaked");
        MeteorClient.LOG.info("MCL TEST module panel, clipboard and original LB setting passed");
    }

    private static void checkTab() {
        var theme = GuiThemes.get();
        var gui = Minecraft.getInstance().gui;
        var global = net.ccbluex.liquidbounce.features.global.GlobalManager.INSTANCE;
        var tab = new meteordevelopment.meteorclient.gui.tabs.builtin.GuiTab();
        var extension = theme.settings.createGroup("Sample extension")
                .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("test-extension").build());
        tab.openScreen(theme);
        require(tab.isScreen(gui.screen()), "GUI tab failed to reach LB");
        var panel = java.util.Arrays.stream(global.getContainedValues())
                .filter(v -> v.getName().equals("Meteor / GUI"))
                .map(net.ccbluex.liquidbounce.config.types.group.ValueGroup.class::cast).findFirst().orElseThrow();
        var controls = panel.getContainedValues();
        require(controls.length == 1 && controls[0].getName().equals(extension.name), "theme defaults leaked into LB");
        extension.set(true);
        require(Boolean.TRUE.equals(controls[0].get()), "tab lost its Meteor settings");
        gui.setScreen(null);
        meteordevelopment.meteorcompat.WindowBridge.tick();
        require(!global.get().contains(panel), "GUI tab panel leaked");
        MeteorClient.LOG.info("MCL TEST direct Meteor tab and native GUI passed");
    }

    @SuppressWarnings("unchecked")
    private static void checkStandaloneSetting() {
        var gui = Minecraft.getInstance().gui;
        var theme = GuiThemes.get();
        var color = new meteordevelopment.meteorclient.settings.ColorSetting.Builder().name("test-color").build();
        var screen = new meteordevelopment.meteorclient.gui.screens.settings.ColorSettingScreen(theme, color);
        int[] edits = {0};
        screen.action = () -> edits[0]++;
        gui.setScreen(screen);
        require(theme.isModulesScreen(gui.screen()), "missing LB panel for standalone color");
        var global = net.ccbluex.liquidbounce.features.global.GlobalManager.INSTANCE;
        var panel = java.util.Arrays.stream(global.getContainedValues())
                .filter(v -> v.getName().equals("Meteor / " + color.title))
                .map(net.ccbluex.liquidbounce.config.types.group.ValueGroup.class::cast).findFirst().orElseThrow();
        var controls = panel.getContainedValues();
        require(controls.length == 1 && !controls[0].isPersistent(), "ephemeral color control");
        var value = (net.ccbluex.liquidbounce.config.types.Value<net.ccbluex.liquidbounce.render.engine.type.Color4b>) controls[0];
        value.set(new net.ccbluex.liquidbounce.render.engine.type.Color4b(12, 34, 56, 78));
        var actual = color.get();
        require(actual.r == 12 && actual.g == 34 && actual.b == 56 && actual.a == 78 && edits[0] == 1,
                "standalone color edit and callback");
        gui.setScreen(null);
        meteordevelopment.meteorcompat.WindowBridge.tick();
        require(!global.get().contains(panel), "standalone controls leaked");
        color.reset();
        require(edits[0] == 1, "closed screen received a callback");
        MeteorClient.LOG.info("MCL TEST standalone color edit and cleanup passed");
    }

    private void checkCommands() {
        var bindings = meteordevelopment.meteorclient.mixin.KeyMappingAccessor.getKeysById();
        require(!bindings.isEmpty() && bindings.containsValue(Minecraft.getInstance().options.keyJump), "key mapping registry");
        for (var cursor : meteordevelopment.meteorclient.utils.misc.CursorStyle.values())
            require(cursor.getCursor() != null, "missing native cursor " + cursor);
        var manager = CommandManager.INSTANCE;
        boolean numby = FabricLoader.getInstance().isModLoaded("numbyhack");
        boolean meteorist = FabricLoader.getInstance().isModLoaded("meteorist");
        var modules = Modules.get();
        var registry = net.ccbluex.liquidbounce.features.module.ModuleManager.INSTANCE;
        int before = registry.size();
        for (var type : List.of(meteordevelopment.meteorclient.systems.modules.render.Nametags.class,
                meteordevelopment.meteorclient.systems.modules.render.Tracers.class,
                meteordevelopment.meteorclient.systems.modules.render.blockesp.BlockESP.class)) {
            var lb = registry.get(type.getSimpleName());
            var view = modules.get(type);
            require(lb != null && view != null && view == modules.get(view.name) && view != lb, "native view " + type);
            require(view.getEnabled() == lb.getEnabled() && view.mcl$registeredName().equals(lb.getName())
                    && java.util.Objects.equals(view.getInfoString(), lb.getTag()), "native module state " + type);
        }
        var slots = modules.get(meteordevelopment.meteorclient.systems.modules.render.ItemHighlight.class);
        require(slots != null && slots == modules.get("item-highlight") && slots != modules.get("ItemESP"),
                "slot highlights are independent of world items");
        var account = modules.get("AutoAccount");
        require(account != null && account == modules.get("AutoLogin") && account == modules.get("auto-register"),
                "native module aliases");
        require(account.getEnabled() == registry.get("AutoAccount").getEnabled(), "native module state");
        if (meteorist) require(modules.get("auto-login") != account && modules.get("auto-login") != null,
                "exact Meteorist name has precedence");
        var chatModule = modules.get(meteordevelopment.meteorclient.systems.modules.misc.BetterChat.class);
        require(chatModule != null && modules.get("AntiSpam") == chatModule && modules.get("better-chat") == chatModule,
                "typed BetterChat alias");
        var swap = modules.get(meteordevelopment.meteorclient.systems.modules.player.ChestSwap.class);
        require(swap != null && swap == modules.get("Chest Swap") && swap == modules.get("ElytraSwap"), "ChestSwap alias");
        var settings = new meteordevelopment.meteorclient.settings.Settings();
        var selection = settings.getDefaultGroup().add(new meteordevelopment.meteorclient.settings.ModuleListSetting.Builder()
                .name("selected").defaultValue(List.of(swap, account)).build());
        var choices = meteordevelopment.meteorcompat.WidgetBridge.group("Modules", GuiThemes.get().settings(settings),
                Runnable::run).getContainedValues()[0];
        require(choices.get().equals(java.util.Set.of("ElytraSwap", "AutoAccount")), "LB module list names");
        selection.set(List.of(chatModule));
        require(choices.get().equals(java.util.Set.of("BetterChat")), "CLI edit of a native selection");
        require(modules.get("discord-presence") == modules.get(DiscordPresence.class), "DiscordPresence lookup");
        require(modules.get("MCL-Absent") == null && registry.size() == before, "lookup changed LB modules");
        MeteorClient.LOG.info("MCL TEST native aliases and add-on precedence passed");
        var camera = modules.get(meteordevelopment.meteorclient.systems.modules.render.Freecam.class);
        require(camera != null && Double.isFinite(camera.getPitch(1)) && Double.isFinite(camera.getYaw(1)), "camera");
        var crystal = modules.get(meteordevelopment.meteorclient.systems.modules.combat.CrystalAura.class);
        require(crystal != null && crystal.getTarget() == null, "disabled native module");
        if (numby) {
            var chat = net.ccbluex.liquidbounce.features.module.ModuleManager.INSTANCE.get("BetterChat");
            require(chat != null && java.util.Arrays.stream(chat.getContainedValues())
                    .anyMatch(control -> control.getName().equals("Meteor")), "Numby chat settings");
        }
        var preview = new meteordevelopment.meteorclient.systems.accounts.AccountCache();
        preview.loadHead();
        require(preview.getHeadTexture().getWidth() == 8, "local account preview");
        for (boolean flip : new boolean[]{true, false}) {
            try (var texture = Texture.readResource("/assets/minecraft/textures/block/stone.png", flip,
                    com.mojang.renderpearl.api.textures.FilterMode.NEAREST)) {
                require(texture != null && texture.getWidth() == 16 && texture.getHeight() == 16, "PNG texture");
            }
        }
        require(Minecraft.getInstance().gameMode instanceof meteordevelopment.meteorclient.mixin.MultiPlayerGameModeAccessor,
                "game mode accessor");
        var state = new net.minecraft.client.renderer.entity.state.EntityRenderState();
        var meteor = (meteordevelopment.meteorclient.mixininterface.IEntityRenderState)state;
        meteor.meteor$setEntity(Minecraft.getInstance().player);
        require(meteor.meteor$getEntity() == Minecraft.getInstance().player, "LB render state");
        var keyboard = new meteordevelopment.meteorclient.systems.hud.elements.keyboard.KeyboardHud();
        keyboard.remove();
        MeteorClient.LOG.info("MCL TEST native module adapters and local preview passed");
        int expected = AddonVersions.expectedModules();
        require(Modules.get().getCount() == expected, "module count");
        require(manager.isRootTaken("clear") && (manager.isRootTaken("meteor-clear") == numby), "command collision");
        manager.invalidate();
        manager.execute("mclalias CHECK AbC");
        var input = ".mcltest check A";
        var suggestions = manager.autoComplete(input, input.length()).join().getList();
        require(suggestions.stream().anyMatch(s -> s.apply(input).equals(".mcltest check AbC")), "suggestions");
        manager.execute("mcltest check AbC");
        require(commands == 2, "executors");
        checkChat();
        manager.execute("meteorhud list");
        for (var info : Hud.get().infos.values()) Hud.get().add(info);
        MeteorClient.LOG.info("MCL TEST command round trip passed, {} modules, {} HUD elements", expected, Hud.get().infos.size());
    }

    private static void checkSavedSettings(boolean restarted) {
        HudProbe.saved(restarted);
        var instructions = Modules.get().get("instructions");
        var debug = (meteordevelopment.meteorclient.settings.BoolSetting)instructions.settings.get("print-debug-info");
        var control = java.util.Arrays.stream(instructions.getContainedValues())
                .filter(v -> v.getName().equals(debug.name)).findFirst().orElseThrow();
        require(debug.get() == restarted && control.get().equals(restarted), "late setting did not survive restart");
        if (!restarted) {
            debug.set(true);
            require(Boolean.TRUE.equals(control.get()), "edit did not reach LiquidBounce");
            return;
        }
        var global = net.ccbluex.liquidbounce.features.global.GlobalManager.INSTANCE;
        for (var group : global.getContainedValues()) {
            require(!group.getName().startsWith("Meteor / "), "a temporary screen survived restart");
        }
        require(!Minecraft.getInstance().options.smoothCamera, "quick action replayed at startup");
        require(!Modules.get().get("confetti").isActive(), "temporary module switch survived restart");
        BindProbe.verify();
        require(!Modules.get().get(DiscordPresence.class).getEnabled(), "RPC test switch survived restart");
        MeteorClient.LOG.info("MCL TEST restart restored late setting without temporary windows or actions");
    }

    @EventHandler
    private void tick(TickEvent.Post event) {
        var mc = Minecraft.getInstance();
        try {
            ticks++;
            if (stage == 0 && mc.level == null && mc.gui.screen() != null && ticks > 45) {
                if (Files.exists(Path.of("restart.check"))) {
                    require(notices.isEmpty(), "unexpected startup notification");
                    checkSavedSettings(true);
                    stage = 5;
                    mc.stop();
                    return;
                }
                MetadataProbe.check(mc, this);
                stage = 1;
                var settings = new LevelSettings("mcl-test", GameType.CREATIVE,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings, WorldOptions.defaultWithRandomSeed(),
                        WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            } else if (stage == 1 && mc.level != null && mc.player != null) {
                EventProbe.start();
                InventoryProbe.start();
                stage = 2;
                ticks = 0;
            } else if (stage == 2 && ticks >= 60) {
                if (mc.gui.screen() != null) mc.gui.setScreen(null);
                // On software rendering, world ticks may start well before the loading screen
                // yields the first HUD frame. Keep the frame assertions and bound the wait.
                if (!EventProbe.hasFrames() && ticks < 240) return;
                require(notices.isEmpty(), "early notification " + notices);
                checkManagers();
                AccountWidgetProbe.check();
                FontProbe.check();
                checkWaypoints();
                checkLagIndicator();
                EventProbe.check(mc);
                InventoryProbe.check(mc);
                NoRenderProbe.check();
                AutoEatProbe.check();
                ItemScrollerProbe.check();
                BreakIndicatorsProbe.check(mc);
                SongProbe.check();
                FakePlayerProbe.check(mc);
                TextHudProbe.check(mc);
                HudPositionProbe.check(mc);
                HudProbe.check(mc);
                HudReplayProbe.check(mc);
                HudBatchProbe.check(mc);
                WidgetRefreshProbe.check(mc);
                TooltipProbe.check(mc);
                ContainerProbe.check(mc);
                InteractionProbe.check(mc);
                PromptProbe.check(mc);
                checkCommands();
                BlockIterator.iCareAboutAirBlocks();
                BlockIterator.register(1, 1, (pos, state) -> { firstOnly++; BlockIterator.disableCurrent(); });
                BlockIterator.register(1, 1, (pos, state) -> {
                    require(state == mc.level.getBlockState(pos), "wrong block state");
                    blocks++;
                });
                BlockIterator.after(() -> finishes++);
                stage = RespawnProbe.start(mc) ? 6 : 3;
                ticks = 0;
            } else if (stage == 6) {
                require(ticks < 240, "timed out waiting for local respawn");
                if (RespawnProbe.complete(mc)) {
                    stage = 3;
                    ticks = 0;
                }
            } else if (stage == 3 && ticks >= 15 && themeComplete(mc)) {
                require(firstOnly == 1 && blocks == 27 && finishes == 1, "block counts " + firstOnly + "/" + blocks + "/" + finishes);
                MeteorClient.LOG.info("MCL TEST block iterator passed");
                for (var info : Hud.get().infos.values()) require(Hud.get().remove(info), "remove " + info.name);
                MetadataProbe.checkModuleOwner(this);
                CloseProbe.check();
                if (Boolean.getBoolean("mcl.theme")) WindowTickProbe.check(mc);
                MeteorClient.EVENT_BUS.post((Object) new MCL_EXPECTED());
                var cancelled = MeteorClient.EVENT_BUS.post(new MCL_EXPECTED());
                require(recovered == 2 && last == 1 && cancelled.isCancelled(), "Orbit listener isolation");
                MeteorClient.LOG.info("MCL TEST Orbit listener isolation passed");
                BugNotifier.lb("MCL_EXPECTED", new IllegalStateException("test"));
                stage = 4;
                ticks = 0;
            } else if (stage == 4) {
                if (ticks == 5 && Boolean.getBoolean("mcl.theme")) {
                    require(windowClosures == 1, "window closure count " + windowClosures);
                    var global = net.ccbluex.liquidbounce.features.global.GlobalManager.INSTANCE;
                    for (var group : global.getContainedValues())
                        require(!group.getName().equals("Meteor / Sample"), "window controls leaked");
                    MeteorClient.LOG.info("MCL TEST temporary Meteor window cleanup passed");
                }
                // The native theme displays toasts over the bottom-right text probe for three seconds.
                if (CefDriver.enabled() && !notices.isEmpty() && ticks - lastNoticeTick == 16) {
                    String name = notices.size() == 1 ? "notice-addon.png" : "notice-lb.png";
                    Screenshot.grab(mc.gameDirectory, name, mc.gameRenderer.mainRenderTarget(), 1, component -> {});
                }
                boolean capture = CefDriver.enabled() ? notices.size() == 2 && ticks - lastNoticeTick == 85 : ticks == 25;
                if (capture) Screenshot.grab(mc.gameDirectory, "mcl-probe.png", mc.gameRenderer.mainRenderTarget(),
                        1, component -> screenshot = true);
                if (notices.size() >= 2 && screenshot) {
                    require(textFrames > 2, "no rendered glyphs");
                    font.texture.close();
                    require(notices.equals(List.of("MCL Addon Error ERROR: NullPointerException. check logs",
                            "MCL LB Error ERROR: IllegalStateException. check logs")), "unexpected notifications " + notices);
                    MeteorClient.LOG.info("MCL TEST real notifications passed");
                    if (Boolean.getBoolean("mcl.theme") && FabricLoader.getInstance().isModLoaded("meteorist"))
                        checkSavedSettings(false);
                    MeteorClient.LOG.info("MCL TEST complete");
                    stage = 5;
                    mc.stop();
                }
            }
        } catch (Throwable error) {
            stage = 5;
            MeteorClient.LOG.error("MCL TEST failed", error);
            mc.stop();
        }
    }
}
