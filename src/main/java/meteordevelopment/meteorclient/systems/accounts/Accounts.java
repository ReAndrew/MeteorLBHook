package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorclient.systems.System;
import meteordevelopment.meteorclient.systems.accounts.types.*;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorcompat.BugNotifier;
import net.ccbluex.liquidbounce.features.account.AccountManager;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** The shared system exposes the same resolved profiles as LB's Alt Manager. */
public class Accounts extends System<Accounts> implements Iterable<Account<?>> {
    private static final Accounts INSTANCE = new Accounts();
    // Only records supplied by the add-on belong in its NBT.
    private final List<Account<?>> entries = new ArrayList<>();

    public Accounts() { super(null); }
    @Override public String getName() { return "accounts"; }
    public static Accounts get() { return INSTANCE; }

    private List<Account<?>> view() {
        if (this != INSTANCE || Minecraft.getInstance() == null) return entries;
        var result = new ArrayList<Account<?>>();
        try {
            for (var source : List.copyOf(AccountManager.INSTANCE.getAccounts())) {
                var profile = source.getProfile();
                if (profile == null) continue;
                Account<?> item = switch (source.getService()) {
                    case CRACKED -> new CrackedAccount(profile.name());
                    case MICROSOFT -> new MicrosoftAccount(null);
                    case THEALTENING -> new TheAlteningAccount(null);
                    case SESSION -> new SessionAccount(profile.name());
                };
                item.cache.username = profile.name();
                item.cache.uuid = profile.id().toString();
                result.add(item);
            }
        } catch (RuntimeException | LinkageError error) {
            BugNotifier.lb("AltManager", error);
        }
        for (var entry : entries) if (!contains(result, entry)) result.add(entry);
        return result;
    }

    private static boolean contains(List<Account<?>> list, Account<?> account) {
        return list.stream().anyMatch(item -> item == account || item.getType() == account.getType()
                && item.getUsername() != null && item.getUsername().equalsIgnoreCase(account.getUsername()));
    }

    public void add(Account<?> account) { if (account != null && !exists(account)) entries.add(account); }
    public boolean exists(Account<?> account) { return account != null && contains(view(), account); }
    public void remove(Account<?> account) { entries.remove(account); }
    public int size() { return view().size(); }
    @Override public Iterator<Account<?>> iterator() { return view().iterator(); }

    @Override public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.put("accounts", NbtUtils.listToTag(entries));
        return tag;
    }

    @Override public Accounts fromTag(CompoundTag tag) {
        entries.clear();
        for (var element : tag.getListOrEmpty("accounts")) {
            if (!(element instanceof CompoundTag row) || row.getString("name").isEmpty()
                    || row.getCompound("cache").isEmpty()) continue;
            Account<?> account = switch (row.getStringOr("type", "")) {
                case "Cracked" -> new CrackedAccount("");
                case "Microsoft" -> new MicrosoftAccount(null);
                case "TheAltening" -> new TheAlteningAccount(null);
                case "Session" -> new SessionAccount("");
                default -> null;
            };
            if (account != null) entries.add(account.fromTag(row));
        }
        return this;
    }
}
