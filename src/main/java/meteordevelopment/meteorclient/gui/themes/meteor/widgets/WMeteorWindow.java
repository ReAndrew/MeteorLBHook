package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.utils.render.color.Color;

/** Meteorist hooks this type. Normal windows are collected by WindowBridge and drawn by LB. */
public class WMeteorWindow extends WWindow implements MeteorWidget {
    public WMeteorWindow(WWidget icon, String title) { super(icon, title); }

    @Override protected WHeader header(WWidget icon) { return new WHeader(icon) {}; }

    @Override protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (expanded || animProgress > 0) renderer.quad(x, y, width, height, new Color(17, 17, 17, 224));
        super.onRender(renderer, mouseX, mouseY, delta);
    }
}
