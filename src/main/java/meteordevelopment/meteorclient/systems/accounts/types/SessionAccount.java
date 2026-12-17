package meteordevelopment.meteorclient.systems.accounts.types;

import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.accounts.AccountType;
import net.minecraft.nbt.CompoundTag;

/** Supports displaying existing account metadata. Session management stays in LiquidBounce. */
public class SessionAccount extends Account<SessionAccount> {
    public SessionAccount(String label) { super(AccountType.Session, label); }

    @Override public boolean fetchInfo() {
        return cache.username != null && !cache.username.isBlank() && cache.uuid != null && !cache.uuid.isBlank();
    }

    @Override public SessionAccount fromTag(CompoundTag tag) { return super.fromTag(tag); }

    public String getToken() {
        throw new UnsupportedOperationException("Session credentials are not exposed by the compatibility layer");
    }
}
