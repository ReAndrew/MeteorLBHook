package meteordevelopment.meteorcompat;

import com.google.gson.JsonObject;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import meteordevelopment.meteorclient.gui.*;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.widgets.*;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.input.*;
import meteordevelopment.meteorclient.gui.widgets.pressable.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.ccbluex.liquidbounce.config.ConfigSystem;
import net.ccbluex.liquidbounce.config.autoconfig.AutoConfig;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.global.GlobalManager;
import net.minecraft.client.Minecraft;

public final class WidgetBridge {
    private static final Set<Tab> initializedTabs = Collections.newSetFromMap(new IdentityHashMap<>());
    private static ValueGroup tabs;
    private static net.minecraft.client.player.LocalPlayer player;
    private static final List<Widgets> live = new ArrayList<>();
    private WidgetBridge() {}

    private static java.util.concurrent.Executor actions(String name) {
        return task -> Minecraft.getInstance().execute(() -> {
            try { task.run(); }
            catch (Exception | LinkageError error) { BugNotifier.report(name + " / GUI", error); }
        });
    }

    public static void attachTabs(MeteorCompatAddon addon) {
        var registered = Tabs.get();
        if (registered.isEmpty()) return;
        if (tabs == null) tabs = new ValueGroup("Meteor Tabs", new CopyOnWriteArrayList<>());
        var names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (var value : tabs.getContainedValues()) names.add(value.getName());
        for (var tab : registered) {
            if (!initializedTabs.add(tab)) continue;
            try {
                var screen = tab.createScreen(GuiThemes.get());
                screen.initWidgets();
                String name = tab.name;
                for (int n=2; names.contains(name); n++) name = tab.name + " " + n;
                var group = group(name, screen.widgets(), actions(name));
                if (group.getContainedValues().length == 0) continue;
                if (tabs.getKey() != null) group.walkKeyPath(tabs.getKey());
                tabs.tree(group);
                names.add(name);
            } catch (Throwable error) {
                BugNotifier.report(tab.name + " / GUI", error);
            }
        }
        if (tabs.getBase() == null && !tabs.get().isEmpty()) addon.registerValueGroup(GlobalManager.INSTANCE, tabs);
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        var current = mc.level == null ? null : mc.player;
        if (player == current) {
            for (int i = live.size() - 1; i >= 0; i--) {
                var group = live.get(i);
                if (group.getBase() == null) {
                    live.remove(i);
                    continue;
                }
                try { group.refresh(); }
                catch (RuntimeException | LinkageError e) { BugNotifier.report(group.getBase().getName() + " / GUI", e); }
            }
            return;
        }
        player = current;
        // Respawns can replace the player without a WorldChangeEvent. Never submit
        // the old page's pressed action switches into a newly built set of widgets.
        if (!live.isEmpty()) ClickGuiRefresh.invalidateCache();
        for (var group : live) {
            if (group.getBase() != null) group.getBase().drop(group);
        }
        live.clear();
        if (player != null) for (var module : List.copyOf(Modules.get().getAll())) attach(module);
    }

    public static void attach(Module module) {
        if (player == null) return;
        for (var group : live) if (group.getBase() == module) return;
        try {
            var root = module.getWidget(GuiThemes.get());
            if (root == null) return;
            String name = "Meteor Widgets";
            var existing = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            for (var v : module.getContainedValues()) existing.add(v.getName());
            for (int i=2; existing.contains(name); i++) name = "Meteor Widgets " + i;
            var group = new Widgets(name, root, actions(module.name));
            group.visibleWhen(() -> !group.get().isEmpty());
            module.tree(group);
            if (module.getKey() != null) group.walkKeyPath(module.getKey());
            live.add(group);
        } catch (Throwable e) {
            BugNotifier.report(module.name + " / GUI", e);
        }
    }

