package meteordevelopment.meteorclient.systems.accounts.types;

import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;

/** Display metadata only. Authentication and switching accounts belong to LiquidBounce. */
public class TheAlteningAccount extends Account<TheAlteningAccount> {
    public TheAlteningAccount(String ignored) { super(AccountType.TheAltening, AccountType.TheAltening.name()); }

    @Override public boolean fetchInfo() {
        return cache.username != null && !cache.username.isBlank();
    }

    public String getToken() {
        throw new UnsupportedOperationException("Session credentials are not exposed by the compatibility layer");
    }
}
