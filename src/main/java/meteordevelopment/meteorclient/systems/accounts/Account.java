/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.accounts;

import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.client.User;
import net.minecraft.nbt.CompoundTag;

public abstract class Account<T extends Account<?>> implements ISerializable<T> {
    protected AccountType type;
    protected String name;

    protected final AccountCache cache;

    protected Account(AccountType type, String name) {
        this.type = type;
        this.name = name;
        this.cache = new AccountCache();
    }

    public abstract boolean fetchInfo();

    // The LiquidBounce account manager owns the current session.
    public boolean login() { return false; }
    public String getUsername() { return cache.username == null || cache.username.isEmpty() ? name : cache.username; }
    public AccountType getType() { return type; }
    public AccountCache getCache() { return cache; }

    public static void setSession(User user) {
        throw new UnsupportedOperationException("Use the LiquidBounce account manager");
    }

    public static void applyLoginEnvironment(MinecraftServicesDiscoveryService service) {
        throw new UnsupportedOperationException("Use the LiquidBounce account manager");
    }

    @Override
    public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.putString("name", name);
        tag.putString("type", type.name());
        var data = new CompoundTag();
        if (cache.username != null) data.putString("username", cache.username);
        if (cache.uuid != null) data.putString("uuid", cache.uuid);
        tag.put("cache", data);
        return tag;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T fromTag(CompoundTag tag) {
        name = tag.getString("name").orElseThrow();
        var data = tag.getCompound("cache").orElseThrow();
        cache.username = data.getStringOr("username", "");
        cache.uuid = data.getStringOr("uuid", "");
        return (T) this;
    }
}
