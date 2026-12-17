package meteordevelopment.meteorclient.systems.hud.elements;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import org.meteordev.starscript.Script;
import org.meteordev.starscript.Section;
import org.meteordev.starscript.compiler.Compiler;
import org.meteordev.starscript.compiler.Parser;
import org.meteordev.starscript.utils.StarscriptError;

/** Common base for add-on text HUDs. */
public class TextHud extends HudElement {
    public enum Shown {
        Always, WhenTrue, WhenFalse;

        @Override public String toString() {
            return switch (this) {
                case Always -> "Always";
                case WhenTrue -> "When True";
                case WhenFalse -> "When False";
            };
        }
    }

    private static final Color[] COLORS = {Color.WHITE, new Color(175, 175, 175), new Color(25, 225, 25), new Color(225, 25, 25)};
    private final SettingGroup general = settings.getDefaultGroup();
    private final SettingGroup visibility = settings.createGroup("Shown");
    private final SettingGroup scaling = settings.createGroup("Scale");
    private final SettingGroup backdrop = settings.createGroup("Background");
    private volatile boolean dirty = true;
    private int remaining;
    private Script script, filter;
    private Section output;

    public final Setting<String> text = general.add(new StringSetting.Builder().name("text")
            .description("Starscript text to display.").defaultValue("").onChanged(_ -> dirty = true).build());
    public final Setting<Integer> updateDelay = general.add(new IntSetting.Builder().name("update-delay")
            .description("Ticks to skip between updates.").defaultValue(0).min(0).max(100)
            .onChanged(_ -> remaining = 0).build());
    public final Setting<Boolean> shadow = general.add(new BoolSetting.Builder().name("shadow")
            .defaultValue(true).onChanged(_ -> remaining = 0).build());
    public final Setting<Integer> border = general.add(new IntSetting.Builder().name("border")
            .defaultValue(0).min(0).sliderMax(10).onChanged(_ -> remaining = 0).build());
    public final Setting<Shown> shown = visibility.add(new EnumSetting.Builder<Shown>().name("shown")
            .defaultValue(Shown.Always).onChanged(_ -> dirty = true).build());
    public final Setting<String> condition = visibility.add(new StringSetting.Builder().name("condition")
            .description("Starscript expression that returns true or false.").defaultValue("")
            .visible(() -> shown.get() != Shown.Always).onChanged(_ -> dirty = true).build());
    public final Setting<Boolean> customScale = scaling.add(new BoolSetting.Builder().name("custom-scale")
            .defaultValue(false).onChanged(_ -> remaining = 0).build());
    public final Setting<Double> scale = scaling.add(new DoubleSetting.Builder().name("scale").defaultValue(1)
            .min(0.5).sliderRange(0.5, 3).visible(customScale::get).onChanged(_ -> remaining = 0).build());
    public final Setting<Boolean> background = backdrop.add(new BoolSetting.Builder().name("background").defaultValue(false).build());
    public final Setting<SettingColor> backgroundColor = backdrop.add(new ColorSetting.Builder().name("background-color")
            .defaultValue(new SettingColor(25, 25, 25, 50)).visible(background::get).build());

    public TextHud(HudElementInfo<?> info) { super(info); }

    public static Color getSectionColor(int i) {
        return i >= 0 && i < COLORS.length ? COLORS[i] : Color.WHITE;
    }

    private double getScale() { return customScale.get() ? scale.get() : Hud.get().getTextScale(); }

    private static Script compile(String source) {
        var parsed = Parser.parse(source);
        if (parsed.hasErrors()) throw new StarscriptError(parsed.errors.getFirst().toString());
        return Compiler.compile(parsed);
    }

    private void evaluate() {
        if (dirty) {
            dirty = false;
            script = null;
            filter = shown.get() == Shown.Always ? null : compile(condition.get());
            script = compile(text.get());
        }
        if (script == null) return;
        if (filter != null && !MeteorStarscript.ss.run(filter).toString()
                .equalsIgnoreCase(shown.get() == Shown.WhenTrue ? "true" : "false")) {
            output = null;
            return;
        }
        output = MeteorStarscript.ss.run(script);
        if (output.toString().isBlank()) output = null;
    }

    @Override public void tick(HudRenderer renderer) {
        if (!dirty && remaining > 0) { remaining--; return; }
        remaining = updateDelay.get();
        try {
            evaluate();
        } catch (StarscriptError error) {
            // Show script errors in the element without flooding chat on every tick.
            output = new Section(3, error.getMessage());
        }
        if (output == null) { setSize(0, 0); return; }
        double width = 0;
        double factor = getScale();
        for (var s = output; s != null; s = s.next) width += renderer.textWidth(s.text, shadow.get(), factor);
        setSize(width + 2 * border.get(), renderer.textHeight(shadow.get(), factor) + 2 * border.get());
    }

    @Override public void onFontChanged() { remaining = 0; }

    @Override public void render(HudRenderer renderer) {
        if (dirty) tick(renderer);
        if (output == null) return;
        if (background.get()) renderer.quad(x, y, getWidth(), getHeight(), backgroundColor.get());
        double left = x + border.get();
        double factor = getScale();
        for (var s = output; s != null; s = s.next)
            left = renderer.text(s.text, left, y + border.get(), getSectionColor(s.index), shadow.get(), factor);
    }
}
