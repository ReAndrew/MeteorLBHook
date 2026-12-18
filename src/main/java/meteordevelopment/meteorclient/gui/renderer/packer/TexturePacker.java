package meteordevelopment.meteorclient.gui.renderer.packer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import meteordevelopment.meteorclient.renderer.Texture;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** Optional add-on atlas. The caller owns the returned GPU texture. */
public class TexturePacker {
    private static final int LIMIT = 4096;
    private record Tile(GuiTexture icon, TextureRegion region, byte[] pixels, int x, int y, int w, int h) {}
    private final List<Tile> tiles = new ArrayList<>();
    private int x, y, width, height;

    public GuiTexture add(Identifier id) {
        try (var input = Minecraft.getInstance().getResourceManager().open(id);
             var image = NativeImage.read(input)) {
            int w = image.getWidth(), h = image.getHeight();
            int left = x + w > LIMIT ? 0 : x;
            int top = x + w > LIMIT ? height : y;
            if (w > LIMIT || top + h > LIMIT) throw new IllegalArgumentException("Atlas too large for " + id);
            byte[] pixels = new byte[w * h * 4];
            if (image.format() != NativeImage.Format.RGBA) throw new IOException("Expected RGBA icon");
            image.getPixelBytes().get(pixels);
            var icon = new GuiTexture();
            var region = new TextureRegion(w, h);
            icon.add(region);
            tiles.add(new Tile(icon, region, pixels, left, top, w, h));
            x = left + w;
            y = top;
            width = Math.max(width, x);
            height = Math.max(height, y + h);
            return icon;
        } catch (IOException error) {
            throw new UncheckedIOException(id.toString(), error);
        }
    }

    public Texture pack() {
        if (tiles.isEmpty()) throw new IllegalStateException("Empty texture atlas");
        byte[] atlas = new byte[width * height * 4];
        for (var tile : tiles) for (int row = 0; row < tile.h; row++) {
            System.arraycopy(tile.pixels, row * tile.w * 4, atlas, ((tile.y + row) * width + tile.x) * 4, tile.w * 4);
        }
        var texture = new Texture(width, height, GpuFormat.RGBA8_UNORM, FilterMode.NEAREST, FilterMode.NEAREST);
        try { texture.upload(atlas); }
        catch (RuntimeException | Error failure) { texture.close(); throw failure; }
        for (var tile : tiles) {
            tile.icon.atlas = texture;
            tile.region.x1 = (double) tile.x / width;
            tile.region.x2 = (double) (tile.x + tile.w) / width;
            tile.region.y1 = (double) tile.y / height;
            tile.region.y2 = (double) (tile.y + tile.h) / height;
        }
        tiles.clear();
        x = y = width = height = 0;
        return texture;
    }
}
