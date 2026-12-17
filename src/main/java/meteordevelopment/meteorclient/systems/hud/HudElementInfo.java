package meteordevelopment.meteorclient.systems.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class HudElementInfo<T extends HudElement> {
    public final HudGroup group;
    public final String name;
    public final String title;
    public final String description;
    public final Supplier<T> factory;
    public final List<Preset> presets = new ArrayList<>();

    public HudElementInfo(HudGroup group, String name, String description, Supplier<T> factory) {
        this(group, name, name, description, factory);
    }

    public HudElementInfo(HudGroup group, String name, String title, String description, Supplier<T> factory) {
        this.group = group;
        this.name = name;
        this.title = title;
        this.description = description;
        this.factory = factory;
    }

    public Preset addPreset(String title, Consumer<T> callback) {
        Preset preset = new Preset(this, title, callback);
        presets.add(preset);
        return preset;
    }

    public boolean hasPresets() {
        return !presets.isEmpty();
    }

    public T create() {
        return factory.get();
    }

    public class Preset {
        public final HudElementInfo<T> info = HudElementInfo.this;
        public final String title;
        public final Consumer<T> callback;

        public Preset(HudElementInfo<T> info, String title, Consumer<T> callback) {
            this.title = title;
            this.callback = callback;
        }
    }
}
