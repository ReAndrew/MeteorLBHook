package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.FinishUsingItemEvent;
import meteordevelopment.meteorclient.events.entity.player.StoppedUsingItemEvent;
import meteordevelopment.meteorclient.events.packets.ContainerSlotUpdateEvent;
import meteordevelopment.meteorclient.events.packets.InventoryEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.PlaySoundEvent;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Observe the integrated game, then apply two local inventory updates on the render thread. */
final class InventoryProbe {
    private static final InventoryProbe PROBE = new InventoryProbe();
    private volatile boolean wrongFlow, sent;
    private final ThreadLocal<Packet<?>> pending = new ThreadLocal<>();
    private ClientboundContainerSetContentPacket contents;
    private ClientboundContainerSetSlotPacket slot;
    private int updates, slots, sounds, finishes, stops;
    private ItemStack sample;
    private SimpleSoundInstance targetSound;

    @EventHandler private void send(PacketEvent.Send e) {
        if (e.packet.type().flow() != PacketFlow.SERVERBOUND) wrongFlow = true;
        pending.set(e.packet);
    }

    @EventHandler private void sent(PacketEvent.Sent e) {
        if (e.packet.type().flow() != PacketFlow.SERVERBOUND) wrongFlow = true;
        if (pending.get() == e.packet) sent = true;
        pending.remove();
    }

    @EventHandler private void receive(PacketEvent.Receive e) {
        if (e.packet.type().flow() != PacketFlow.CLIENTBOUND) wrongFlow = true;
    }

    @EventHandler private void inventory(InventoryEvent e) {
        if (e.packet == contents && Minecraft.getInstance().player.inventoryMenu.getSlot(36).getItem().is(Items.APPLE)) updates++;
    }

    @EventHandler private void slot(ContainerSlotUpdateEvent e) {
        if (e.packet == slot && Minecraft.getInstance().player.inventoryMenu.getSlot(36).getItem().is(Items.STONE)) slots++;
    }

    @EventHandler private void finish(FinishUsingItemEvent e) { if (e.itemStack == sample) finishes++; }
    @EventHandler private void release(StoppedUsingItemEvent e) { if (e.itemStack == sample) stops++; }
    @EventHandler private void sound(PlaySoundEvent e) {
        if (e.sound == targetSound) { sounds++; e.cancel(); }
    }

    static void start() { MeteorClient.EVENT_BUS.subscribe(PROBE); }

    static void check(Minecraft mc) {
        try {
            PROBE.checkLocal(mc);
            MeteorClient.LOG.info("MCL TEST client packet direction, inventory updates, item use and sound cancellation passed");
        } finally {
            MeteorClient.EVENT_BUS.unsubscribe(PROBE);
            PROBE.pending.remove();
        }
    }

    private void checkLocal(Minecraft mc) {
        if (wrongFlow || !sent) throw new AssertionError("client packet direction or Send/Sent order " + wrongFlow + "/" + sent);
        var menu = mc.player.inventoryMenu;
        var initial = menu.getItems().stream().map(ItemStack::copy).toList();
        var carried = menu.getCarried().copy();
        int state = menu.getStateId();
        var changed = new ArrayList<>(initial);
        changed.set(36, new ItemStack(Items.APPLE));
        changed.set(37, new ItemStack(Items.APPLE, 3));
        sample = new ItemStack(Items.STONE);
        contents = new ClientboundContainerSetContentPacket(menu.containerId, state, changed, carried);
        slot = new ClientboundContainerSetSlotPacket(menu.containerId, state, 36, sample);
        try {
            mc.getConnection().handleContainerContent(contents);
            mc.getConnection().handleContainerSetSlot(slot);
            if (updates != 1 || slots != 1) throw new AssertionError("inventory order " + updates + "/" + slots);
            checkOccupiedMove(mc);
        } finally {
            menu.initializeContents(state, initial, carried);
        }
        sample.finishUsingItem(mc.level, mc.player);
        sample.releaseUsing(mc.level, mc.player, 0);
        if (finishes != 1 || stops != 1) throw new AssertionError("item events " + finishes + "/" + stops);
        targetSound = SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F);
        var result = mc.getSoundManager().play(targetSound);
        if (sounds != 1 || result != SoundEngine.PlayResult.NOT_STARTED)
            throw new AssertionError("sound " + result);
    }

    private static void checkOccupiedMove(Minecraft mc) {
        var menu = mc.player.inventoryMenu;
        if (!mc.hasSingleplayerServer() || !mc.isSameThread() || mc.player.containerMenu != menu)
            throw new AssertionError("Local inventory required");
        var mode = mc.gameMode;
        var clicks = new ArrayList<Integer>();
        menu.setCarried(ItemStack.EMPTY);
        try {
            // Apply only the local menu logic, without sending clicks to the integrated server.
            mc.gameMode = new MultiPlayerGameMode(mc, mc.getConnection()) {
                @Override public void handleContainerInput(int id, int slot, int button, ContainerInput input, Player player) {
                    if (id != menu.containerId || button != 0 || input != ContainerInput.PICKUP)
                        throw new AssertionError("Unexpected move input " + input);
                    clicks.add(slot);
                    menu.clicked(slot, button, input, player);
                }
            };
            InvUtils.move().fromHotbar(0).toHotbar(1);
            var source = menu.getSlot(36).getItem();
            if (!clicks.equals(List.of(36, 37, 36)) || !menu.getCarried().isEmpty() || !source.is(Items.APPLE)
                    || source.getCount() != 3 || !menu.getSlot(37).getItem().is(Items.STONE))
                throw new AssertionError("Move between occupied slots " + clicks);
        } finally {
            mc.gameMode = mode;
        }
        MeteorClient.LOG.info("MCL TEST occupied inventory slots swapped with an empty cursor");
    }
}
