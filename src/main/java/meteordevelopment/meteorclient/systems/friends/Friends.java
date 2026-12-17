package meteordevelopment.meteorclient.systems.friends;

import meteordevelopment.meteorclient.systems.System;
import net.ccbluex.liquidbounce.features.misc.FriendManager;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Friends extends System<Friends> implements Iterable<Friend> {
    private static final Friends INSTANCE = new Friends();

    public Friends() {
        super("friends");
    }

    public static Friends get() {
        return INSTANCE;
    }

    private static FriendManager lb() {
        try {
            return FriendManager.INSTANCE;
        } catch (Throwable t) {
            return null; // LiquidBounce not initialized
        }
    }

    public boolean isFriend(Player player) {
        if (player == null) return false;
        FriendManager fm = lb();
        return fm != null && fm.isFriend(player.getGameProfile().name());
    }

    public boolean isFriend(PlayerInfo info) {
        if (info == null) return false;
        FriendManager fm = lb();
        return fm != null && fm.isFriend(info.getProfile().name());
    }

    public boolean shouldAttack(Player player) {
        return !isFriend(player);
    }

    public boolean add(Friend friend) {
        FriendManager fm = lb();
        if (fm == null || friend == null || friend.getName() == null) return false;
        return fm.add(new FriendManager.Friend(friend.getName(), friend.getName()));
    }

    public boolean remove(Friend friend) {
        FriendManager fm = lb();
        return fm != null && friend != null && friend.getName() != null && fm.remove(friend.getName());
    }

    public Friend get(String name) {
        FriendManager fm = lb();
        if (fm == null || name == null) return null;
        for (FriendManager.Friend f : fm.getFriends()) {
            if (f.getName() != null && f.getName().equalsIgnoreCase(name)) return new Friend(f.getName());
        }
        return null;
    }

    public Friend get(Player player) {
        return player == null ? null : get(player.getGameProfile().name());
    }

    public Friend get(PlayerInfo info) {
        return info == null ? null : get(info.getProfile().name());
    }

    private List<Friend> friends() {
        List<Friend> out = new ArrayList<>();
        FriendManager fm = lb();
        if (fm == null) return out;
        for (FriendManager.Friend f : fm.getFriends()) out.add(new Friend(f.getName()));
        return out;
    }

    public int count() {
        return friends().size();
    }

    public boolean isEmpty() {
        return friends().isEmpty();
    }

    @Override
    public Iterator<Friend> iterator() {
        return friends().iterator();
    }

    @Override
    public CompoundTag toTag() {
        return new CompoundTag(); // friends are persisted by LiquidBounce's FriendManager config
    }

    @Override
    public Friends fromTag(CompoundTag tag) {
        return this;
    }
}
