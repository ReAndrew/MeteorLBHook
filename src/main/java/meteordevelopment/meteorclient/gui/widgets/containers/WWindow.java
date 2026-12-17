package meteordevelopment.meteorclient.gui.widgets.containers;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.pressable.WTriangle;
import java.util.function.Consumer;

public abstract class WWindow extends WVerticalList {
    public double padding;
    public Consumer<WContainer> beforeHeaderInit;
    public String id;
    public final WWidget icon;
    protected final String title;
    protected WHeader header;
    public WView view;
    protected boolean dragging, expanded = true, dragged, moved;
    protected double animProgress, movedX, movedY;

    public WWindow(WWidget icon, String title) {
        this.icon = icon;
        this.title = title;
    }

    @Override public void init() {
        view = theme.view();
        // Keep a header for add-ons which inspect the window. LB draws its own disclosure control.
        header = header(icon);
        if (header != null) {
            header.theme = theme;
            header.parent = this;
            header.init();
        }
        if (beforeHeaderInit != null) beforeHeaderInit.accept(this);
    }

    protected abstract WHeader header(WWidget icon);
    public void setExpanded(boolean value) { expanded = value; }

    public abstract class WHeader extends WContainer {
        private WTriangle triangle;
        public WHeader(WWidget icon) {}

        @Override public void init() {
            triangle = add(theme.triangle()).widget();
            triangle.action = () -> setExpanded(!expanded);
        }

        @Override public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (triangle != null) triangle.rotation = expanded ? 0 : -90;
            return super.render(renderer, mouseX, mouseY, delta);
        }
    }
}
