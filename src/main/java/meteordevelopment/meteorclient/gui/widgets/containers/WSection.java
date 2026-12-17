package meteordevelopment.meteorclient.gui.widgets.containers;

import meteordevelopment.meteorclient.gui.widgets.WWidget;

public abstract class WSection extends WVerticalList {
    public Runnable action;
    protected String title;
    protected boolean expanded;
    protected double animProgress;
    protected final WWidget headerWidget;

    public WSection(String title, boolean expanded, WWidget headerWidget) {
        this.title = title;
        this.expanded = expanded;
        this.headerWidget = headerWidget;
    }

    @Override public void init() {
        if (headerWidget != null) add(headerWidget);
    }

    public void setExpanded(boolean value) { expanded = value; }
    public boolean isExpanded() { return expanded; }
    protected abstract WHeader createHeader();

    protected abstract class WHeader extends WHorizontalList {
        protected String title;
        public WHeader(String title) { this.title = title; }
        protected void onClick() {
            setExpanded(!expanded);
            if (action != null) action.run();
        }
    }
}
