package meteordevelopment.meteorclient.utils.render;

import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.BuiltinFontFace;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.renderer.text.FontFamily;
import meteordevelopment.meteorclient.renderer.text.FontInfo;
import meteordevelopment.meteorclient.renderer.text.SystemFontFace;
import net.minecraft.util.Util;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Directory names are hints for add-ons. MCL only reads explicitly requested faces. */
public final class FontUtils {
    private FontUtils() {}

    public static Set<String> getSearchPaths() {
        var paths = new LinkedHashSet<String>();
        paths.add(new File(System.getProperty("java.home"), "lib/fonts").getAbsolutePath());
        for (var dir : getUFontDirs()) paths.add(dir.getAbsolutePath());
        for (var dir : getSFontDirs()) paths.add(dir.getAbsolutePath());
        return paths;
    }

    public static List<File> getUFontDirs() {
        String home = System.getProperty("user.home");
        return switch (Util.getPlatform()) {
            case WINDOWS -> List.of(new File(home, "AppData/Local/Microsoft/Windows/Fonts"));
            case OSX -> List.of(new File(home, "Library/Fonts"));
            default -> List.of(new File(home, ".local/share/fonts"), new File(home, ".fonts"));
        };
    }

    public static List<File> getSFontDirs() {
        return switch (Util.getPlatform()) {
            case WINDOWS -> List.of(new File(System.getenv().getOrDefault("SystemRoot", "C:\\Windows"), "Fonts"));
            case OSX -> List.of(new File("/System/Library/Fonts"));
            default -> List.of(new File("/usr/share/fonts"));
        };
    }

    private static BuiltinFontFace builtin(String name) {
        var family = Fonts.getFamily(Fonts.DEFAULT_FONT_FAMILY);
        if (family == null || name == null) return null;
        var type = switch (name) {
            case "Inter", "Inter-Regular" -> FontInfo.Type.Regular;
            case "Inter-Bold" -> FontInfo.Type.Bold;
            default -> null;
        };
        return family.get(type) instanceof BuiltinFontFace face ? face : null;
    }

    public static InputStream builtinFontStream(String name) {
        var face = builtin(name);
        if (face == null) return null;
        try {
            return Channels.newInputStream(face.byteChannelForRead());
        } catch (IllegalArgumentException missing) {
            return null;
        }
    }

    public static FontInfo getBuiltinFontInfo(String name) {
        return getFontInfo(builtinFontStream(name));
    }

    public static FontInfo getFontInfo(InputStream stream) {
        if (stream == null) return null;
        try (stream) {
            return metadata(Font.createFont(Font.TRUETYPE_FONT, stream));
        } catch (IOException | FontFormatException invalid) {
            return null;
        }
    }

    public static FontInfo getSysFontInfo(File file) {
        if (file == null || !file.isFile()) return null;
        try {
            return metadata(Font.createFont(Font.TRUETYPE_FONT, file));
        } catch (IOException | FontFormatException invalid) {
            return null;
        }
    }

    private static FontInfo metadata(Font font) {
        // Font.createFont returns PLAIN even for a bold face. Read its embedded name.
        var family = font.getFamily(Locale.ENGLISH);
        var fullName = font.getFontName(Locale.ENGLISH);
        var style = fullName.startsWith(family) ? fullName.substring(family.length()).strip() : "";
        return new FontInfo(family, FontInfo.Type.fromString(style));
    }

    public static void loadBuiltin(List<FontFamily> families, String name) {
        var face = builtin(name);
        if (face != null) add(families, face);
    }

    /** Only a single caller-supplied file is supported, never a recursive directory scan. */
    public static void loadSystem(List<FontFamily> families, File file) {
        var info = getSysFontInfo(file);
        if (info != null) add(families, new SystemFontFace(info, file.toPath()));
    }

    private static void add(List<FontFamily> families, FontFace face) {
        for (var family : families) {
            if (!family.getName().equalsIgnoreCase(face.info.family())) continue;
            if (!family.hasType(face.info.type())) family.addFont(face);
            return;
        }
        var family = new FontFamily(face.info.family());
        family.addFont(face);
        families.add(family);
    }
}
