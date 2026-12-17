package meteordevelopment.meteorclient.systems.accounts.types;

import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;

/** Display metadata only. Authentication and switching accounts belong to LiquidBounce. */
public class MicrosoftAccount extends Account<MicrosoftAccount> {
    public MicrosoftAccount(String ignored) { super(AccountType.Microsoft, AccountType.Microsoft.name()); }

    @Override public boolean fetchInfo() {
        return cache.username != null && !cache.username.isBlank();
    }
}
