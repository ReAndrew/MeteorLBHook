package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.TreeSet;

/** Hosts a standalone Meteor screen in the active theme for the lifetime of one LB ClickGUI. */
public final class WindowBridge {
    private static WidgetScreen source;
    private static Screen target;
    private static ValueGroup panel;
    private WindowBridge() {}

    public static boolean hosts(WidgetScreen screen) { return source == screen; }

    public static void open(WidgetScreen screen) {
        var mc = Minecraft.getInstance();
        close();
        if (mc.gui.screen() != screen) return;
        source = screen;
        try {
            var global = GlobalManager.INSTANCE;
            var names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            for (var value : global.getContainedValues()) names.add(value.getName());
            var title = screen.getTitle().getString();
            String base = title.isBlank() ? "Meteor Window" : "Meteor / " + title;
            String name = base;
            for (int i = 2; !names.add(name); i++) name = base + " " + i;
            panel = WidgetBridge.group(name, screen.widgets(), task -> mc.execute(() -> {
                if (screen != source || mc.gui.screen() != target) return;
                try { task.run(); }
                catch (Exception | LinkageError error) { BugNotifier.report(title + " / GUI", error); }
            }));
            // The screen is ephemeral, even for fields backed by a Meteor Settings object.
            for (var value : panel.getContainedValues()) value.notPersistent();
            if (panel.getContainedValues().length != 0) {
                global.tree(panel);
                if (global.getKey() != null) panel.walkKeyPath(global.getKey());
            }
            var redirect = GuiThemes.get().modulesScreen();
            redirect.parent = screen.parent;
            mc.gui.setScreen(redirect);
            target = mc.gui.screen();
            if (!GuiThemes.get().isModulesScreen(target)) close();
        } catch (Exception | LinkageError error) {
            BugNotifier.lb("Meteor window", error);
            if (mc.gui.screen() == screen) mc.gui.setScreen(screen.parent);
            close();
        }
    }

    public static void tick() {
        var screen = source;
        if (screen == null) return;
        var host = target;
        var gui = Minecraft.getInstance().gui;
        if (gui.screen() != host) {
            close();
            return;
        }
        boolean failed = false;
        try {
            screen.tick();
            if (source == screen && target == host && gui.screen() == host && screen.taskAfterRender != null) {
                var action = screen.taskAfterRender;
                screen.taskAfterRender = null;
                action.run();
            }
        } catch (Throwable error) {
            var type = screen.getClass();
            BugNotifier.report((type.isAnonymousClass() ? type.getName() : type.getSimpleName()) + " / tick", error);
            failed = true;
        }
        // Both the tick and the close callbacks may have opened another window.
        if (source == screen && target == host && (failed || gui.screen() != host)) {
            close();
            if (failed && source == null && gui.screen() == host) gui.setScreen(screen.parent);
        }
    }

    public static void close() {
        if (source == null) return;
        var screen = source;
        var previous = panel;
        source = null;
        target = null;
        panel = null;
        screen.taskAfterRender = null;
        if (previous != null) GlobalManager.INSTANCE.get().removeIf(value -> value == previous);
        try { screen.finish(); }
        catch (Exception | LinkageError error) { BugNotifier.report("Meteor window / close", error); }
    }
}
