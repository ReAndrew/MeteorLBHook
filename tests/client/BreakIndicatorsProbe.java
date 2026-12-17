package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.BreakIndicators;
import meteordevelopment.meteorclient.systems.modules.world.PacketMine;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.features.module.ModuleManager;
import net.ccbluex.liquidbounce.render.engine.type.Color4b;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Capture the add-on's overlay using a synthetic read-only snapshot. Never start mining. */
final class BreakIndicatorsProbe extends GuiGraphicsExtractor {
    private final StringBuilder drawn = new StringBuilder();
    private static final Color4b TINT = new Color4b(58, 121, 214, 181);

    private BreakIndicatorsProbe(Minecraft mc) {
        super(mc, new GuiRenderState(), 0, 0);
    }

    @Override public void text(Font font, String value, int x, int y, int color) {
        if (NametagUtils.active && color == TINT.argb()) drawn.append(value);
    }

    private void expect(String text) {
        drawn.setLength(0);
        var event = new Render2DEvent();
        event.graphics = this;
        event.screenWidth = guiWidth();
        event.screenHeight = guiHeight();
        MeteorClient.EVENT_BUS.post(event);
        if (!text.contentEquals(drawn) || NametagUtils.active)
            throw new AssertionError("BreakIndicators expected '" + text + "' got '" + drawn + "'");
    }

    @SuppressWarnings("unchecked")
    static void check(Minecraft mc) {
        var modules = Modules.get();
        var view = modules.get(BreakIndicators.class);
        var host = ModuleManager.INSTANCE.get("break-indicators");
        if (view == null) throw new AssertionError("Missing BreakIndicators target");
        if (!FabricLoader.getInstance().isModLoaded("mclbreaktest")) {
            if (!view.hasExtension() && (host != null || modules.getAll().contains(view)))
                throw new AssertionError("Empty BreakIndicators module registered");
            return;
        }
        if (!mc.hasSingleplayerServer() || !mc.isSameThread()) throw new AssertionError("Local world required");
        if (!view.hasExtension() || host != view || modules.get("break-indicators") != view
                || view.settings.getGroup("Meteor+ Percentage Render") == null)
            throw new AssertionError("BreakIndicators mixin or registration");

        var show = (Value<Boolean>) host.getSettings().get("enable-percentage-render");
        var packet = (Value<Boolean>) host.getSettings().get("packet-mine");
        var color = (Value<Color4b>) host.getSettings().get("percentage-color");
        var toggle = view.settings.get("enable-percentage-render", Boolean.class);
        var source = view.settings.get("packet-mine", Boolean.class);
        var tint = view.settings.get("percentage-color", SettingColor.class);
        var mine = modules.get(PacketMine.class);
        var original = mine.blocks;
        boolean enabled = host.getEnabled(), visible = show.get(), usePacket = packet.get();
        var initialColor = color.get();
        var probe = new BreakIndicatorsProbe(mc);
        var sample = mine.new MyBlock() { @Override public double progress() { return 0.25; } };
        var camera = mc.gameRenderer.mainCamera();
        sample.blockPos = BlockPos.containing(camera.position().add(new Vec3(camera.forwardVector()).scale(4)));
        sample.blockState = Blocks.STONE.defaultBlockState();
        sample.mining = true;
        try {
            mine.blocks = List.of(sample);
            show.set(true);
            packet.set(true);
            color.set(TINT);
            host.setEnabled(true);
            if (!view.isActive() || !toggle.get() || !source.get() || tint.get().getPacked() != TINT.argb())
                throw new AssertionError("BreakIndicators LB controls");
            probe.expect("75%"); // Meteor Plus shows the remaining fraction.
            source.set(false);
            if (packet.get()) throw new AssertionError("BreakIndicators reverse setting");
            probe.expect("");
            packet.set(true);
            show.set(false);
            if (toggle.get() || source.isVisible() || tint.isVisible())
                throw new AssertionError("BreakIndicators conditional settings");
            probe.expect("");
            show.set(true);
            host.setEnabled(false);
            probe.expect("");
        } finally {
            mine.blocks = original;
            color.set(initialColor);
            packet.set(usePacket);
            show.set(visible);
            host.setEnabled(enabled);
        }
        MeteorClient.LOG.info("MCL TEST BreakIndicators mixin settings and percentage overlay passed");
    }
}
