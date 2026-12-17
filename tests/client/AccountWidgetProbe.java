package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;
import meteordevelopment.meteorcompat.WidgetBridge;

final class AccountWidgetProbe {
    private static final class Example extends Account<Example> {
        Example() { super(AccountType.Cracked, "Example"); }
        @Override public String getUsername() { throw new AssertionError("unexpected name lookup"); }
        @Override public boolean fetchInfo() { throw new AssertionError("unexpected profile lookup"); }
    }

    static void check() {
        var theme = GuiThemes.get();
        var row = theme.account(null, new Example());
        row.init();
        if (row.cells.size() != 3 || !(row.cells.get(0).widget() instanceof WLabel title)
                || !(row.cells.get(1).widget() instanceof WLabel type)
                || !(row.cells.get(2).widget() instanceof WButton open) || open.action == null
                || !"Accounts".equals(title.get()) || !"(Cracked)".equals(type.get()))
            throw new AssertionError("account row labels");
        var controls = WidgetBridge.group("Example", row, Runnable::run).getContainedValues();
        if (controls.length != 1 || controls[0].isPersistent() || !"Accounts (Cracked)".equals(controls[0].getName()))
            throw new AssertionError("expected one temporary AltManager action");
        MeteorClient.LOG.info("MCL TEST account type label and single AltManager action passed");
    }
}
