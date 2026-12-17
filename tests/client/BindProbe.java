package test.mcl;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.ccbluex.liquidbounce.event.EventManager;
import net.ccbluex.liquidbounce.event.events.KeyboardKeyEvent;
import net.ccbluex.liquidbounce.utils.input.InputBind;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLKeycode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Send only ClickGUI input events. The stock Svelte control writes the module settings. */
final class BindProbe {
    private static int step;

    static void tick(Minecraft mc) throws IOException {
        if (step == 5 || step == 0 && !Files.deleteIfExists(Path.of("bind.request"))) return;
        if (!GuiThemes.get().isModulesScreen(mc.gui.screen())) throw new AssertionError("ClickGUI closed during bind");
        switch (step) {
            case 0 -> key(mc, SDLKeycode.SDLK_LCTRL, InputConstants.KEY_LCONTROL, InputConstants.PRESS, InputConstants.MOD_CONTROL);
            case 1 -> { } // Allow the Svelte modifier listener to subscribe for the next key.
            case 2 -> {
                key(mc, SDLKeycode.SDLK_G, InputConstants.KEY_G, InputConstants.PRESS, InputConstants.MOD_CONTROL);
                key(mc, SDLKeycode.SDLK_G, InputConstants.KEY_G, InputConstants.RELEASE, InputConstants.MOD_CONTROL);
            }
            case 3 -> key(mc, SDLKeycode.SDLK_LCTRL, InputConstants.KEY_LCONTROL, InputConstants.RELEASE, 0);
            case 4 -> {
                if (!matches(InputBind.BindAction.TOGGLE)) return;
                Files.createFile(Path.of("bind.changed"));
            }
        }
        step++;
    }

    private static void key(Minecraft mc, int code, int scan, int action, int mods) {
        var key = InputConstants.Type.KEYBOARD.getOrCreate(scan);
        EventManager.INSTANCE.callEvent(new KeyboardKeyEvent(key, code, scan, action, mods, mc.gui.screen()));
    }

    private static boolean matches(InputBind.BindAction action) {
        var module = Modules.get().get("confetti");
        var combo = Keybind.fromKeys(InputConstants.KEY_G, InputConstants.MOD_CONTROL);
        return module.keybind.equals(combo) && module.toggleOnBindRelease == (action == InputBind.BindAction.HOLD)
                && module.getBind().equals(new InputBind(combo.key, action, Set.of(InputBind.Modifier.CONTROL)));
    }

    static void verify() {
        if (!matches(InputBind.BindAction.HOLD))
            throw new AssertionError("Expected Ctrl+G Hold in LB and Meteor, got " + Modules.get().get("confetti").getBind());
        MeteorClient.LOG.info("MCL TEST {} confetti Ctrl+G Hold passed", step == 0 ? "restart" : "ClickGUI");
    }
}
