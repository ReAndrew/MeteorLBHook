package meteordevelopment.meteorclient.gui.widgets.input;

import meteordevelopment.meteorclient.gui.utils.CharFilter;
import meteordevelopment.meteorclient.gui.widgets.WWidget;

/** Editing and focus belong to LiquidBounce's text field. */
public abstract class WTextBox extends WWidget {
    public interface ICompletionItem {
        boolean isSelected();
        void setSelected(boolean selected);
        String getCompletion();
    }
    public interface Renderer {
        void render(meteordevelopment.meteorclient.gui.renderer.GuiRenderer renderer, double x, double y,
                    String text, meteordevelopment.meteorclient.utils.render.color.Color color);
        default java.util.List<String> getCompletions(String text,int cursor) { return java.util.List.of(); }
    }
    public Runnable action, actionOnUnfocused;
    protected String text, placeholder;
    protected CharFilter filter;
    protected int cursor;
    public WTextBox(String text, CharFilter filter, Class<? extends Renderer> renderer) {
        this(text, "", filter, renderer);
    }
    public WTextBox(String text, String placeholder, CharFilter filter, Class<? extends Renderer> renderer) {
        set(text);
        this.placeholder = placeholder;
        this.filter = filter;
    }
    public String get() { return text; }
    public void set(String value) { text = value == null ? "" : value; cursor = text.length(); }
    public void setCursorMax() { cursor = text.length(); }
    public void setFocused(boolean focused) { if (!focused && actionOnUnfocused != null) actionOnUnfocused.run(); }
    public String validate(String value) {
        if (filter != null) for (int i=0; i<value.length(); i++)
            if (!filter.filter(value.substring(0,i),value.charAt(i))) return text;
        return value;
    }
}
