package meteordevelopment.meteorclient.systems.hud;

import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Coordinates here are offsets from the selected edge or center, in scaled GUI pixels. */
public class HudBox implements ISerializable<HudBox> {
    private final HudElement element;

    public XAnchor xAnchor = XAnchor.Left;
    public YAnchor yAnchor = YAnchor.Top;
    public int x;
    public int y;
    int width;
    int height;

    public HudBox(HudElement element) {
        this.element = element;
    }

    public void setSize(double width, double height) {
        if (width >= 0 && Double.isFinite(width)) this.width = (int) Math.ceil(width);
        if (height >= 0 && Double.isFinite(height)) this.height = (int) Math.ceil(height);
    }

    public void setPos(int x, int y) {
        this.x = x;
        this.y = y;
    }

    private static int screenWidth() {
        var mc = Minecraft.getInstance();
        return mc == null || mc.getWindow() == null ? 0 : mc.getWindow().getGuiScaledWidth();
    }

    private static int screenHeight() {
        var mc = Minecraft.getInstance();
        return mc == null || mc.getWindow() == null ? 0 : mc.getWindow().getGuiScaledHeight();
    }

    private int originX(XAnchor anchor) {
        return switch (anchor) {
            case Left -> 0;
            case Center -> screenWidth() / 2 - width / 2;
            case Right -> screenWidth() - width;
        };
    }

    private int originY(YAnchor anchor) {
        return switch (anchor) {
            case Top -> 0;
            case Center -> screenHeight() / 2 - height / 2;
            case Bottom -> screenHeight() - height;
        };
    }

    public void setXAnchor(XAnchor anchor) {
        if (xAnchor == anchor) return;
        x = getRenderX() - originX(anchor);
        xAnchor = anchor;
    }

    public void setYAnchor(YAnchor anchor) {
        if (yAnchor == anchor) return;
        y = getRenderY() - originY(anchor);
        yAnchor = anchor;
    }

    public void updateAnchors() {
        setXAnchor(getXAnchor(getRenderX()));
        setYAnchor(getYAnchor(getRenderY()));
    }

    public void move(int dx, int dy) {
        setPos(x + dx, y + dy);
        if (element != null && element.autoAnchors) updateAnchors();
        if (xAnchor == XAnchor.Left) x = Math.max(0, x);
        if (xAnchor == XAnchor.Right) x = Math.min(0, x);
        if (yAnchor == YAnchor.Top) y = Math.max(0, y);
        if (yAnchor == YAnchor.Bottom) y = Math.min(0, y);
    }

    public XAnchor getXAnchor(double x) {
        double third = screenWidth() / 3.0;
        if (third == 0) return XAnchor.Left;
        boolean left = x <= third;
        boolean right = x + width >= 2 * third;
        return left == right ? XAnchor.Center : left ? XAnchor.Left : XAnchor.Right;
    }

    public YAnchor getYAnchor(double y) {
        double third = screenHeight() / 3.0;
        if (third == 0) return YAnchor.Top;
        boolean top = y <= third;
        boolean bottom = y + height >= 2 * third;
        return top == bottom ? YAnchor.Center : top ? YAnchor.Top : YAnchor.Bottom;
    }

    public int getRenderX() { return originX(xAnchor) + x; }

    public int getRenderY() { return originY(yAnchor) + y; }

    public double alignX(double width, double elementWidth, Alignment alignment) {
        double space = width - elementWidth;
        var anchor = alignment == Alignment.Auto ? xAnchor : XAnchor.valueOf(alignment.name());
        return switch (anchor) {
            case Center -> space / 2;
            case Right -> space;
            case Left -> 0;
        };
    }

    @Override
    public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.putString("x-anchor", xAnchor.name());
        tag.putString("y-anchor", yAnchor.name());
        tag.putInt("x", x);
        tag.putInt("y", y);
        return tag;
    }

    @Override
    public HudBox fromTag(CompoundTag tag) {
        String horizontal = tag.getStringOr("x-anchor", "");
        String vertical = tag.getStringOr("y-anchor", "");
        for (var a : XAnchor.values()) if (a.name().equals(horizontal)) xAnchor = a;
        for (var a : YAnchor.values()) if (a.name().equals(vertical)) yAnchor = a;
        x = tag.getIntOr("x", x);
        y = tag.getIntOr("y", y);
        return this;
    }
}
