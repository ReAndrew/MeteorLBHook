package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WidgetScreen;

final class CloseProbe {
    private static final class MCL_EXPECTED_Close extends WidgetScreen {
        int count;
        MCL_EXPECTED_Close() { super(GuiThemes.get(), "Close test"); }
        @Override public void initWidgets() {}
        @Override protected void onClosed() {
            count++;
            finish();
            throw new NullPointerException("test close");
        }
    }

    static void check() {
        var window = new MCL_EXPECTED_Close();
        window.onClosed(() -> window.count++);
        window.onClosed(() -> window.count++);
        window.finish();
        window.finish();
        if (window.count != 3) throw new AssertionError("Close callbacks " + window.count);
        MeteorClient.LOG.info("MCL TEST isolated window close callbacks and reentry passed");
    }
}