    private static void collect(WWidget widget, List<WWidget> result) {
        // Navigation is already provided by the active LB theme.
        if (!widget.visible || widget instanceof WTopBar) return;
        if (widget instanceof WContainer c && !(widget instanceof WBlockPosEdit || widget instanceof WKeybind
                || widget instanceof WIntEdit || widget instanceof WLongEdit || widget instanceof WDoubleEdit)) {
            for (int i = 0; i < c.cells.size(); i++) collect(c.cells.get(i).widget(), result);
        } else result.add(widget);
    }
    private record Option<T>(T item) implements net.ccbluex.liquidbounce.config.types.list.Tagged {
        public String getTag() { return String.valueOf(item); }
    }

    private static <T> void choice(ValueGroup group,String name,WDropdown<T> choice,
                                   java.util.concurrent.Executor executor) {
        var options = new LinkedHashSet<Option<T>>();
        for (var item : choice.entries()) options.add(new Option<>(item));
        if (options.isEmpty()) return;
        group.enumChoice(name,new Option<>(choice.get()),options).notPersistent().onChanged(option -> {
            choice.set(option.item());
            if (choice.action != null) executor.execute(choice.action);
        });
    }

    // LB skips transient values even on ClickGUI PUT. Only the theme supplies typed controls.
    private static final class Widgets extends ValueGroup {
        private record Snapshot(WWidget widget, Object state) {}
        private record Field(Object setting, Value<?> value) {}
        private final WWidget root;
        private final java.util.concurrent.Executor executor;
        private final ArrayList<WWidget> view = new ArrayList<>();
        private final ArrayList<Snapshot> bound = new ArrayList<>();
        private Map<String, Value<Boolean>> buttons = Map.of();
        private Map<String, Field> fields = Map.of();
        private JsonObject previousEdit;
        private WPressable pending;
        private long armedAt;

        Widgets(String name, WWidget root, java.util.concurrent.Executor executor) {
            super(name);
            this.root = root;
            this.executor = executor;
            doNotIncludeAlways();
            refresh();
        }

        private static Object state(WWidget w) {
            if (w instanceof WButton b) return b.actionLabel();
            if (w instanceof WLabel l) return l.get();
            if (w instanceof WCheckbox box) return box.checked;
            if (w instanceof WFavorite star) return star.checked;
            if (w instanceof WBlockPosEdit pos) return pos.masked() ? "***" : pos.get();
            if (w instanceof WTextBox text) return text.get();
            return null;
        }

        private boolean changed() {
            if (view.size() != bound.size()) return true;
            for (int i = 0; i < view.size(); i++) {
                var w = view.get(i);
                var old = bound.get(i);
                if (w != old.widget || !Objects.equals(old.state, state(w))) return true;
            }
            return false;
        }

        // Add-ons can replace rows in place or change labels and checkboxes in TickEvent.Pre.
        // Inspect the original widget instances, never call getWidget() to poll their state.
        private void refresh() {
            view.clear();
            collect(root, view);
            if (!changed()) return;
            // An add-on can reset a checkbox between two identical, intentional edits.
            previousEdit = null;
            var next = new ValueGroup(getName());
            var nextButtons = new HashMap<String, Value<Boolean>>();
            var nextFields = new HashMap<String, Field>();
            populate(this, next, nextButtons, nextFields);
            if (getBase() != null && getBase().getKey() != null) next.walkKeyPath(getBase().getKey());
            if (pending != null && !view.contains(pending)) pending = null;
            bound.clear();
            for (var w : view) bound.add(new Snapshot(w, state(w)));
            buttons = nextButtons;
            fields = nextFields;
            // The theme reads settings on another thread. Publish a complete list in one operation.
            set(next.get());
        }

        boolean confirm(WPressable button) {
            long now = System.nanoTime();
            if (button == pending && now - armedAt < java.util.concurrent.TimeUnit.SECONDS.toNanos(5)) {
                pending = null;
                return true;
            }
            pending = button;
            armedAt = now;
            return false;
        }

