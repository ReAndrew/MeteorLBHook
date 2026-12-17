package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.render.color.Color;

/** Allows add-ons to display and edit their in-memory waypoints using the LB theme. */
public class WaypointsModule extends Module {
    private static final Color GRAY = new Color(200, 200, 200);

    public WaypointsModule() {
        super(Categories.Render, "waypoints", "Edit Meteor waypoint settings.");
    }

    @Override public WWidget getWidget(GuiTheme theme) {
        var table = theme.table();
        initTable(theme, table);
        return table;
    }

    private void initTable(GuiTheme theme, WTable table) {
        table.clear();
        for (var point : Waypoints.get()) {
            var label = point.name.get();
            var name = table.add(theme.label(label)).widget();
            if (!Waypoints.checkDimension(point)) name.color = GRAY;
            var show = table.add(theme.checkbox(point.visible.get())).widget();
            show.action = () -> point.visible.set(show.checked);
            table.add(theme.button("Edit " + label)).widget().action = () -> mc.gui.setScreen(new WindowScreen(theme, label) {
                @Override public void initWidgets() { add(theme.settings(point.settings)); }
            });
            table.row();
        }
    }
}
