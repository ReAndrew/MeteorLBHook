/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.PngInfo;
import org.jspecify.annotations.NonNull;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public class Texture extends AbstractTexture {
    public Texture(int width, int height, GpuFormat format, FilterMode min, FilterMode mag) {
        texture = RenderSystem.getDevice().createTexture("", 15, format, width, height, 1, 1);
        sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.REPEAT, min, mag, false);

        textureView = RenderSystem.getDevice().createTextureView(texture);
    }

    public int getWidth() {
        return getTexture().getWidth(0);
    }

    public int getHeight() {
        return getTexture().getHeight(0);
    }

    public void upload(byte[] bytes) {
        upload(ByteBuffer.wrap(bytes));
    }

    public void upload(ByteBuffer buffer) {
        int channels = texture.getFormat() == GpuFormat.RGBA8_UNORM ? 4 : 1;
        int bytes = Math.multiplyExact(Math.multiplyExact(getWidth(), getHeight()), channels);
        var pixels = buffer.duplicate();
        if (!pixels.hasRemaining()) pixels.flip();
        if (pixels.remaining() != bytes) throw new IllegalArgumentException("Wrong texture data length");
        try (var image = getImage()) {
            MemoryUtil.memByteBuffer(image.getPointer(), bytes).put(pixels);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
        }
    }

    private @NonNull NativeImage getImage() {
        NativeImage.Format imageFormat = switch (texture.getFormat()) {
            case RGBA8_UNORM -> NativeImage.Format.RGBA;
            case R8_UNORM -> NativeImage.Format.LUMINANCE;
            default -> throw new IllegalArgumentException("Unsupported texture format: " + texture.getFormat());
        };

        // Workaround for writeToTexture(IntBuffer) overload comparing width * height to the size of the int buffer.
        // And since we are working with pixels which are only one byte in size, the sizes don't match
        return new NativeImage(imageFormat, getWidth(), getHeight(), false);
    }

    public static Texture readResource(String path, boolean flipY, FilterMode filter) {
        try (var in = Texture.class.getResourceAsStream(path)) {
            if (in == null) return null;

            var data = TextureUtil.readResource(in);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PngInfo.validateHeader(data);
                data.rewind();
                IntBuffer width = stack.mallocInt(1);
                IntBuffer height = stack.mallocInt(1);
                IntBuffer comp = stack.mallocInt(1);

                ByteBuffer image;
                STBImage.stbi_set_flip_vertically_on_load_thread(flipY ? 1 : 0);
                try {
                    image = STBImage.stbi_load_from_memory(data, width, height, comp, 4);
                } finally {
                    STBImage.stbi_set_flip_vertically_on_load_thread(0);
                }
                if (image == null) return null;
                try {
                    var texture = new Texture(width.get(0), height.get(0), GpuFormat.RGBA8_UNORM, filter, filter);
                    try {
                        texture.upload(image);
                        return texture;
                    } catch (RuntimeException | Error failure) {
                        texture.close();
                        throw failure;
                    }
                } finally {
                    STBImage.stbi_image_free(image);
                }
            } finally {
                MemoryUtil.memFree(data);
            }
        } catch (IOException _) {
            return null;
        }
    }
}