        private void press(Runnable action) {
            if (action == null) return;
            if (!(getBase() instanceof Module)) {
                executor.execute(action);
                return;
            }
            executor.execute(() -> {
                // Incorporate any pending tick changes before counting the rows this press adds or removes.
                refresh();
                int rows = get().size();
                action.run();
                refresh();
                if (get().size() != rows) ClickGuiRefresh.request();
            });
        }

        @Override
        public void prepareDeserialize(JsonObject request) {
            if (AutoConfig.INSTANCE.getLoadingNow() || !request.has("valueType")
                    || !getValueType().name().equals(request.get("valueType").getAsString())) return;
            if (request.equals(previousEdit)) return;
            var before = get();
            var controls = new HashMap<String,Value<?>>();
            for (var value : getContainedValues()) {
                if (!value.isPersistent()) controls.put(value.getName(), value);
            }
            for (var element : request.getAsJsonArray("value")) {
                var entry = element.getAsJsonObject();
                var value = controls.remove(entry.get("name").getAsString());
                if (value != null && entry.has("valueType")
                        && value.getValueType().name().equals(entry.get("valueType").getAsString())) {
                    ConfigSystem.INSTANCE.deserializeValue(value, entry);
                }
            }
            // Module.svelte fetches the settings immediately after the PUT, before the next tick.
            if (getBase() instanceof Module) {
                refresh();
                // A retried PUT must not write a removed row's coordinates into its successor.
                previousEdit = before == get() ? null : request.deepCopy();
            }
        }
    }

    public static ValueGroup group(String title, WWidget root, java.util.concurrent.Executor executor) {
        return new Widgets(title, root, executor);
    }

