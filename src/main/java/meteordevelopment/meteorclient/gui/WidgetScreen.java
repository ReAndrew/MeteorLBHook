package meteordevelopment.meteorclient.gui;

import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorcompat.WindowBridge;
import meteordevelopment.meteorcompat.BugNotifier;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Collects an add-on's widget tree without putting a second screen on the Minecraft GUI. */
public abstract class WidgetScreen extends Screen {
    public Runnable taskAfterRender;
    protected Runnable enterAction;
    public Screen parent;
    protected final GuiTheme theme;
    public boolean locked, lockedAllowClose;
    public double animProgress;
    protected boolean firstInit = true;
    private boolean finished;
    private final WContainer root;
    private final List<Runnable> onClosed = new ArrayList<>();

    public WidgetScreen(GuiTheme theme, String title) {
        super(Component.literal(title));
        this.theme = theme;
        root = theme.verticalList();
    }

    public final WContainer widgets() { return root; }
    public <W extends WWidget> Cell<W> add(W widget) { return root.add(widget); }
    public void clear() { root.clear(); }
    public void invalidate() { root.invalidate(); }
    public abstract void initWidgets();

    @Override
    protected void init() {
        finished = false;
        try {
            if (!firstInit) clear();
            initWidgets();
            firstInit = false;
            if (minecraft.gui.screen() == this) WindowBridge.open(this);
        } catch (Exception | LinkageError error) {
            BugNotifier.report(getClass().getName() + " / initWidgets", error);
            if (minecraft.gui.screen() == this) minecraft.gui.setScreen(parent);
        }
    }

    public void reload() { clear(); initWidgets(); }
    public void onClosed(Runnable action) { onClosed.add(action); }
    protected void onClosed() {}

    @Override
    public void removed() {
        if (!WindowBridge.hosts(this)) finish();
    }

    public final void finish() {
        if (finished) return;
        finished = true;
        var callbacks = List.copyOf(onClosed);
        onClosed.clear();
        closeCallback(this::onClosed);
        callbacks.forEach(this::closeCallback);
    }

    private void closeCallback(Runnable callback) {
        try { callback.run(); }
        catch (Throwable error) {
            var type = getClass();
            BugNotifier.report((type.isAnonymousClass() ? type.getName() : type.getSimpleName()) + " / onClosed", error);
        }
    }

    public boolean toClipboard() { return false; }
    public boolean fromClipboard() { return false; }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
        return !locked && (root.keyPressed(input) || super.keyPressed(input));
    }
    @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                            int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) extractPanorama(graphics, delta);
    }
    @Override public boolean isPauseScreen() { return false; }
}
