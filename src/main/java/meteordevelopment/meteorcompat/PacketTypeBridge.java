package meteordevelopment.meteorcompat;

import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Resolves packet identifiers back to {@link PacketType}s. Vanilla keeps no identifier index,
 * so the tables of every vanilla packet family are scanned once through their public static fields.
 */
final class PacketTypeBridge {
    private static final String[] FAMILIES = {
            "net.minecraft.network.protocol.common.CommonPacketTypes",
            "net.minecraft.network.protocol.configuration.ConfigurationPacketTypes",
            "net.minecraft.network.protocol.cookie.CookiePacketTypes",
            "net.minecraft.network.protocol.game.GamePacketTypes",
            "net.minecraft.network.protocol.handshake.HandshakePacketTypes",
            "net.minecraft.network.protocol.login.LoginPacketTypes",
            "net.minecraft.network.protocol.ping.PingPacketTypes",
            "net.minecraft.network.protocol.status.StatusPacketTypes",
    };

    private static volatile Map<Identifier, PacketType<?>> byId;

    private PacketTypeBridge() {}

    static PacketType<?> lookup(Identifier id) {
        if (byId == null) {
            Map<Identifier, PacketType<?>> map = new HashMap<>();
            for (String family : FAMILIES) {
                try {
                    for (Field field : Class.forName(family).getFields()) {
                        if (Modifier.isStatic(field.getModifiers()) && field.getType() == PacketType.class) {
                            PacketType<?> type = (PacketType<?>) field.get(null);
                            if (type != null) map.putIfAbsent(type.id(), type);
                        }
                    }
                } catch (Throwable ignored) {
                    // A missing family just means fewer resolvable packets.
                }
            }
            byId = map;
        }
        return byId.get(id);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Set<PacketType<? extends net.minecraft.network.protocol.Packet<?>>> resolveAll(Set<Identifier> ids) {
        Set result = new LinkedHashSet<>();
        for (Identifier id : ids) {
            Object type = lookup(id);
            if (type != null) result.add(type);
        }
        return result;
    }
}
