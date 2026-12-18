package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.FontFamily;
import meteordevelopment.meteorclient.renderer.text.FontInfo;
import meteordevelopment.meteorclient.utils.render.FontUtils;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;

final class FontProbe {
    static void check() {
        var packer = new meteordevelopment.meteorclient.gui.renderer.packer.TexturePacker();
        var id = net.minecraft.resources.Identifier.withDefaultNamespace("textures/block/stone.png");
        var left = packer.add(id);
        var right = packer.add(id);
        try (var texture = packer.pack()) {
            if (left.atlas() != texture || right.atlas() != texture || left.get(16, 16).x2 != 0.5
                    || right.get(16, 16).x1 != 0.5 || right.get(16, 16).x2 != 1)
                throw new AssertionError("GUI atlas coordinates");
        }
        var script = new meteordevelopment.meteorclient.gui.utils.StarscriptTextBoxRenderer();
        if (script.getCompletions("{mc_v", 5).stream().noneMatch(t -> t.contains("mc_version")))
            throw new AssertionError("Starscript completion " + script.getCompletions("{mc_v", 5));
        var paths = FontUtils.getSearchPaths();
        for (var dir : FontUtils.getUFontDirs()) if (!paths.contains(dir.getAbsolutePath())) throw new AssertionError("user font paths");
        for (var dir : FontUtils.getSFontDirs()) if (!paths.contains(dir.getAbsolutePath())) throw new AssertionError("system font paths");
        var fonts = new ArrayList<FontFamily>();
        for (var type : new FontInfo.Type[] { FontInfo.Type.Regular, FontInfo.Type.Bold }) {
            var name = "Inter-" + type;
            var face = Fonts.getFamily("Inter").get(type);
            if (!face.info.equals(FontUtils.getBuiltinFontInfo(name))) throw new AssertionError("font metadata " + name);
            FontUtils.loadBuiltin(fonts, name);
            FontUtils.loadBuiltin(fonts, name);
            if (fonts.size() != 1 || fonts.getFirst().get(type) != face) throw new AssertionError("builtin face " + name);
        }
        if (FontUtils.builtinFontStream("../Inter-Regular") != null
                || FontUtils.getFontInfo(new ByteArrayInputStream(new byte[]{0, 1, 0, 0})) != null)
            throw new AssertionError("invalid font accepted");
        MeteorClient.LOG.info("MCL TEST bundled Inter metadata and explicit font selection passed");
    }
}
