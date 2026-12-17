package meteordevelopment.meteorclient.utils.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import meteordevelopment.meteorclient.renderer.Texture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Account previews use the local default skins bundled with the game. */
public class PlayerHeadTexture extends Texture {
    private final boolean rotate;

    public PlayerHeadTexture(byte[] pixels, boolean rotate) {
        super(8, 8, GpuFormat.RGBA8_UNORM, FilterMode.NEAREST, FilterMode.NEAREST);
        this.rotate = rotate;
        try { upload(pixels); }
        catch (RuntimeException failure) { close(); throw failure; }
    }

    public PlayerHeadTexture() { this(DefaultPlayerSkin.getDefaultTexture()); }
    public PlayerHeadTexture(Identifier skin) { this(read(skin), false); }
    public boolean needsRotate() { return rotate; }

    private static byte[] read(Identifier skin) {
        try (var stream = PlayerHeadTexture.class.getResourceAsStream("/assets/" + skin.getNamespace() + "/" + skin.getPath())) {
            if (stream == null) throw new IOException("Missing skin " + skin);
            var image = ImageIO.read(stream);
            if (image == null || image.getWidth() < 16 || image.getHeight() < 16)
                throw new IOException("Invalid skin " + skin);
            var pixels = new byte[8 * 8 * 4];
            int i = 0;
            for (int y = 8; y < 16; y++) for (int x = 8; x < 16; x++) {
                int pixel = image.getRGB(x, y);
                pixels[i++] = (byte)(pixel >> 16);
                pixels[i++] = (byte)(pixel >> 8);
                pixels[i++] = (byte)pixel;
                pixels[i++] = (byte)(pixel >> 24);
            }
            return pixels;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static byte[] downloadHead(String url) throws IOException {
        throw new IOException("Only Minecraft's local account previews are supported");
    }
}
