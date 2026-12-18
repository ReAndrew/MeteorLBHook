package meteordevelopment.meteorclient.gui.renderer;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.MouseButtonEvent;

/** Draw debug outlines into the current extraction pass without replacing the LB screen. */
public class GuiDebugRenderer {
    private static final Color CELL = new Color(25, 225, 25);
    private static final Color WIDGET = new Color(25, 25, 225);
    private final Renderer2D lines = new Renderer2D(false);

    public void render(WWidget widget) {
        if (widget == null || Renderer2D.graphics == null) return;
        lines.begin();
        draw(widget);
        lines.render();
    }

    private void draw(WWidget widget) {
        lines.boxLines(widget.x, widget.y, widget.width, widget.height, WIDGET);
        if (widget instanceof WContainer container) for (var cell : container.cells) {
            lines.boxLines(cell.x, cell.y, cell.width, cell.height, CELL);
            draw(cell.widget());
        }
    }

    public void mouseReleased(WWidget widget, MouseButtonEvent click, int depth) {
        if (widget == null) return;
        MeteorClient.LOG.info("GUI depth {} {}", depth, widget.getClass().getName());
        if (widget instanceof WContainer container) for (var cell : container.cells) {
            if (cell.widget().isOver(click.x(), click.y())) mouseReleased(cell.widget(), click, depth + 1);
        }
    }
}
