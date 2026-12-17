package meteordevelopment.meteorcompat.mixin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.packets.ContainerSlotUpdateEvent;
import meteordevelopment.meteorclient.events.packets.InventoryEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** LB's packet event fires before the menu has applied these updates. */
@Mixin(ClientPacketListener.class)
abstract class ContainerUpdateMixin {
    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void meteorCompatContents(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        MeteorClient.EVENT_BUS.post(InventoryEvent.get(packet));
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void meteorCompatSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        MeteorClient.EVENT_BUS.post(ContainerSlotUpdateEvent.get(packet));
    }
}
