package meteordevelopment.meteorclient.renderer;

import meteordevelopment.meteorclient.renderer.text.BuiltinFontFace;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.renderer.text.FontFamily;
import meteordevelopment.meteorclient.renderer.text.FontInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Advertise only font resources supplied by the installed LiquidBounce theme. */
public final class Fonts {
    public static final String DEFAULT_FONT_FAMILY = "Inter";
    public static final String[] BUILTIN_FONTS = {DEFAULT_FONT_FAMILY};
    public static final List<FontFamily> FONT_FAMILIES = new ArrayList<>();
    public static FontFace DEFAULT_FONT;

    static { refresh(); }
    private Fonts() {}

    public static void refresh() {
        FONT_FAMILIES.clear();
        var inter = new FontFamily(DEFAULT_FONT_FAMILY);
        for (var type : List.of(FontInfo.Type.Regular, FontInfo.Type.Bold))
            inter.addFont(new BuiltinFontFace(new FontInfo(DEFAULT_FONT_FAMILY, type), "Inter-" + type.name()));
        FONT_FAMILIES.add(inter);
        FONT_FAMILIES.sort(Comparator.comparing(FontFamily::getName, String.CASE_INSENSITIVE_ORDER));
        load(inter.get(FontInfo.Type.Regular));
    }

    /** Restrict the Meteor default to faces the active LB distribution actually supplies. */
    public static void load(FontFace face) {
        if (face == null) return;
        var family = getFamily(face.info.family());
        var available = family == null ? null : family.get(face.info.type());
        if (available != null) DEFAULT_FONT = available;
    }

    public static FontFamily getFamily(String name) {
        for (var family : FONT_FAMILIES) if (family.getName().equalsIgnoreCase(name)) return family;
        return null;
    }
}
