package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorcompat.StubLog;
import net.ccbluex.liquidbounce.features.account.AccountManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Account ownership stays with LB. A Meteor caller receives the cancelled-flow result. */
public class MicrosoftLogin {
    public record LoginData(String mcToken, String newRefreshToken, String uuid, String username) {
        @Override public String toString() { return "LoginData[redacted]"; }
    }

    private static final class SignInPrompt extends ConfirmScreen {
        SignInPrompt(Minecraft mc, net.minecraft.client.gui.screens.Screen parent) {
            super(accepted -> {
                mc.gui.setScreen(parent);
                if (accepted) AccountManager.INSTANCE.newMicrosoftAccountViaWebView();
            }, Component.literal("LiquidBounce · Microsoft"),
               Component.literal("An add-on requested sign-in. Add an account to LiquidBounce? The add-on will not receive your token."));
        }

        @Override public void onClose() { callback.accept(false); }
    }

    public static String getRefreshToken(Consumer<String> callback) {
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (callback != null) callback.accept(null);
            if (!(mc.gui.screen() instanceof SignInPrompt))
                mc.gui.setScreen(new SignInPrompt(mc, mc.gui.screen()));
        });
        return null;
    }

    public static void cancelLogin() {
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.gui.screen() instanceof SignInPrompt prompt) prompt.onClose();
        });
    }

    public static LoginData login(String unused) {
        StubLog.hit("MicrosoftLogin.login");
        return null;
    }
}
