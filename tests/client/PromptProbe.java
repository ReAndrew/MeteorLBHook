package test.mcl;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.utils.render.prompts.OkPrompt;
import meteordevelopment.meteorclient.systems.accounts.MicrosoftLogin;
import meteordevelopment.meteorclient.utils.render.prompts.YesNoPrompt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.lwjgl.sdl.SDLKeycode;

import java.util.List;

final class PromptProbe {
    private static final KeyEvent PRESS = new KeyEvent(InputConstants.KEY_SPACE, SDLKeycode.SDLK_SPACE, 0);
    private record Form(ConfirmScreen screen, List<Button> buttons, Checkbox remember) {}

    private static Form form(Screen current, boolean checkbox, Component... labels) {
        if (!(current instanceof ConfirmScreen screen)) throw new AssertionError("Expected a vanilla confirmation");
        var buttons = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
        var boxes = screen.children().stream().filter(Checkbox.class::isInstance).map(Checkbox.class::cast).toList();
        if (!buttons.stream().map(Button::getMessage).toList().equals(List.of(labels)) || boxes.size() != (checkbox ? 1 : 0))
            throw new AssertionError("Unexpected prompt controls");
        return new Form(screen, buttons, checkbox ? boxes.getFirst() : null);
    }

    static void check(Minecraft mc) {
        var gui = mc.gui;
        var previous = gui.screen();
        var parent = new Screen(Component.literal("Parent")) {};
        var next = new Screen(Component.literal("Next")) {};
        var id = "mcl-prompt-" + System.nanoTime();
        int[] calls = new int[3];
        try {
            gui.setScreen(parent);
            int[] replies = {0};
            MicrosoftLogin.getRefreshToken(token -> {
                if (token != null) throw new AssertionError("Unexpected credential");
                replies[0]++;
            });
            if (!(gui.screen() instanceof ConfirmScreen) || replies[0] != 1) throw new AssertionError("Sign-in confirmation");
            MicrosoftLogin.cancelLogin();
            if (gui.screen() != parent) throw new AssertionError("Sign-in cancellation");
            var ok = OkPrompt.create().title("OK").message("Line %d", 1).id(id).onOk(() -> calls[0]++);
            if (!ok.show()) throw new AssertionError("Initial OK prompt");
            var first = form(gui.screen(), true, CommonComponents.GUI_OK);
            first.screen.setDelay(1);
            first.screen.tick();
            if (!first.buttons.getFirst().active) throw new AssertionError("OK delay");
            first.remember.onPress(PRESS);
            first.screen.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, SDLKeycode.SDLK_ESCAPE, 0));
            if (gui.screen() != parent || calls[0] != 0 || !ok.show()) throw new AssertionError("OK cancelled");
            var second = form(gui.screen(), true, CommonComponents.GUI_OK);
            second.remember.onPress(PRESS);
            ok.id(id + "-next");
            second.buttons.getFirst().onPress(PRESS);
            second.buttons.getFirst().onPress(PRESS);
            if (gui.screen() != parent || calls[0] != 1 || !ok.show()) throw new AssertionError("Wrong dismissal ID");
            gui.screen().onClose();
            if (ok.id(id).show() || calls[0] != 1) throw new AssertionError("OK dismissal");

            var choice = YesNoPrompt.create(GuiThemes.get(), parent).id(id + "-choice").dontShowAgainCheckboxVisible(false)
                    .onYes(() -> {
                        calls[1]++;
                        gui.screen().onClose(); // Reentrant negative answer must be ignored.
                        gui.setScreen(next);
                    }).onNo(() -> calls[2]++);
            if (!choice.show()) throw new AssertionError("Initial Yes/No prompt");
            var yes = form(gui.screen(), false, CommonComponents.GUI_YES, CommonComponents.GUI_NO);
            yes.buttons.getFirst().onPress(PRESS);
            yes.buttons.getLast().onPress(PRESS);
            if (gui.screen() != next || calls[1] != 1 || calls[2] != 0) throw new AssertionError("Yes redirect");
            if (!choice.dontShowAgainCheckboxVisible(true).show()) throw new AssertionError("Repeated Yes/No prompt");
            var no = form(gui.screen(), true, CommonComponents.GUI_YES, CommonComponents.GUI_NO);
            no.remember.onPress(PRESS);
            no.buttons.getLast().onPress(PRESS);
            if (gui.screen() != parent || calls[2] != 1 || choice.show()) throw new AssertionError("No dismissal");
        } finally {
            gui.setScreen(previous);
        }
        MeteorClient.LOG.info("MCL TEST vanilla prompts, dismissals, parent and callback screens passed");
    }
}
