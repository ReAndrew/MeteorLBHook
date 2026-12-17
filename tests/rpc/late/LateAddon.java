package test.late;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.gui.screens.Screen;

public final class LateAddon extends MeteorAddon {
    public static int instances, categories, starts, screens;
    private final Category category = new Category("Late Test");
    public Module module;
    public BoolSetting flag;

    public LateAddon() { instances++; }
    @Override public String getPackage() { return "test.late"; }

    @Override public void onRegisterCategories() {
        categories++;
        Modules.registerCategory(category);
    }

    @Override public void onInitialize() {
        assert categories == 1;
        starts++;
        module = new Module(category, "late-test", "Late test module", "old-late-name") {};
        Modules.get().add(module);
        // Deliberately added after registration, like a setting supplied by a command or tab.
        flag = module.settings.getDefaultGroup().add(new BoolSetting.Builder().name("late-flag").defaultValue(false).build());
        Tabs.add(new Tab("Late Tab") {
            @Override public boolean isScreen(Screen screen) { return screen instanceof TabScreen s && s.tab == this; }
            @Override public TabScreen createScreen(GuiTheme theme) {
                return new TabScreen(theme, this) {
                    @Override public void initWidgets() {
                        screens++;
                        add(theme.button("Reset flag")).widget().action = flag::reset;
                    }
                };
            }
        });
    }
}
