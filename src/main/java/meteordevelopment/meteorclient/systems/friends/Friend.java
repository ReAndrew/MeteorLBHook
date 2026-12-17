package meteordevelopment.meteorclient.systems.friends;

import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.render.PlayerHeadTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public class Friend implements ISerializable<Friend>, Comparable<Friend> {
    public volatile String name;

    public Friend(String name, UUID id) {
        this.name = name;
    }

    public Friend(Player player) {
        this(player.getGameProfile().name(), player.getUUID());
    }

    public Friend(String name) {
        this(name, null);
    }

    public String getName() {
        return name;
    }

    public PlayerHeadTexture getHead() {
        return null; // shortcut: head textures are never rendered by the shim
    }

    public void updateInfo() {}

    public boolean headTextureNeedsUpdate() {
        return false;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        if (name != null) tag.putString("name", name);
        return tag;
    }

    public Friend fromTag(CompoundTag tag) {
        if (tag != null) name = tag.getStringOr("name", name);
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Friend f)) return false;
        return name != null && name.equalsIgnoreCase(f.name);
    }

    @Override
    public int hashCode() {
        return name == null ? 0 : name.toLowerCase().hashCode();
    }

    @Override
    public int compareTo(Friend o) {
        return String.CASE_INSENSITIVE_ORDER.compare(name, o.name);
    }
}
