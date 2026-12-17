package meteordevelopment.meteorclient.gui.tabs;

import meteordevelopment.meteorclient.gui.tabs.builtin.*;
import java.util.ArrayList;
import java.util.List;

public final class Tabs {
    private static final List<Tab> builtins = List.of(new ModulesTab(), new ConfigTab(), new GuiTab(),
            new FriendsTab(), new ProfilesTab(), new MacrosTab(), new HudTab());
    private static final List<Tab> tabs = new ArrayList<>();

    private Tabs() {}

    public static void init() {}

    public static void add(Tab tab) {
        if (tab != null && !tabs.contains(tab)) tabs.add(tab);
    }

    public static List<Tab> get() { return List.copyOf(tabs); }

    public static Tab get(Class<? extends Tab> type) {
        for (var tab : tabs.reversed()) if (type == tab.getClass()) return tab;
        for (var tab : builtins) if (type == tab.getClass()) return tab;
        return null;
    }
}
