package meteordevelopment.meteorclient.systems.hud;

import meteordevelopment.meteorcompat.BugNotifier;
import meteordevelopment.meteorcompat.HudBridge;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.System;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Registry and overlay renderer for Meteor add-on HUD elements. */
public class Hud extends System<Hud> implements Iterable<HudElement> {
    public static final HudGroup GROUP = new HudGroup("Meteor");

    public boolean active = true;
    public Settings settings = new Settings();
    public final Map<String, HudElementInfo<?>> infos = new LinkedHashMap<>();
    // Callbacks can toggle another element while the HUD is drawing.
    private final CopyOnWriteArrayList<HudElement> elements = new CopyOnWriteArrayList<>();
    private final HudRenderer renderer = HudRenderer.INSTANCE;
    private static Hud instance;

    public Hud() {
        super("hud");
        register(meteordevelopment.meteorclient.systems.hud.elements.LagNotifierHud.INFO);
    }

    public static Hud get() {
        if (instance == null) instance = new Hud();
        return instance;
    }

    @Override
    public void init() {}

    public void register(HudElementInfo<?> info) {
        if (info == null || infos.putIfAbsent(info.name, info) != null) return;
        HudBridge.register(info);
        MeteorClient.LOG.info("Registered Meteor HUD element {}", info.name);
    }

    public HudElement mounted(HudElementInfo<?> info) {
        for (var element : elements) if (element.info == info && !element.explicitlyPlaced) return element;
        return null;
    }

    public HudElement add(HudElementInfo<?> info) {
        var current = mounted(info);
        var element = current == null ? HudBridge.instance(info) : current;
        if (!element.isActive()) element.toggle();
        syncVisibility(element);
        return element;
    }

    // The API with explicit coordinates creates independent instances. Only the instance
    // owned by ClickGUI participates in its automatic column and persisted visibility.
    private void place(HudElement element, int x, int y, XAnchor horizontal, YAnchor vertical) {
        element.explicitlyPlaced = true;
        element.box.setPos(x, y);
        if (horizontal == null || vertical == null) element.box.updateAnchors();
        else {
            element.box.xAnchor = horizontal;
            element.box.yAnchor = vertical;
        }
        element.updatePos();
        if (elements.addIfAbsent(element)) element.settings.registerColorSettings(null);
    }

    public void add(HudElementInfo<?> info, int x, int y, XAnchor horizontal, YAnchor vertical) {
        place(info.create(), x, y, horizontal, vertical);
    }

    public void add(HudElementInfo<?> info, int x, int y) {
        add(info, x, y, null, null);
    }

    public <T extends HudElement> void add(HudElementInfo<T>.Preset preset, int x, int y,
                                          XAnchor horizontal, YAnchor vertical) {
        var element = preset.info.create();
        preset.callback.accept(element);
        place(element, x, y, horizontal, vertical);
    }

    public <T extends HudElement> void add(HudElementInfo<T>.Preset preset, int x, int y) {
        add(preset, x, y, null, null);
    }

    public void syncVisibility(HudElement element) {
        if (element.isActive()) {
            if (elements.addIfAbsent(element)) element.settings.registerColorSettings(null);
        } else if (elements.remove(element)) element.settings.unregisterColorSettings();
    }

    void remove(HudElement element) {
        if (!elements.contains(element)) return;
        if (element.isActive()) element.toggle();
        syncVisibility(element);
    }

    public boolean remove(HudElementInfo<?> info) {
        var element = mounted(info);
        if (element == null) return false;
        try { element.remove(); }
        finally { remove(element); }
        return true;
    }

    public void clear() {
        for (var element : elements) remove(element);
    }

    public HudElementInfo<?> find(String name) {
        for (HudElementInfo<?> i : infos.values()) if (i.name.equalsIgnoreCase(name)) return i;
        return null;
    }

    public void tick() {
        if (!active) return;
        for (var element : elements) {
            if (!element.isActive()) continue;
            try { element.tick(renderer); }
            catch (Throwable error) { BugNotifier.report("HUD / " + element.info.name, error); }
        }
    }

    public void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics, double delta) {
        if (!active || elements.isEmpty()) return;
        renderer.begin(graphics, delta);
        try {
            int y = 10;
            for (var element : elements) {
                if (!element.isActive()) continue;
                try {
                    boolean stacked = HudBridge.layout(element, y);
                    element.render(renderer);
                    if (stacked && element.getHeight() > 0) y += element.getHeight() + 6;
                } catch (Throwable error) {
                    BugNotifier.report("HUD / " + element.info.name, error);
                }
            }
        } finally {
            renderer.end();
        }
    }

    public boolean hasCustomFont() { return false; }

    public double getTextScale() { return 1.0; }

    @Override
    public java.util.Iterator<HudElement> iterator() {
        return elements.iterator();
    }
}
