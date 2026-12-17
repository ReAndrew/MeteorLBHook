package test.hontungui;

import com.mojang.blaze3d.systems.RenderSystem;
import cz.honzasik.hontun.Hontun;
import cz.honzasik.hontun.gui.tabs.HontunTab;
import cz.honzasik.hontun.gui.theme.HontunGuiTheme;
import cz.honzasik.hontun.gui.mixin.meteorclient.*;
import cz.honzasik.hontun.gui.render.rounded.modern.HontunRenderPipelines;
import cz.honzasik.hontun.gui.util.SettingWatcher;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.FontInfo;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorcompat.WidgetBridge;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.config.ConfigSystem;
import net.ccbluex.liquidbounce.config.gson.GsonInstanceKt;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;

import java.util.Arrays;
import java.util.Set;

/** Exercises Hontun's unchanged GUI accessors and get() injection with real LiquidBounce controls. */
public final class HontunGuiProbe extends MeteorAddon {
    private boolean compiledOnce;
    @Override public String getPackage() { return "test.hontungui"; }

    @Override @SuppressWarnings("unchecked")
    public void onInitialize() {
        var theme = GuiThemes.get();
        var detached = new HontunGuiTheme();
        Hontun.THEME = detached;
        GuiThemes.add(detached);
        HontunTab.register();
        MeteorClient.LOG.info("MCL TEST Hontun original theme and tab registered");
        var screen = new WindowScreen(theme, "Fixture") {
            @Override public void initWidgets() {}
        };
        var root = ((WidgetScreenAccessor) screen).hontun$root();
        var window = ((WindowScreenAccessor) screen).hontun$window();
        if (root != screen.widgets() || root.cells.get(0).widget() != window
                || !GuiThemesAccessor.hontun$themesFolder().getName().equals("themes")
                || !((GuiRendererAccessor) new GuiRenderer()).hontun$getScissorStack().isEmpty())
            throw new AssertionError("Hontun GUI structure");
        var scroll = (WViewScrollAccessor) window.view;
        scroll.hontun$setScroll(3.5);
        scroll.hontun$setTargetScroll(8);
        if (scroll.hontun$getScroll() != 3.5 || scroll.hontun$getTargetScroll() != 8
                || !Double.isFinite(scroll.hontun$getActualHeight()))
            throw new AssertionError("Hontun scroll");
        try {
            for (String type : new String[]{
                "renderer.Fonts",
                "gui.renderer.GuiRenderer",
                "gui.tabs.builtin.GuiTab$GuiScreen",
                "gui.GuiThemes",
                "gui.themes.meteor.MeteorWidget",
                "gui.screens.ProxiesImportScreen",
                "settings.Setting",
                "gui.tabs.Tab",
                "renderer.text.VanillaTextRenderer",
                "gui.screens.settings.ColorSettingScreen$WBrightnessQuad",
                "gui.widgets.containers.WContainer",
                "gui.widgets.input.WDropdown",
                "gui.widgets.containers.WWindow$WHeader",
                "gui.screens.settings.ColorSettingScreen$WHueQuad",
                "gui.widgets.input.WSlider",
                "gui.widgets.input.WTextBox",
                "gui.widgets.containers.WView",
                "gui.widgets.WWidget",
                "systems.modules.render.WaypointsModule",
                "gui.WidgetScreen",
                "gui.WindowScreen"}) {
                Class.forName("meteordevelopment.meteorclient." + type, false, getClass().getClassLoader());
            }
            if (GuiThemes.get() != theme || !"LiquidBounce".equals(theme.name)) throw new AssertionError("Wrong GUI theme");
            MeteorClient.LOG.info("MCL TEST 26 Hontun GUI mixins, 21 Meteor targets and active LiquidBounce theme passed");
        } catch (ClassNotFoundException missing) { throw new AssertionError(missing); }

        var settings = new Settings();
        var group = settings.getDefaultGroup();
        var gate = group.add(new BoolSetting.Builder().name("gate").defaultValue(false).build());
        var flag = group.add(new BoolSetting.Builder().name("flag").defaultValue(true).visible(gate::get).build());
        var visible = ((SettingAccessor) flag).hontun$getVisible();
        screen.add(theme.settings(settings));
        var panel = WidgetBridge.group("Fixture", root, Runnable::run);
        var toggle = (Value<Boolean>) panel.get().stream().filter(v -> v.getName().equals("gate")).findFirst().orElseThrow();
        for (boolean state : new boolean[]{false, true, false}) {
            toggle.set(state);
            SettingWatcher.start();
            boolean shown;
            Set<?> reads;
            try { shown = visible.isVisible(); }
            finally { reads = SettingWatcher.stop(); }
            var form = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
            if (shown != state || !reads.equals(Set.of(gate))
                    || form.getAsJsonArray("value").size() != (state ? 2 : 1))
                throw new AssertionError("Hontun visibility or LB serialization " + form);
        }
        screen.finish();
        MeteorClient.EVENT_BUS.subscribe(this);
        MeteorClient.LOG.info("MCL TEST Hontun GUI accessors, setting dependencies and LB visibility passed");
    }

    @SuppressWarnings("unchecked")
    private static void checkTab() {
        var tabs = (ValueGroup) Arrays.stream(GlobalManager.INSTANCE.getContainedValues())
                .filter(v -> v.getName().equals("Meteor Tabs")).findFirst().orElseThrow();
        var pane = (ValueGroup) Arrays.stream(tabs.getContainedValues())
                .filter(v -> v.getName().equals("Hontun")).findFirst().orElseThrow();
        var form = ConfigSystem.INSTANCE.serializeValueGroup(pane, GsonInstanceKt.getInteropGson());
        var count = form.getAsJsonArray("value").size();
        var light = (Value<Boolean>) Arrays.stream(pane.getContainedValues())
                .filter(v -> v.getName().equals("light-mode")).findFirst().orElseThrow();
        var setting = Hontun.THEME.lightMode;
        boolean initial = setting.get();
        for (boolean selected : new boolean[]{!initial, initial}) {
            light.set(selected);
            if (setting.get() != selected || !GuiThemes.get().name.equals("LiquidBounce"))
                throw new AssertionError("Hontun tab value or active LB theme");
        }
        MeteorClient.LOG.info("MCL TEST Hontun tab in LB and light-mode round trip passed ({} controls)", count);
    }

    @EventHandler
    private void ready(TickEvent.Post event) {
        if (compiledOnce || !MeteorClient.mc.isGameLoadFinished()) return;
        compiledOnce = true;
        checkTab();
        var family = Fonts.getFamily("Lexend Deca");
        if (family == null || !family.hasType(FontInfo.Type.Regular) || !family.hasType(FontInfo.Type.Bold)
                || !Fonts.DEFAULT_FONT.info.family().equals("Inter"))
            throw new AssertionError("Hontun fonts or LB default");
        MeteorClient.LOG.info("MCL TEST Hontun Lexend Deca fonts and LB Inter default passed");
        PipelineProbe.main(new String[0]);
        var original = HontunRenderPipelines.ROUNDED_UI;
        var compiled = RenderSystem.getCompiledPipeline(original);
        if (compiled.isClosed() || compiled != RenderSystem.getCompiledPipeline(original))
            throw new AssertionError("Pipeline not cached");
        MeteorClient.LOG.info("MCL TEST Hontun ROUNDED_UI GPU compilation and cache passed");
    }

    @EventHandler
    private void render(Render2DEvent event) {
        if (compiledOnce && MeteorClient.mc.player != null && MeteorClient.mc.gui.screen() == null)
            HontunRoundedProbe.draw(event);
    }
}
