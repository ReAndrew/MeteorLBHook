package meteordevelopment.meteorclient.utils.world;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

/** Server tick rate measured from ClientboundSetTimePacket spacing, as Meteor does. */
public class TickRate {
    public static final TickRate INSTANCE = new TickRate();

    private static final int SAMPLES = 20;
    private static final float NOMINAL = 20f;

    private final float[] tickRates = new float[SAMPLES];
    private int nextIndex, samples;
    private long prevGameTime, prevWallTime, lastTimePacket;

    private TickRate() {}

    static {
        // Subscribed here, not from MeteorClient, so the class is self-contained.
        if (MeteorClient.EVENT_BUS != null) MeteorClient.EVENT_BUS.subscribe(INSTANCE);
    }

    public float getTimeSinceLastTick() {
        return lastTimePacket == 0 ? 0f : (System.currentTimeMillis() - lastTimePacket) / 1000f;
    }

    public float getTickRate() {
        if (samples == 0) return NOMINAL;
        float sum = 0f;
        for (int i = 0; i < samples; i++) sum += tickRates[i];
        float avg = sum / samples;
        return avg <= 0f ? NOMINAL : avg;
    }

    @EventHandler
    private void onGameJoined(GameJoinedEvent event) {
        reset();
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent event) {
        reset();
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!(event.packet instanceof ClientboundSetTimePacket packet)) return;

        long now = System.currentTimeMillis();
        long gameTime = packet.gameTime();

        // gameTime can jump on /time set or sleep skip; ignore those samples.
        if (prevWallTime != 0 && gameTime > prevGameTime && gameTime - prevGameTime <= 100) {
            float seconds = (now - prevWallTime) / 1000f;
            if (seconds > 0.05f) {
                tickRates[nextIndex] = Math.min(NOMINAL, (gameTime - prevGameTime) / seconds);
                nextIndex = (nextIndex + 1) % SAMPLES;
                if (samples < SAMPLES) samples++;
            }
        }

        prevGameTime = gameTime;
        prevWallTime = now;
        lastTimePacket = now;
    }

    private void reset() {
        nextIndex = 0;
        samples = 0;
        prevGameTime = 0;
        prevWallTime = 0;
        lastTimePacket = 0;
    }
}
