package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.hud.elements.TextHud;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.meteordev.starscript.value.Value;

/** Capture the strings and section colors sent to Minecraft without changing the visible HUD. */
final class TextHudProbe extends GuiGraphicsExtractor {
    private static final class Sample extends TextHud {
        static final HudElementInfo<Sample> INFO = new HudElementInfo<>(Hud.GROUP, "sample", "", Sample::new);
        Sample() { super(INFO); }
    }

    private final HudRenderer renderer = new HudRenderer();
    private final StringBuilder drawn = new StringBuilder();
    private boolean secondary, error;
    private int evaluations;

    private TextHudProbe(Minecraft mc) {
        super(mc, new GuiRenderState(), 0, 0);
        renderer.begin(this);
    }

    @Override public void text(Font font, String value, int x, int y, int color, boolean shadow) {
        drawn.append(value);
        if (!value.isBlank() && color == TextHud.getSectionColor(1).getPacked()) secondary = true;
        if (color == TextHud.getSectionColor(3).getPacked()) error = true;
        super.text(font, value, x, y, color, shadow);
    }

    static void check(Minecraft mc) {
        var probe = new TextHudProbe(mc);
        var globals = MeteorStarscript.ss.getGlobals();
        var before = globals.setRaw("mcl_probe_tick", () -> Value.number(++probe.evaluations));
        try {
            probe.checkTicks();
            int presets = 0;
            if (FabricLoader.getInstance().isModLoaded("numbyhack")) presets += probe.presets(Hud.get().find("numby-text"), 7);
            if (FabricLoader.getInstance().isModLoaded("meteorist")) presets += probe.presets(Hud.get().find("meteorist"), 4);
            MeteorClient.LOG.info("MCL TEST text HUD delay, visibility, sections and {} add-on presets passed", presets);
        } finally {
            if (before == null) globals.removeRaw("mcl_probe_tick");
            else globals.setRaw("mcl_probe_tick", before);
            probe.renderer.end();
        }
    }

    private String draw(TextHud hud) {
        drawn.setLength(0);
        secondary = error = false;
        hud.render(renderer);
        return drawn.toString();
    }

    private void checkTicks() {
        var hud = Sample.INFO.create();
        hud.text.set("Value #1{mcl_probe_tick}");
        hud.updateDelay.set(1);
        hud.tick(renderer);
        if (!draw(hud).equals("Value 1") || !secondary || !draw(hud).equals("Value 1")) throw new AssertionError("sections");
        hud.tick(renderer);
        if (!draw(hud).equals("Value 1")) throw new AssertionError("delayed tick");
        hud.tick(renderer);
        if (!draw(hud).equals("Value 2")) throw new AssertionError("next tick");
        hud.updateDelay.set(0);
        hud.tick(renderer);
        hud.tick(renderer);
        if (!draw(hud).equals("Value 4")) throw new AssertionError("every tick");
        hud.condition.set("{false}");
        hud.shown.set(TextHud.Shown.WhenTrue);
        if (!draw(hud).isEmpty() || hud.getHeight() != 0) throw new AssertionError("hidden text");
        hud.shown.set(TextHud.Shown.WhenFalse);
        if (!draw(hud).equals("Value 5")) throw new AssertionError("conditional text");
        hud.text.set("{");
        if (draw(hud).isBlank() || !error) throw new AssertionError("script error");
        hud.text.set(" ");
        if (!draw(hud).isEmpty() || hud.getHeight() != 0) throw new AssertionError("empty text");
    }

    private <T extends HudElement> int presets(HudElementInfo<T> info, int count) {
        if (info == null || info.presets.size() != count) throw new AssertionError("missing text presets");
        for (var preset : info.presets) {
            T element = info.create();
            preset.callback.accept(element);
            if (!(element instanceof TextHud hud) || hud.updateDelay.get() != 0) throw new AssertionError(preset.title);
            hud.tick(renderer);
            String label = draw(hud);
            if (error || label.isBlank() || label.contains("null") || label.contains("{") || label.contains("#1")
                    || hud.text.get().contains("#1") && !secondary || hud.getHeight() <= 0 || hud.getWidth() <= 0)
                throw new AssertionError("preset " + preset.title + " produced " + label);
        }
        return count;
    }
}
