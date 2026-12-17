package meteordevelopment.meteorclient.renderer.text;

import org.jspecify.annotations.NullMarked;

import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;

@NullMarked
public final class BuiltinFontFace extends FontFace {
    private final String name;

    public BuiltinFontFace(FontInfo info, String name) {
        super(info);

        this.name = name;
    }

    @Override
    public ReadableByteChannel byteChannelForRead() {
        InputStream inputStream = BuiltinFontFace.class.getResourceAsStream("/assets/meteor-client/fonts/" + name + ".ttf");
        if (inputStream == null && (name.equals("Inter-Regular") || name.equals("Inter-Bold"))) {
            inputStream = BuiltinFontFace.class.getResourceAsStream("/resources/liquidbounce/themes/liquidbounce/fonts/" + name + ".ttf");
        }
        if (inputStream == null) {
            throw new IllegalArgumentException("Builtin font '" + this.name + "' not found");
        }
        return Channels.newChannel(inputStream);
    }

    @Override
    public String toString() {
        return super.toString() + " (builtin)";
    }
}
