package meteordevelopment.meteorclient.settings;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.IGetter;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Base of the Meteor setting hierarchy. Reimplemented (not copied) because the LiquidBounce
 * bridge attaches an equivalent {@code Value} for every setting of a module.
 * Shape is byte-compatible with Meteor 26.x: the concrete settings are shipped precompiled.
 */
public abstract class Setting<T> implements IGetter<T>, ISerializable<T> {
    private static final List<String> NO_SUGGESTIONS = Collections.emptyList();

    public final String name;
    public final String title;
    public final String description;
    private final IVisible visible;
    protected final T defaultValue;
    protected T value;
    public final Consumer<Setting<T>> onModuleActivated;
    private final Consumer<T> onChanged;
    private final transient List<WeakReference<Runnable>> mirrors = new CopyOnWriteArrayList<>();
    private transient long changes;
    public Module module;
    public boolean lastWasVisible;

    public Setting(String name, String description, T defaultValue, Consumer<T> onChanged,
                   Consumer<Setting<T>> onModuleActivated, IVisible visible) {
        this.name = name;
        this.title = Utils.nameToTitle(name);
        this.description = description;
        this.defaultValue = defaultValue;
        this.onChanged = onChanged;
        this.onModuleActivated = onModuleActivated;
        this.visible = visible;
        // Concrete Meteor settings copy mutable defaults in resetImpl().
        resetImpl();
    }

    public T get() {
        return value;
    }

    public boolean set(T value) {
        if (!isValueValid(value)) return false;
        this.value = value;
        onChanged();
        return true;
    }

    protected void resetImpl() {
        value = defaultValue;
    }

    public void reset() {
        resetImpl();
        onChanged();
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public boolean parse(String text) {
        T parsed = parseImpl(text);
        return parsed != null && set(parsed);
    }

    public boolean wasChanged() {
        return !Objects.equals(value, defaultValue);
    }

    public void onChanged() {
        changes++;
        try {
            if (onChanged != null) onChanged.accept(value);
        } finally {
            updateMirrors();
        }
    }

    /** LB controls own their listeners. A temporary window can disappear while its setting survives. */
    public final void mcl$observe(Runnable refresh) {
        mirrors.removeIf(ref -> ref.refersTo(null));
        mirrors.add(new WeakReference<>(refresh));
    }

    private void updateMirrors() {
        for (var ref : mirrors) {
            var refresh = ref.get();
            if (refresh != null) refresh.run();
        }
    }

    public void onActivated() {
        if (onModuleActivated != null) onModuleActivated.accept(this);
    }

    public boolean isVisible() {
        return visible == null || visible.isVisible();
    }

    protected abstract T parseImpl(String text);

    protected abstract boolean isValueValid(T value);

    public Iterable<Identifier> getIdentifierSuggestions() {
        return Collections.emptyList();
    }

    public Iterable<String> getSuggestions() {
        return NO_SUGGESTIONS;
    }

    protected abstract CompoundTag save(CompoundTag tag);

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        return save(tag);
    }

    protected abstract T load(CompoundTag tag);

    public T fromTag(CompoundTag tag) {
        long before = changes;
        T loaded = load(tag);
        if (loaded != null) {
            value = loaded;
            // Some codecs call set() while others edit their list or color in place.
            if (changes == before) onChanged();
        }
        return value;
    }

    @Override
    public String toString() {
        return value.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return Objects.equals(name, ((Setting<?>) o).name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    public static <T> T parseId(Registry<T> registry, String id) {
        Identifier identifier = Identifier.tryParse(id);
        return identifier == null ? null : registry.getValue(identifier);
    }

    /** Shared fluent builder base; the concrete setting builders extend it. */
    public abstract static class SettingBuilder<B, V, S> {
        protected String name;
        protected String description;
        protected V defaultValue;
        protected IVisible visible;
        protected Consumer<V> onChanged;
        protected Consumer<Setting<V>> onModuleActivated;

        protected SettingBuilder(V defaultValue) {
            this.defaultValue = defaultValue;
        }

        public B name(String name) {
            this.name = name;
            return (B) this;
        }

        public B description(String description) {
            this.description = description;
            return (B) this;
        }

        public B defaultValue(V defaultValue) {
            this.defaultValue = defaultValue;
            return (B) this;
        }

        public B visible(IVisible visible) {
            this.visible = visible;
            return (B) this;
        }

        public B onChanged(Consumer<V> onChanged) {
            this.onChanged = onChanged;
            return (B) this;
        }

        public B onModuleActivated(Consumer<Setting<V>> onModuleActivated) {
            this.onModuleActivated = onModuleActivated;
            return (B) this;
        }

        public abstract S build();
    }
}
