package test.mcl;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorcompat.StandIns;
import meteordevelopment.meteorcompat.WidgetBridge;
import net.ccbluex.liquidbounce.config.ConfigSystem;
import net.ccbluex.liquidbounce.config.gson.GsonInstanceKt;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.ValueType;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.minecraft.client.Minecraft;

/** Replay the stock theme's full-panel edits on a disposable module. */
final class WidgetRefreshProbe {
    private static Value<?> find(ValueGroup group, String name) {
        for (var value : group.getContainedValues()) if (value.getName().equals(name)) return value;
        return null;
    }

    private static JsonObject click(ValueGroup group, String button) {
        var request = ConfigSystem.INSTANCE.serializeValueGroup(group, GsonInstanceKt.getInteropGson());
        for (var element : request.getAsJsonArray("value")) {
            var value = element.getAsJsonObject();
            if (!button.equals(value.get("name").getAsString())) continue;
            value.addProperty("value", !value.get("value").getAsBoolean());
            ConfigSystem.INSTANCE.deserializeValueGroup(group, request);
            return request;
        }
        throw new AssertionError("Missing action " + button);
    }

    static void check(Minecraft mc) {
        var theme = GuiThemes.get();
        var root = theme.verticalList();
        var fields = new Settings();
        var mirrored = fields.getDefaultGroup().add(new BoolSetting.Builder().name("mirrored").defaultValue(false).build());
        root.add(theme.settings(fields));
        var add = root.add(theme.button("Add")).widget();
        var rows = root.add(theme.verticalList()).widget();
        var label = theme.label("Pending");
        var selected = theme.checkbox(false);
        int[] calls = new int[3];
        selected.action = () -> calls[2]++;
        add.action = () -> {
            calls[1]++;
            rows.clear();
            rows.add(label);
            rows.add(theme.blockPosEdit(mc.player.blockPosition()));
            rows.add(selected);
        };
        var fixture = new Module(StandIns.CATEGORY, "widget-refresh-fixture", "Test") {
            @Override public WWidget getWidget(GuiTheme theme) { calls[0]++; return root; }
        };
        var sibling = fixture.bool("Sibling", true);
        fixture.walkKeyPath(null);
        WidgetBridge.attach(fixture);
        WidgetBridge.attach(fixture);
        var panel = (ValueGroup) find(fixture, "Meteor Widgets");
        try {
            var field = find(panel, "mirrored");
            var edit = click(panel, "Add");
            var position = find(panel, "Pending");
            if (position == null || position.getKey() == null || !Boolean.TRUE.equals(find(panel, "Add").get()))
                throw new AssertionError("Missing row immediately after edit");
            ConfigSystem.INSTANCE.deserializeValueGroup(panel, edit);
            for (int i = 0; i < 40; i++) WidgetBridge.tick();
            if (calls[0] != 1 || calls[1] != 1 || position != find(panel, "Pending"))
                throw new AssertionError("Repeated construction or action");
            label.set("Done");
            selected.checked = true;
            WidgetBridge.tick();
            if (find(panel, "Pending") != null || find(panel, "Done") == null
                    || !Boolean.TRUE.equals(find(panel, "Toggle").get()) || calls[2] != 0)
                throw new AssertionError("Status mirror dispatched an action");
            click(panel, "Toggle");
            if (selected.checked || calls[2] != 1 || calls[1] != 1) throw new AssertionError("Replayed action");
            selected.checked = true;
            WidgetBridge.tick();
            click(panel, "Toggle");
            if (selected.checked || calls[2] != 2 || calls[1] != 1) throw new AssertionError("Suppressed fresh toggle");

            rows.clear();
            var first = rows.add(theme.blockPosEdit(mc.player.blockPosition()));
            var target = mc.player.blockPosition().above();
            var second = rows.add(theme.blockPosEdit(target)).widget();
            rows.add(theme.button("Remove")).widget().action = () -> rows.remove(first);
            WidgetBridge.tick();
            var remove = click(panel, "Remove");
            WidgetBridge.tick();
            ConfigSystem.INSTANCE.deserializeValueGroup(panel, remove.deepCopy());
            if (find(panel, "Position 2") != null || find(panel, "Position") == null || !target.equals(second.get()))
                throw new AssertionError("Repeated removal overwrote the next row");
            rows.clear();
            WidgetBridge.tick();
            mirrored.set(true);
            if (find(panel, "Done") != null || find(panel, "mirrored") != field || !Boolean.TRUE.equals(field.get())
                    || !sibling.get() || find(fixture, "Sibling") != sibling)
                throw new AssertionError("Stale row or replaced setting");
        } finally {
            fixture.drop(panel);
            WidgetBridge.tick();
        }
        MeteorClient.LOG.info("MCL TEST dynamic widgets, unchanged controls and no action replay passed");
        var walker = Modules.get().get("walkerist");
        if (walker != null) checkWalker(walker);
    }

    private static void checkWalker(Module walker) {
        var panel = (ValueGroup) find(walker, "Meteor Widgets");
        var play = walker.settings.get("auto-play", Boolean.class);
        boolean original = play.get();
        // Play and Pause are always present. Only the input position exists before the first row.
        var names = panel.get().stream().map(Value::getName).toList();
        if (walker.isActive() || panel.get().stream().filter(v -> v.getValueType() == ValueType.VECTOR3_I).count() != 1)
            throw new AssertionError("Expected empty Walkerist queue, found " + names);
        try {
            play.set(false);
            var add = click(panel, "Add");
            ConfigSystem.INSTANCE.deserializeValueGroup(panel, add);
            if (find(panel, "Pending") == null || find(panel, "Pending 2") != null
                    || !find(panel, "Pending").get().equals(find(panel, "Position").get()))
                throw new AssertionError("Walkerist queue insertion " + panel.get().stream().map(Value::getName).toList());
            click(panel, "Remove");
            var restored = panel.get().stream().map(Value::getName).toList();
            if (!restored.equals(names)) throw new AssertionError("Walkerist queue removal " + restored);
        } finally {
            play.set(original);
        }
        MeteorClient.LOG.info("MCL TEST Walkerist offline Add / Remove round trip passed");
    }
}
