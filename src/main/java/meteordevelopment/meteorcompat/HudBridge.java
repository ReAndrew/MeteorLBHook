package meteordevelopment.meteorcompat;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.systems.hud.*;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.minecraft.client.Minecraft;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Expose one configurable instance per registered HUD type in the current LiquidBounce theme. */
public final class HudBridge {
    private static final Map<HudElementInfo<?>, Panel> panels = new IdentityHashMap<>();
    private static ValueGroup root;

    private HudBridge() {}

    static void install(MeteorCompatAddon addon) {
        if (root != null) return;
        var hud = Hud.get();
        root = new ValueGroup("Meteor HUD");
        for (var info : List.copyOf(hud.infos.values())) register(info);
        addon.registerValueGroup(GlobalManager.INSTANCE, root);
    }

    public static <T extends HudElement> void register(HudElementInfo<T> info) {
        if (root == null || panels.containsKey(info)) return;
        try {
            // An add-on can already have added an element during its initialization.
            @SuppressWarnings("unchecked") T current = (T) Hud.get().mounted(info);
            T element = current == null ? info.create() : current;
            if (current == null && element.isActive()) element.toggle();
            var panel = new Panel(element);
            SettingBridge.attach(element.settings, panel);
            if (info.hasPresets()) {
                var theme = GuiThemes.get();
                var list = theme.verticalList();
                for (var preset : info.presets) {
                    list.add(theme.button(preset.title)).widget().action = () -> preset.callback.accept(element);
                }
                panel.tree(WidgetBridge.group("Presets", list, panel::applyPreset));
            }
            root.tree(panel);
            if (root.getKey() != null) panel.walkKeyPath(root.getKey());
            panels.put(info, panel);
            if (root.getBase() != null) ClickGuiRefresh.request();
        } catch (Exception | LinkageError error) {
            BugNotifier.report(info.name + " / HUD", error);
        }
    }

    public static HudElement instance(HudElementInfo<?> info) {
        var panel = panels.get(info);
        return panel == null ? info.create() : panel.element;
    }

    public static void visibilityChanged(HudElement element) {
        var panel = panels.get(element.info);
        if (panel == null || panel.element != element) return;
        if (panel.getEnabled() != element.isActive()) {
            panel.setEnabled(element.isActive());
            ClickGuiRefresh.invalidateCache();
        }
        Hud.get().syncVisibility(element);
    }

    /** Custom offsets are measured from an anchor in scaled GUI pixels. */
    public static boolean layout(HudElement element, int row) {
        var panel = panels.get(element.info);
        if (panel == null || panel.element != element) {
            element.updatePos();
            return false;
        }
        var box = element.box;
        boolean custom = panel.position.getEnabled();
        box.xAnchor = custom ? panel.xAnchor.get().source() : XAnchor.Left;
        box.yAnchor = custom ? panel.yAnchor.get().source() : YAnchor.Top;
        box.setPos(custom ? panel.x.get() : 10, custom ? panel.y.get() : row);
        element.updatePos();
        return !custom;
    }

    private static final class Panel extends ToggleableValueGroup {
        final HudElement element;
        final ToggleableValueGroup position = tree(new ToggleableValueGroup(this, "Custom Position", false, List.of()) {});
        final Value<Integer> x = position.integer("X", 10, -2048, 2048);
        final Value<Integer> y = position.integer("Y", 10, -2048, 2048);
        final Value<SettingBridge.Option<XAnchor>> xAnchor = SettingBridge.enumControl(position, "X Anchor", XAnchor.Left);
        final Value<SettingBridge.Option<YAnchor>> yAnchor = SettingBridge.enumControl(position, "Y Anchor", YAnchor.Top);
        private record Applied(JsonObject request, long tick) {}
        private volatile JsonObject submitted;
        private volatile Applied lastPreset;

        private void applyPreset(Runnable task) {
            var form = submitted;
            Minecraft.getInstance().execute(() -> {
                try {
                    task.run();
                    lastPreset = form == null ? null : new Applied(form, ClickGuiRefresh.ticks());
                    ClickGuiRefresh.request();
                } catch (Throwable error) { BugNotifier.report(element.info.name + " / preset", error); }
            });
        }

        @Override public void prepareDeserialize(JsonObject request) {
            if (!element.info.hasPresets() || !request.has("valueType")) return;
            // The theme submits all controls on every edit. A repeated or in-flight submit
            // must not write the pre-preset text and delay back over the add-on's edits.
            var current = new JsonObject();
            var fields = request.getAsJsonArray("value");
            for (var field : fields) {
                var entry = field.getAsJsonObject();
                if (entry.has("value")) current.add(entry.get("name").getAsString(), entry.get("value").deepCopy());
            }
            var last = lastPreset;
            // A deliberate paste in a refreshed form can be byte-for-byte identical to the
            // original PUT. Only coalesce retries through the first refresh tick.
            if (last != null && ClickGuiRefresh.ticks() - last.tick() <= 1 && current.equals(last.request())) {
                request.add("value", new com.google.gson.JsonArray());
                return;
            }
            if (ClickGuiRefresh.requested() && last != null) {
                fields.asList().removeIf(field -> {
                    var entry = field.getAsJsonObject();
                    String name = entry.get("name").getAsString();
                    return !name.equals("Presets") && entry.has("value") && entry.get("value").equals(last.request().get(name));
                });
            }
            lastPreset = null;
            submitted = current;
        }

        Panel(HudElement element) {
            super(null, element.info.name, element.isActive(), List.of());
            this.element = element;
            getEnabledValue().onChanged(enabled -> {
                if (enabled != element.isActive()) element.toggle();
            });
        }
    }
}
