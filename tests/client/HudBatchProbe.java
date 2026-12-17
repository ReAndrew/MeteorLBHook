package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.hud.XAnchor;
import meteordevelopment.meteorclient.systems.hud.YAnchor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import java.util.ArrayList;

/** Exercise the add-on overloads without registering a new HUD type or ClickGUI panel. */
final class HudBatchProbe extends HudElement {
    static final HudElementInfo<HudBatchProbe> INFO =
            new HudElementInfo<>(Hud.GROUP, "batch-probe", "", HudBatchProbe::new);
    private static final HudElementInfo<HudBatchProbe>.Preset FIRST = INFO.addPreset("First", e -> e.apply(1));
    private static final HudElementInfo<HudBatchProbe>.Preset SECOND = INFO.addPreset("Second", e -> e.apply(2));
    private int preset, calls, ticks, frames;

    private HudBatchProbe() {
        super(INFO);
        setSize(20, 10);
    }

    private void apply(int id) { preset = id; calls++; }
    @Override public void tick(HudRenderer renderer) { ticks++; }
    @Override public void render(HudRenderer renderer) { frames++; }

    private void expect(int id, int frame, int left, int top, XAnchor horizontal, YAnchor vertical) {
        if (preset != id || calls != (id == 0 ? 0 : 1) || frames != frame || ticks != (frame == 0 ? 0 : 1))
            throw new AssertionError("HUD preset " + id + " calls=" + calls + " ticks=" + ticks + " frames=" + frames);
        if (box.xAnchor != horizontal || box.yAnchor != vertical || box.getRenderX() != left || box.getRenderY() != top
                || frame > 0 && (x != left || y != top))
            throw new AssertionError("HUD position " + x + "," + y + " expected " + left + "," + top);
    }

    static void check(Minecraft mc) {
        var hud = Hud.get();
        if (hud.iterator().hasNext()) throw new AssertionError("HUD batch requires an empty overlay");
        var graphics = new GuiGraphicsExtractor(mc, new GuiRenderState(), 0, 0);
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        var items = new ArrayList<HudBatchProbe>();
        try {
            hud.add(INFO, 13, 17);
            hud.add(INFO, -7, -9, XAnchor.Right, YAnchor.Bottom);
            hud.add(FIRST, w - 25, 19);
            hud.add(SECOND, 3, -4, XAnchor.Center, YAnchor.Center);
            for (var item : hud) items.add((HudBatchProbe) item);
            if (items.size() != 4 || hud.find(INFO.name) != null) throw new AssertionError("HUD batch creation");
            for (int frame = 0; frame <= 4; frame++) {
                if (frame == 1) hud.tick();
                if (frame == 4) items.get(2).remove();
                if (frame > 0) hud.render(graphics, 0.05);
                items.get(0).expect(0, frame, 13, 17, XAnchor.Left, YAnchor.Top);
                items.get(1).expect(0, frame, w - 27, h - 19, XAnchor.Right, YAnchor.Bottom);
                items.get(2).expect(1, Math.min(frame, 3), w - 25, 19, XAnchor.Right, YAnchor.Top);
                items.get(3).expect(2, frame, w / 2 - 7, h / 2 - 9, XAnchor.Center, YAnchor.Center);
            }
            for (var item : hud) if (item == items.get(2)) throw new AssertionError("HUD instance still mounted");
        } finally {
            hud.clear();
        }
        if (hud.iterator().hasNext()) throw new AssertionError("HUD clear");
        var lag = hud.find("lag-notifier");
        hud.add(lag, 3, 4);
        var positioned = hud.iterator().next();
        var commands = net.ccbluex.liquidbounce.features.command.CommandManager.INSTANCE;
        commands.execute("meteorhud add lag-notifier");
        if (hud.mounted(lag) == null || hud.mounted(lag) == positioned) throw new AssertionError("shared HUD instances");
        commands.execute("meteorhud remove lag-notifier");
        if (hud.mounted(lag) != null || hud.iterator().next() != positioned || !positioned.isActive())
            throw new AssertionError("removing the ClickGUI overlay removed the add-on copy");
        positioned.remove();
        if (hud.iterator().hasNext()) throw new AssertionError("mixed HUD cleanup");
        MeteorClient.LOG.info("MCL TEST HUD instances, preset callbacks, tick, frames and removal passed");
    }
}
