package meteordevelopment.meteorclient.gui.screens.accounts;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.Accounts;

public class AccountsScreen extends WindowScreen {
    public AccountsScreen(GuiTheme theme) { super(theme, "Accounts"); }

    @Override public void initWidgets() {
        if (minecraft == null || minecraft.gui.screen() != this) return;
        var nativeScreen = GuiThemes.get().accountsScreen();
        nativeScreen.parent = parent;
        minecraft.gui.setScreen(nativeScreen);
    }

    public static void addAccount(AddAccountScreen screen, AccountsScreen parent, Account<?> account) {
        if (screen != null) screen.locked = false;
        var accounts = Accounts.get();
        if (!accounts.exists(account)) accounts.add(account);
        if (parent != null) parent.reload();
    }
}
