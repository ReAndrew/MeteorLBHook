import java.io.File;
import javax.imageio.ImageIO;

/** Make sure the GPU drew the probe's turquoise glyphs in the bottom-right of the Minecraft framebuffer. */
final class RenderedText {
    public static void main(String[] args) throws Exception {
        var image = ImageIO.read(new File(args[0]));
        int width = image.getWidth(), height = image.getHeight();
        int text = 0, background = 0;
        for (int y = height - 60; y < height; y++) {
            for (int x = width - 150; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                if (r < 25 && g > 185 && b > 140 && g > b) text++;
                if ((rgb & 0xffffff) == 0x121212) background++;
            }
        }
        if (text < 40 || background < 250)
            throw new AssertionError("No visible Inter label, glyph pixels=" + text + ", background=" + background);
        System.out.println("MCL TEST visible Inter label passed (" + text + " foreground pixels)");
        // The client fixture uses a GUI scale of 2. Check both sides of the nested clip.
        int purple = 0, white = 0, outside = 0;
        for (int y = height - 96; y < height - 44; y++) {
            for (int x = width - 144; x < width; x++) {
                int rgb = image.getRGB(x, y) & 0xffffff;
                boolean inside = x >= width - 108 && x < width - 16 && y >= height - 82 && y < height - 58;
                if (rgb == 0x4a35a1) {
                    if (inside) purple++;
                    else outside++;
                }
                if (inside && rgb == 0xffffff) white++;
            }
        }
        if (purple < 1200 || white < 60 || outside > 0)
            throw new AssertionError("Clip background=" + purple + ", text=" + white + ", outside=" + outside);
        System.out.println("MCL TEST nested clip and caption passed (" + white + " text pixels, no overflow)");
        if (args.length > 1 && args[1].equals("hontun-gui")) {
            int orange = 0, corners = 0;
            for (int y = 0; y < 48; y++) for (int x = 0; x < 88; x++) {
                int rgb = image.getRGB(width / 4 * 2 - 44 + x, 48 + y) & 0xffffff;
                int r = rgb >> 16, g = (rgb >> 8) & 255, b = rgb & 255;
                if (r >= 244 && Math.abs(g - 102) < 10 && Math.abs(b - 51) < 10) orange++;
                if ((x < 3 || x >= 85) && (y < 3 || y >= 45) && rgb == 0x121212) corners++;
            }
            if (orange < 3500 || orange > 4090 || corners != 36)
                throw new AssertionError("Rounded UI fill=" + orange + " clear corners=" + corners);
            System.out.println("MCL TEST Hontun rounded UI passed (" + orange + " fill pixels, all corners clear)");
            int blue = 0, overflow = 0;
            for (int y = 0; y < 48; y++) for (int x = 0; x < 48; x++) {
                int rgb = image.getRGB(width / 4 * 2 - 112 + x, 48 + y) & 0xffffff;
                if (rgb == 0x35c4ff) {
                    if (x >= 12 && x < 36) blue++;
                    else overflow++;
                }
            }
            if (blue != 24 * 48 || overflow != 0)
                throw new AssertionError("Hontun second mesh fill=" + blue + " overflow=" + overflow);
            System.out.println("MCL TEST Hontun second draw, transform and clip passed (" + blue + " pixels)");
        }
    }
}
