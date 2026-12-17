package meteordevelopment.meteorclient.systems.hud;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorcompat.HudBridge;
import net.minecraft.nbt.CompoundTag;

/** Base for add-on HUD elements. The overlay renderer draws active elements after the add-on event. */
public abstract class HudElement implements ISerializable<HudElement> {
    public final HudElementInfo<?> info;
    private boolean active = true;
    boolean explicitlyPlaced;
    public final Settings settings = new Settings();
    public boolean autoAnchors = true;
    public final HudBox box = new HudBox(this);
    public int x;
    public int y;

    public HudElement(HudElementInfo<?> info) {
        this.info = info;
    }

    public boolean isActive() {
        return active;
    }

    public void toggle() {
        active = !active;
        HudBridge.visibilityChanged(this);
    }

    public void setSize(double width, double height) {
        box.setSize(width, height);
    }

    /** Move to an absolute screen position, retaining manual anchors. */
    public void setPos(int x, int y) {
        box.setPos(box.x + x - box.getRenderX(), box.y + y - box.getRenderY());
        if (autoAnchors) box.updateAnchors();
        updatePos();
    }

    public void move(int dx, int dy) {
        box.move(dx, dy);
        updatePos();
    }

    public void updatePos() {
        x = box.getRenderX();
        y = box.getRenderY();
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getX2() { return x + getWidth(); }
    public int getY2() { return y + getHeight(); }
    public int getWidth() { return box.width; }
    public int getHeight() { return box.height; }

    public void tick(HudRenderer renderer) {}

    public void render(HudRenderer renderer) {}

    public void onFontChanged() {}

    public void remove() { Hud.get().remove(this); }

    public boolean isInEditor() { return !Utils.canUpdate() || HudEditorScreen.isOpen(); }

    public WWidget getWidget(GuiTheme theme) { return null; }

    protected double alignX(double width, Alignment alignment) {
        return box.alignX(getWidth(), width, alignment);
    }

    @Override public CompoundTag toTag() {
        var tag = new CompoundTag();
        tag.putString("name", info.name);
        tag.putBoolean("active", active);
        tag.put("settings", settings.toTag());
        tag.put("box", box.toTag());
        tag.putBoolean("autoAnchors", autoAnchors);
        return tag;
    }

    @Override public HudElement fromTag(CompoundTag tag) {
        active = tag.getBooleanOr("active", active);
        settings.fromTag(tag.getCompoundOrEmpty("settings"));
        box.fromTag(tag.getCompoundOrEmpty("box"));
        autoAnchors = tag.getBooleanOr("autoAnchors", autoAnchors);
        updatePos();
        HudBridge.visibilityChanged(this);
        return this;
    }
}
