package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.systems.hud.*;
import net.minecraft.client.Minecraft;

/** Detached fixture. It never registers a control or draws over the actual HUD. */
final class HudPositionProbe extends HudElement {
    private static final HudElementInfo<HudPositionProbe> INFO =
            new HudElementInfo<>(Hud.GROUP, "position-probe", "", HudPositionProbe::new);
    private final BoolSetting flag = settings.getDefaultGroup().add(new BoolSetting.Builder()
            .name("flag").defaultValue(false).build());

    private HudPositionProbe() { super(INFO); }

    static void check(Minecraft mc) {
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        var sample = INFO.create();
        var box = sample.box;
        sample.setSize(20.25, 10.5);
        sample.setSize(-1, -1);
        sample.setPos(w - 28, h - 16);
        if (!sample.isActive() || !sample.autoAnchors || sample.getX2() != w - 7 || sample.getY2() != h - 5
                || box.xAnchor != XAnchor.Right || box.yAnchor != YAnchor.Bottom || box.x != -7 || box.y != -5)
            throw new AssertionError("HUD corner anchors and size");
        if (sample.alignX(10, Alignment.Auto) != 11 || sample.alignX(10, Alignment.Center) != 5.5
                || sample.alignX(10, Alignment.Left) != 0) throw new AssertionError("HUD text alignment");

        box.setXAnchor(XAnchor.Center);
        box.setYAnchor(YAnchor.Center);
        sample.updatePos();
        if (sample.x != w - 28 || sample.y != h - 16) throw new AssertionError("Anchor change moved the HUD");
        box.setPos(0, 0);
        sample.updatePos();
        if (sample.x != w / 2 - 10 || sample.y != h / 2 - 5) throw new AssertionError("GUI center");
        sample.move(-w, -h);
        if (box.xAnchor != XAnchor.Left || box.yAnchor != YAnchor.Top || sample.x != 0 || sample.y != 0)
            throw new AssertionError("HUD move to top left");

        sample.autoAnchors = false;
        box.setXAnchor(XAnchor.Right);
        box.setYAnchor(YAnchor.Bottom);
        sample.setPos(13, 17);
        sample.setSize(25, 15);
        if (sample.x != 13 || sample.y != 17 || box.x != 34 - w || box.y != 28 - h)
            throw new AssertionError("HUD resized during drawing");
        sample.updatePos();
        sample.flag.set(true);
        sample.toggle();
        var loaded = INFO.create();
        loaded.setSize(25, 15);
        loaded.fromTag(sample.toTag());
        if (loaded.isActive() || loaded.autoAnchors || !loaded.flag.get() || loaded.getX() != 9 || loaded.getY() != 13
                || loaded.box.xAnchor != XAnchor.Right || loaded.box.yAnchor != YAnchor.Bottom)
            throw new AssertionError("HUD NBT round trip");
        loaded.fromTag(INFO.create().toTag());
        if (!loaded.isActive() || !loaded.autoAnchors || loaded.flag.get()) throw new AssertionError("HUD NBT reset");
        loaded.box.setPos(10, h - 20);
        loaded.updatePos();
        if (loaded.box.yAnchor != YAnchor.Top || loaded.x != 10 || loaded.y != h - 20)
            throw new AssertionError("Automatic HUD column changed its anchors");
        MeteorClient.LOG.info("MCL TEST scaled HUD anchors, movement, alignment and NBT passed");
    }
}
