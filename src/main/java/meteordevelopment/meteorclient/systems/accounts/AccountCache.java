package meteordevelopment.meteorclient.systems.accounts;

import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.render.PlayerHeadTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;

public class AccountCache implements ISerializable<AccountCache> {
    private static final Map<Identifier, PlayerHeadTexture> heads = new HashMap<>();
    public String username = "", uuid = "";

    private Identifier skin() {
        if (uuid != null && !uuid.isBlank()) {
            try {
                return DefaultPlayerSkin.get(com.mojang.util.UndashedUuid.fromStringLenient(uuid)).body().texturePath();
            } catch (IllegalArgumentException ignored) {}
        }
        return DefaultPlayerSkin.getDefaultTexture();
    }

    public PlayerHeadTexture getHeadTexture() {
        return heads.computeIfAbsent(skin(), PlayerHeadTexture::new);
    }

    public void loadHead() { loadHead(null); }

    public void loadHead(Runnable callback) {
        var client = Minecraft.getInstance();
        if (client == null) return;
        client.execute(() -> {
            try { getHeadTexture(); }
            catch (RuntimeException e) { meteordevelopment.meteorcompat.BugNotifier.lb("Account preview", e); }
            if (callback != null) callback.run();
        });
    }

    public static void closeTextures() {
        heads.values().forEach(PlayerHeadTexture::close);
        heads.clear();
    }

    @Override public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.putString("username", username);
        tag.putString("uuid", uuid);
        return tag;
    }

    @Override public AccountCache fromTag(CompoundTag tag) {
        username = tag.getStringOr("username", "");
        uuid = tag.getStringOr("uuid", "");
        return this;
    }
}
