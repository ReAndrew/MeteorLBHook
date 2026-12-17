package meteordevelopment.meteorclient.systems.config;

import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.FontFaceSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ModuleListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.ccbluex.liquidbounce.features.command.CommandManager;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.System;

/**
 * Meteor's global settings tree. Add-ons use it to register their own setting groups and to read
 * a few feature flags, so the shim exposes the members they touch instead of a null-returning stub.
 */
public class Config extends System<Config> {
    private static final Config INSTANCE = new Config();

    public final Settings settings = new Settings();
    private final SettingGroup sgVisual = settings.createGroup("Visual");
    public final Setting<Double> rainbowSpeed = sgVisual.add(new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
            .name("rainbow-speed").description("The global rainbow speed.").defaultValue(0.5)
            .range(0, 10).sliderMax(5).build());

    public final Setting<Boolean> titleScreenSplashes = sgVisual.add(new BoolSetting.Builder()
            .name("title-screen-splashes")
            .description("Show splash texts on the title screen.")
            .defaultValue(true)
            .build());

    public final Setting<Boolean> chatFeedback = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("chat-feedback").defaultValue(true).build());

    public final Setting<Boolean> customFont = sgVisual.add(new BoolSetting.Builder()
            .name("custom-font").defaultValue(false).build());
    public final Setting<FontFace> font = sgVisual.add(new FontFaceSetting.Builder().name("font").build());
    private final SettingGroup sgModules = settings.createGroup("Modules");
    public final Setting<List<Module>> hiddenModules = sgModules.add(new ModuleListSetting.Builder()
            .name("hidden-modules").build());
    public final Setting<Integer> moduleSearchCount = sgModules.add(new IntSetting.Builder()
            .name("module-search-count").defaultValue(8).min(1).sliderMax(12).build());
    public final Setting<Boolean> moduleAliases = sgModules.add(new BoolSetting.Builder()
            .name("search-module-aliases").defaultValue(true).build());
    public final Setting<Integer> rotationHoldTicks = settings.createGroup("Rotations").add(new IntSetting.Builder()
            .name("rotation-hold").defaultValue(1).build());
    public final Setting<String> prefix = settings.createGroup("Chat").add(new StringSetting.Builder()
            .name("prefix").defaultValue(CommandManager.GlobalSettings.INSTANCE.getPrefix()).build());

    public Config() {
        super("config");
    }

    public static Config get() {
        return INSTANCE;
    }
}
