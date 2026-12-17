package test.mcl;

import com.google.gson.JsonObject;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.elements.TextHud;
import meteordevelopment.meteorcompat.HudBridge;
import net.ccbluex.liquidbounce.config.ConfigSystem;
import net.ccbluex.liquidbounce.config.gson.GsonInstanceKt;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.ccbluex.liquidbounce.integration.screen.CustomScreenType;
import net.ccbluex.liquidbounce.integration.screen.impl.CustomMinecraftScreen;
import net.minecraft.client.Minecraft;

final class HudReplayProbe {
    private static Value<?> control(ValueGroup group, String name) {
        return group.get().stream().filter(v -> v.getName().equals(name)).findFirst().orElseThrow();
    }

    private static JsonObject entry(JsonObject group, String name) {
        for (var child : group.getAsJsonArray("value")) {
            var value = child.getAsJsonObject();
            if (name.equals(value.get("name").getAsString())) return value;
        }
        throw new AssertionError("Missing serialized HUD control " + name);
    }

    private static void submit(ValueGroup group, TextHud hud, JsonObject request, String expected) {
        ConfigSystem.INSTANCE.deserializeValueGroup(group, request.deepCopy());
        if (!expected.equals(hud.text.get()) || !expected.equals(control(group, "text").get()) || hud.updateDelay.get() != 0)
            throw new AssertionError("HUD edit expected " + expected + ", got " + hud.text.get() + " / " + hud.updateDelay.get());
    }

    @SuppressWarnings("unchecked")
    static void check(Minecraft mc) throws ReflectiveOperationException {
        var info = Hud.get().find("numby-text");
        if (info == null) return;
        var hud = (TextHud) HudBridge.instance(info);
        var panel = (ValueGroup) control((ValueGroup) control(GlobalManager.INSTANCE, "Meteor HUD"), info.name);
        var button = (Value<Boolean>) control((ValueGroup) control(panel, "Presets"), "Kills");
        var original = hud.text.get();
        int delay = hud.updateDelay.get();
        boolean edge = button.get();
        var previous = mc.gui.screen();
        var tick = Class.forName("meteordevelopment.meteorcompat.ClickGuiRefresh").getDeclaredMethod("tick");
        tick.setAccessible(true);
        try {
            // Exercise the real pending refresh without loading or reloading a browser.
            mc.gui.setScreen(new CustomMinecraftScreen(CustomScreenType.CLICK_GUI) {});
            hud.text.set("Before replay");
            hud.updateDelay.set(4);
            var press = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
            entry(entry(press, "Presets"), "Kills").addProperty("value", !edge);
            submit(panel, hud, press, "Kills: #1{numbyhack.kills}");
            mc.gui.setScreen(previous);
            tick.invoke(null);
            submit(panel, hud, press, "Kills: #1{numbyhack.kills}");
            for (var text : new String[]{"Manual edit", "Before replay"}) {
                var edit = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
                entry(edit, "text").addProperty("value", text);
                submit(panel, hud, edit, text);
            }
            // With delay already at zero, restoring the old text in one paste recreates
            // the exact same form as the preset press. Allow it after the refresh.
            var again = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
            entry(entry(again, "Presets"), "Kills").addProperty("value", edge);
            submit(panel, hud, again, "Kills: #1{numbyhack.kills}");
            tick.invoke(null);
            submit(panel, hud, again, "Kills: #1{numbyhack.kills}");
            tick.invoke(null);
            var paste = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
            entry(paste, "text").addProperty("value", "Before replay");
            if (!again.equals(paste)) throw new AssertionError("Expected identical press and paste");
            submit(panel, hud, paste, "Before replay");
            var enable = ConfigSystem.INSTANCE.serializeValueGroup(panel, GsonInstanceKt.getInteropGson());
            entry(enable, "Enabled").addProperty("value", true);
            for (int i = 0; i < 2; i++) {
                submit(panel, hud, enable, "Before replay");
                if (Hud.get().mounted(info) != hud) throw new AssertionError("Manual enable suppressed as retry");
                Hud.get().remove(info);
            }
        } finally {
            if (mc.gui.screen() != previous) mc.gui.setScreen(previous);
            button.set(edge);
            hud.text.set(original);
            hud.updateDelay.set(delay);
        }
        MeteorClient.LOG.info("MCL TEST HUD preset retry and subsequent text edits passed");
    }
}
