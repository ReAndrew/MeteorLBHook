package meteordevelopment.meteorcompat.mixin;

import io.netty.channel.ChannelFutureListener;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class ConnectionMixin {
    // LB dispatches the cancellable Send event before calling this overload.
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
            at = @At("TAIL"))
    private void meteorCompatSent(Packet<?> packet, ChannelFutureListener listener, CallbackInfo ci) {
        var client = Minecraft.getInstance().getConnection();
        if (client != null && client.getConnection() == (Object) this && MeteorClient.EVENT_BUS.isListening(PacketEvent.Sent.class))
            MeteorClient.EVENT_BUS.post(new PacketEvent.Sent(packet, client.getConnection()));
    }
}
