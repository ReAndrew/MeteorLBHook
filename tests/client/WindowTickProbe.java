package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorcompat.WindowBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class WindowTickProbe {
    private static final class MCL_EXPECTED_Window extends WidgetScreen {
        int ticks, posts, closures;
        Runnable action = () -> {};

        MCL_EXPECTED_Window(Screen parent) {
            super(GuiThemes.get(), "Window tick test");
            this.parent = parent;
            taskAfterRender = () -> posts++;
        }

        @Override public void initWidgets() { add(theme.button("Sample")); }
        @Override public void tick() { ticks++; action.run(); }
        @Override protected void onClosed() { closures++; }
    }

    static void check(Minecraft mc) {
        var gui = mc.gui;
        var previous = gui.screen();
        var parent = new Screen(Component.literal("Parent")) {};
        var replacement = new Screen(Component.literal("Replacement")) {};
        try {
            var broken = new MCL_EXPECTED_Window(parent);
            broken.action = () -> { throw new NullPointerException("test window tick"); };
            gui.setScreen(broken);
            WindowBridge.tick();
            WindowBridge.tick();
            if (broken.ticks != 1 || broken.closures != 1 || broken.posts != 0 || broken.taskAfterRender != null
                    || gui.screen() != parent) throw new AssertionError("Broken window retried or left open");

            var leaving = new MCL_EXPECTED_Window(parent);
            leaving.action = () -> gui.setScreen(replacement);
            gui.setScreen(leaving);
            WindowBridge.tick();
            if (leaving.closures != 1 || leaving.posts != 0 || gui.screen() != replacement)
                throw new AssertionError("Closed window ran deferred action");

            var first = new MCL_EXPECTED_Window(parent);
            var second = new MCL_EXPECTED_Window(parent);
            first.action = () -> gui.setScreen(second);
            second.taskAfterRender = () -> {
                second.posts++;
                throw new NullPointerException("test deferred action");
            };
            second.onClosed(() -> gui.setScreen(replacement));
            gui.setScreen(first);
            WindowBridge.tick();
            if (first.closures != 1 || first.posts != 0 || !WindowBridge.hosts(second)
                    || second.ticks != 0 || second.posts != 0) throw new AssertionError("Wrong window tick");
            WindowBridge.tick();
            WindowBridge.tick();
            if (second.ticks != 1 || second.posts != 1 || second.closures != 1 || gui.screen() != replacement)
                throw new AssertionError("Deferred failure replaced the callback screen");
        } finally {
            WindowBridge.close();
            gui.setScreen(previous);
        }
        MeteorClient.LOG.info("MCL TEST window tick failures, handoff and deferred callbacks passed");
    }
}
