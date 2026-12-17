package meteordevelopment.meteorclient.utils.misc;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;

public enum CursorStyle {
    Default, Click, Type;

    public CursorType getCursor() {
        return switch (this) {
            case Default -> CursorTypes.ARROW;
            case Click -> CursorTypes.POINTING_HAND;
            case Type -> CursorTypes.IBEAM;
        };
    }
}