    private static void populate(Widgets owner, ValueGroup group, Map<String, Value<Boolean>> buttons,
                                 Map<String, Widgets.Field> boundFields) {
        var executor = owner.executor;
        java.util.function.Consumer<Runnable> invoke = action -> { if (action != null) executor.execute(action); };
        var used = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        String label = null;
        for (var w : owner.view) {
            if (w instanceof LiquidTheme.Fields fields) {
                for (var section : fields.settings) for (var setting : section) {
                    if (!fields.filter.isBlank() && !setting.title.toLowerCase(Locale.ROOT)
                            .contains(fields.filter.toLowerCase(Locale.ROOT))) continue;
                    if (!used.add(setting.name)) continue;
                    var old = owner.fields.get(setting.name);
                    if (old != null && old.setting == setting) {
                        group.value(old.value);
                        boundFields.put(setting.name, old);
                    } else {
                        int index = group.get().size();
                        SettingBridge.attach(group, setting, setting.name);
                        if (group.get().size() > index)
                            boundFields.put(setting.name, new Widgets.Field(setting, group.getContainedValues()[index]));
                    }
                }
                continue;
            }
            if (w instanceof WLabel l && l.action == null) { label = l.get(); continue; }
            String base = w instanceof WButton b && b.actionLabel()!=null ? b.actionLabel() :
                    w instanceof WLabel l ? l.get() : label;
            label = null;
            if (base == null || base.isBlank()) base = w instanceof WBlockPosEdit ? "Position" : w instanceof WTextBox ? "Text" :
                    w instanceof WKeybind ? "Keybind" : w instanceof WSlider || w instanceof WIntEdit ||
                    w instanceof WDoubleEdit || w instanceof WLongEdit ? "Value" : w instanceof WCheckbox ? "Toggle" :
                    w instanceof WFavorite ? "Favorite" : w instanceof WPlus ? "Add" :
                    w instanceof WMinus ? "Remove" : w instanceof WDropdown ? "Choice" : "Action";
            boolean confirm = w instanceof WConfirmedButton || w instanceof WConfirmedMinus;
            if (confirm) base += " (toggle twice)";
            String name = base;
            for (int n=2; !used.add(name); n++) name = base+" "+n;
            if (w instanceof WDropdown<?> choice) {
                choice(group,name,choice,executor);
            } else if (w instanceof WKeybind bind) {
                group.bind(name, SettingBridge.liquidBind(bind.get())).notPersistent().onChanged(v -> {
                    bind.set(SettingBridge.meteorBind(v));
                    invoke.accept(bind.action);
                });
            } else if (w instanceof WIntEdit number) {
                group.integer(name, number.get(), number.min, number.max).notPersistent().onChanged(v -> {
                    number.set(v);
                    invoke.accept(number.action);
                    invoke.accept(number.actionOnRelease);
                });
            } else if (w instanceof WLongEdit number) {
                // Preserve all 64 bits when the theme serializes the value through JavaScript.
                group.text(name, Long.toString(number.get())).notPersistent().onChange(raw -> {
                    try {
                        return Long.toString(Math.clamp(Long.parseLong(raw.trim()), number.min, number.max));
                    } catch (NumberFormatException ignored) {
                        return Long.toString(number.get());
                    }
                }).onChanged(v -> {
                    long next = Long.parseLong(v);
                    if (next == number.get()) return;
                    number.set(next);
                    invoke.accept(number.action);
                    invoke.accept(number.actionOnRelease);
                });
            } else if (w instanceof WDoubleEdit number) {
                if (number.noSlider || !Float.isFinite((float) number.min) || !Float.isFinite((float) number.max)) {
                    SettingBridge.decimalText(group, name, number.min, number.max, number::get).onChanged(raw -> {
                        double next = Double.parseDouble(raw);
                        if (Double.compare(next, number.get()) == 0) return;
                        number.set(next);
                        invoke.accept(number.action);
                        invoke.accept(number.actionOnRelease);
                    }).notPersistent();
                } else {
                    group.floating(name, (float) number.get(), (float) number.min, (float) number.max)
                            .notPersistent().onChanged(v -> {
                                number.set(v);
                                invoke.accept(number.action);
                                invoke.accept(number.actionOnRelease);
                            });
                }
            } else if (w instanceof WBlockPosEdit pos) {
                if (pos.masked()) group.text(name, "***").notPersistent().onChange(ignored -> "***");
                else group.vec3i(name, SettingBridge.coordinates(pos.get())).notPersistent().onChanged(v ->
                        invoke.accept(() -> pos.commit(new net.minecraft.core.BlockPos(v.getX(), v.getY(), v.getZ()))));
            } else if (w instanceof WFavorite favorite) {
                group.bool(name, favorite.checked).notPersistent().onChanged(v -> {
                    favorite.checked = v;
                    invoke.accept(favorite.action);
                });
            } else if (w instanceof WCheckbox box) {
                group.bool(name,box.checked).notPersistent().onChanged(v -> {
                    box.checked=v;
                    invoke.accept(box.action);
                });
            } else if (w instanceof WTextBox text) {
                group.text(name,text.get()).notPersistent().onChange(text::validate).onChanged(v -> {
                    if (Objects.equals(v, text.get())) return;
                    text.set(v);
                    invoke.accept(text.action);
                    invoke.accept(text.actionOnUnfocused);
                });
            } else if (w instanceof WSlider slider) {
                group.floating(name,(float)slider.get(),(float)slider.minimum(),(float)slider.maximum())
                        .notPersistent().onChanged(v -> {
                            slider.set(v);
                            invoke.accept(slider.action);
                            invoke.accept(slider.actionOnRelease);
                        });
            } else if (w instanceof WPressable button && button.action != null) {
                // The theme sends the entire panel on every click and retains the last switch value.
                // Treat either edge as a press, so unrelated edits cannot replay the action.
                var previous = owner.buttons.get(name);
                buttons.put(name, group.bool(name, previous != null && previous.get()).notPersistent().onChanged(ignored -> {
                    if (!confirm || owner.confirm(button)) owner.press(button.action);
                }));
            }
        }
    }
}
