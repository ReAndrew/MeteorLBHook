package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.elements.TextHud;
import meteordevelopment.meteorcompat.HudBridge;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.config.types.list.ChoiceListValue;
import net.ccbluex.liquidbounce.features.command.CommandManager;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.minecraft.client.Minecraft;

final class HudProbe {
    private static final String LAG = "lag-notifier";
    private record Preset(String name, String title, String text) {}
    private static final Preset[] PRESETS = {
            new Preset("numby-text", "Kills", "Kills: #1{numbyhack.kills}"),
            new Preset("meteorist", "Fall Distance", "Fall distance: #1{round(meteorist.fall_distance, 1)}")
    };

    private static Value<?> control(ValueGroup group, String name) {
        Value<?> found = null;
        for (var value : group.getContainedValues()) if (value.getName().equals(name)) {
            if (found != null) throw new AssertionError("duplicate HUD control " + name);
            found = value;
        }
        if (found == null) throw new AssertionError("missing HUD control " + group.getName() + " / " + name);
        return found;
    }

    private static ToggleableValueGroup panel(String name) {
        return (ToggleableValueGroup) control((ValueGroup) control(GlobalManager.INSTANCE, "Meteor HUD"), name);
    }

    private static HudElement expect(String name, boolean visible) {
        HudElement active = null;
        for (var element : Hud.get()) if (element.info.name.equals(name)) {
            if (!element.isActive()) throw new AssertionError("inactive HUD element still mounted " + name);
            if (active != null) throw new AssertionError("duplicate HUD element " + name);
            active = element;
        }
        if ((active != null) != visible || panel(name).getEnabled() != visible)
            throw new AssertionError("HUD visibility " + name + " expected " + visible);
        return active;
    }

    @SuppressWarnings("unchecked")
    static void check(Minecraft mc) {
        if (mc.player == null) throw new AssertionError("HUD probe requires a world");
        var lag = panel(LAG);
        var commands = CommandManager.INSTANCE;
        for (var name : Hud.get().infos.keySet()) expect(name, false);
        commands.execute("meteorhud add " + LAG);
        var first = expect(LAG, true);
        commands.execute("meteorhud add " + LAG);
        if (first != expect(LAG, true)) throw new AssertionError("HUD replaced on second add");
        commands.execute("meteorhud remove " + LAG);
        expect(LAG, false);
        lag.setEnabled(true);
        var element = expect(LAG, true);
        var shadow = (Value<Boolean>) control(lag, "shadow");
        var setting = element.settings.get("shadow", Boolean.class);
        shadow.set(false);
        if (setting.get()) throw new AssertionError("LB shadow edit");
        setting.set(true);
        if (!shadow.get()) throw new AssertionError("Meteor shadow edit");
        element.toggle();
        expect(LAG, false);
        element.toggle();
        if (expect(LAG, true) != element) throw new AssertionError("Meteor toggle changed instance");
        lag.setEnabled(false);

        for (var name : Hud.get().infos.keySet()) {
            var group = panel(name);
            var position = (ToggleableValueGroup) control(group, "Custom Position");
            if (!(control(position, "X").get() instanceof Integer) || !(control(position, "Y").get() instanceof Integer)
                    || !(control(position, "X Anchor") instanceof ChoiceListValue<?>)
                    || !(control(position, "Y Anchor") instanceof ChoiceListValue<?>))
                throw new AssertionError("HUD position controls " + name);
            group.setEnabled(true);
            var hud = expect(name, true);
            for (var section : hud.settings) for (var option : section) control(group, option.name);
            for (var preset : PRESETS) if (name.equals(preset.name)) {
                var button = (Value<Boolean>) control((ValueGroup) control(group, "Presets"), preset.title);
                var text = (Value<String>) control(group, "text");
                for (boolean edge : new boolean[]{true, false}) {
                    text.set("Before preset");
                    button.set(edge);
                    if (!preset.text.equals(text.get()) || !preset.text.equals(((TextHud) hud).text.get()))
                        throw new AssertionError("HUD preset " + preset.title + " on " + edge);
                }
            }
            group.setEnabled(false);
            expect(name, false);
        }
        MeteorClient.LOG.info("MCL TEST Meteor HUD commands, controls and preset actions passed");
    }

    @SuppressWarnings("unchecked")
    static void saved(boolean restarted) {
        var lag = panel(LAG);
        var position = (ToggleableValueGroup) control(lag, "Custom Position");
        var x = (Value<Integer>) control(position, "X");
        var shadow = (Value<Boolean>) control(lag, "shadow");
        if (!restarted) {
            lag.setEnabled(true);
            shadow.set(false);
            position.setEnabled(true);
            x.set(27);
        }
        var active = expect(LAG, true);
        if (shadow.get() || active.settings.get("shadow", Boolean.class).get() || !position.getEnabled()
                || x.get() != 27 || HudBridge.layout(active, 10) || active.box.x != 27)
            throw new AssertionError("Meteor HUD saved visibility, shadow or X");
        for (var preset : PRESETS) if (Hud.get().find(preset.name) != null) {
            expect(preset.name, false);
            var hud = (TextHud) HudBridge.instance(Hud.get().find(preset.name));
            if (!preset.text.equals(hud.text.get()) || !preset.text.equals(control(panel(preset.name), "text").get()))
                throw new AssertionError("Meteor HUD saved preset " + preset.title);
        }
        MeteorClient.LOG.info("MCL TEST Meteor HUD {} visibility, shadow, position and preset text passed",
                restarted ? "restored" : "saved");
    }
}
