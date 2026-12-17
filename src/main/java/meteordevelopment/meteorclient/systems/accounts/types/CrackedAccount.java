package meteordevelopment.meteorclient.systems.accounts.types;

import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;

/** Display metadata only. Authentication and switching accounts belong to LiquidBounce. */
public class CrackedAccount extends Account<CrackedAccount> {
    public CrackedAccount(String name) { super(AccountType.Cracked, name); }

    @Override public boolean fetchInfo() {
        if (name == null || name.isBlank()) return false;
        cache.username = name;
        cache.uuid = net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(name).toString();
        return true;
    }
}
