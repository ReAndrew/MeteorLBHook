package meteordevelopment.meteorclient.gui.widgets;

import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.utils.render.color.Color;

/** Route the account row to the native LB manager. The add-on has no access to LB credentials. */
public abstract class WAccount extends WHorizontalList {
    public Runnable refreshScreenAction;
    private final Account<?> account;
    private final WidgetScreen screen;

    public WAccount(WidgetScreen screen, Account<?> account) {
        this.screen = screen;
        this.account = account;
    }

    protected abstract Color loggedInColor();
    protected abstract Color accountTypeColor();

    @Override
    public void init() {
        // Add-ons can customize the type label. LB displays both parts as a single action.
        var title = add(theme.label("Accounts")).widget();
        var type = add(theme.label("(" + account.getType() + ")")).widget();
        type.color = accountTypeColor();
        var open = add(theme.button(title.get() + " " + type.get())).widget();
        open.action = () -> {
            var manager = theme.accountsScreen();
            manager.parent = screen;
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(manager);
        };
    }
}
