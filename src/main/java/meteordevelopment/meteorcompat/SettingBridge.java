package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BlockSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.FontFaceSetting;
import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.FontInfo;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.LongSetting;
import meteordevelopment.meteorclient.settings.ModuleListSetting;
import meteordevelopment.meteorclient.settings.PacketListSetting;
import meteordevelopment.meteorclient.settings.ScreenHandlerListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.SoundEventListSetting;
import meteordevelopment.meteorclient.settings.StatusEffectListSetting;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.settings.Vector3dSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.ccbluex.liquidbounce.config.types.Value;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.config.types.ValueType;
import net.ccbluex.liquidbounce.render.engine.type.Color4b;
import net.ccbluex.liquidbounce.utils.input.InputBind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/**
 * Keeps LB values in sync with the Meteor settings edited by commands and widgets.
 */
public final class SettingBridge {
    private SettingBridge() {}

    private static <T> void bind(Setting<T> setting, Value<T> control) {
        bind(setting, control, Function.identity(), Function.identity());
    }

    private static <T, V> void bind(Setting<T> setting, Value<V> control,
                                    Function<T, V> encode, Function<V, T> decode) {
        class Link implements Runnable {
            private boolean publishing;

            @Override public void run() {
                if (publishing) return;
                publishing = true;
                try { control.set(encode.apply(setting.get())); }
                catch (RuntimeException | LinkageError e) { BugNotifier.lb(control.getName(), e); }
                finally { publishing = false; }
            }

            void edit(V value) {
                if (publishing) return;
                try {
                    if (!setting.set(decode.apply(value))) run();
                } catch (RuntimeException | LinkageError e) {
                    BugNotifier.report(setting.name, e);
                    run();
                }
            }
        }
        var link = new Link();
        control.onChanged(link::edit);
        setting.mcl$observe(link);
    }

    private static <T> ArrayList<T> copy(Collection<T> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }

    private static <T, V> LinkedHashSet<V> mapped(Collection<T> values, Function<T, V> convert) {
        var result = new LinkedHashSet<V>();
        if (values != null) for (var value : values) result.add(convert.apply(value));
        return result;
    }

    private static <T> void registry(Setting<List<T>> setting, ValueGroup group, String name, ValueType type, Class<T> item) {
        bind(setting, group.registryMutableList(name, copy(setting.get()), type, item), SettingBridge::copy, ArrayList::new);
    }

    record Option<E extends Enum<?>>(E source) implements net.ccbluex.liquidbounce.config.types.list.Tagged {
        public String getTag() { return source.name(); }
    }

    private record FontOption(FontInfo info) implements net.ccbluex.liquidbounce.config.types.list.Tagged {
        public String getTag() { return info.family() + "-" + info.type().name(); }
    }

    @SuppressWarnings("unchecked")
    static <E extends Enum<?>> Value<Option<E>> enumControl(ValueGroup module, String name, E initial) {
        Set<Option<E>> options = new LinkedHashSet<>();
        for (var value : initial.getDeclaringClass().getEnumConstants()) options.add(new Option<>((E) value));
        return module.enumChoice(name, new Option<>(initial), options);
    }

    private static <E extends Enum<?>> void choices(ValueGroup module, String name, EnumSetting<E> setting) {
        bind(setting, enumControl(module, name, setting.get()), Option::new, Option::source);
    }

    public static void attach(Module module) {
        attach(module, module, Set.of());
    }

    static Vec3i coordinates(BlockPos value) {
        // LB's Vec3i adapter reads the runtime class of the initial value.
        return new Vec3i(value.getX(), value.getY(), value.getZ());
    }

    static void attach(Module module, ValueGroup target, Set<String> excluded) {
        attach(module.settings, module, target, excluded);
    }

    static void attach(Settings settings, ValueGroup target) {
        attach(settings, null, target, Set.of());
    }

    private static void attach(Settings settings, Module module, ValueGroup target, Set<String> excluded) {
        Set<String> usedNames = new HashSet<>();
        Set<String> existing = new HashSet<>();
        for (var value : target.getContainedValues()) existing.add(value.getName());
        // LiquidBounce's ToggleableValueGroup already owns this key.
        usedNames.add("enabled");
        usedNames.add("Enabled");

        for (SettingGroup group : settings) {
            for (Setting<?> setting : group) {
                if (module != null) setting.module = module;

                String name = setting.name;
                if (excluded.contains(name)) continue;
                if (!usedNames.add(name)) {
                    name = group.name.toLowerCase(java.util.Locale.ROOT).replace(' ', '-') + "-" + name;
                    if (!usedNames.add(name)) continue;
                }

                if (existing.contains(name)) continue;
                try {
                    attach(target, setting, name);
                } catch (Throwable t) {
                    BugNotifier.lb(target.getName() + " / " + setting.name, t);
                }
            }
        }
        if (target == module && target.getKey() != null && existing.size() != target.getContainedValues().length)
            target.walkKeyPath(null);
    }

    static InputBind liquidBind(Keybind keys) {
        return liquidBind(keys, InputBind.BindAction.TOGGLE);
    }

    public static InputBind liquidBind(Keybind keys, InputBind.BindAction action) {
        var modifiers = java.util.EnumSet.noneOf(InputBind.Modifier.class);
        for (var mod : keys.getModifiers()) modifiers.add(InputBind.Modifier.valueOf(mod.name()));
        return new InputBind(keys.key, action, modifiers);
    }

    public static Keybind meteorBind(InputBind bind) {
        return Keybind.fromKeys(bind.boundKey(), bind.modifiers().stream()
                .map(m -> Keybind.Modifier.valueOf(m.name())).toList());
    }

    // A LiquidBounce slider needs a finite float range. Text keeps full precision
    // for open-ended settings and for values outside the range of a float.
    static Value<String> decimalText(ValueGroup group, String name, double min, double max, DoubleSupplier current) {
        return group.text(name, Double.toString(current.getAsDouble())).onChange(raw -> {
            try {
                double value = Double.parseDouble(raw.trim());
                if (Double.isFinite(value)) return Double.toString(Math.clamp(value, min, max));
            } catch (NumberFormatException ignored) {}
            return Double.toString(current.getAsDouble());
        });
    }

    @SuppressWarnings("unchecked")
    static <T> void attach(ValueGroup module, Setting<T> setting, String name) {
        if (setting instanceof BoolSetting s) {
            bind(s, module.bool(name, s.get()));
        } else if (setting instanceof IntSetting s) {
            int min = Math.min(s.min, s.max);
            int max = Math.max(s.min, s.max);
            int value = Math.max(min, Math.min(max, s.get()));
            bind(s, module.integer(name, value, min, max));
        } else if (setting instanceof LongSetting s) {
            // Keep all 64 bits when the ClickGUI exchanges JSON with the browser.
            var control = module.text(name, s.get().toString()).onChange(raw -> {
                try { return Long.toString(Math.clamp(Long.parseLong(raw.trim()), s.min, s.max)); }
                catch (NumberFormatException ignored) { return s.get().toString(); }
            });
            bind(s, control, Object::toString, Long::valueOf);
        } else if (setting instanceof DoubleSetting s) {
            float min = (float) Math.min(s.min, s.max);
            float max = (float) Math.max(s.min, s.max);
            if (!Float.isFinite(min) || !Float.isFinite(max)) {
                bind(s, decimalText(module, name, Math.min(s.min, s.max), Math.max(s.min, s.max), s::get),
                        Object::toString, Double::valueOf);
            } else {
                float value = Math.max(min, Math.min(max, (float) (double) s.get()));
                bind(s, module.floating(name, value, min, max), Double::floatValue,
                        v -> Math.clamp(v.doubleValue(), s.min, s.max));
            }
        } else if (setting instanceof StringSetting s) {
            bind(s, module.text(name, s.get()));
        } else if (setting instanceof EnumSetting<?> s) {
            choices(module, name, s);
        } else if (setting instanceof FontFaceSetting s) {
            var fonts = new LinkedHashSet<FontOption>();
            for (var family : Fonts.FONT_FAMILIES) for (var type : FontInfo.Type.values()) {
                if (family.hasType(type)) fonts.add(new FontOption(family.get(type).info));
            }
            var selected = new FontOption(s.get().info);
            if (!fonts.contains(selected)) return;
            bind(s, module.enumChoice(name, selected, fonts), face -> new FontOption(face.info),
                    option -> Fonts.getFamily(option.info().family()).get(option.info().type()));
        } else if (setting instanceof KeybindSetting s) {
            bind(s, module.bind(name, liquidBind(s.get())), SettingBridge::liquidBind, SettingBridge::meteorBind);
        } else if (setting instanceof ColorSetting s) {
            Function<SettingColor, Color4b> color = c -> new Color4b(c.r, c.g, c.b, c.a);
            bind(s, module.color(name, color.apply(s.get())), color, v -> {
                int argb = v.argb();
                return new SettingColor((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF);
            });
        } else if (setting instanceof StringListSetting s) {
            bind(s, module.textList(name, copy(s.get())), SettingBridge::copy, ArrayList::new);
        } else if (setting instanceof BlockPosSetting s) {
            if (s.get() == null) return;
            bind(s, module.vec3i(name, coordinates(s.get())), SettingBridge::coordinates,
                    v -> new BlockPos(v.getX(), v.getY(), v.getZ()));
        } else if (setting instanceof Vector3dSetting s) {
            if (s.get() == null) return;
            Vector3d initial = s.get();
            bind(s, module.vec3d(name, new Vec3(initial.x, initial.y, initial.z)),
                    v -> new Vec3(v.x, v.y, v.z), v -> new Vector3d(v.x(), v.y(), v.z()));
        } else if (setting instanceof ItemSetting s) {
            if (s.get() == null) return;
            bind(s, module.item(name, s.get()));
        } else if (setting instanceof BlockSetting s) {
            if (s.get() == null) return;
            bind(s, module.block(name, s.get()));
        } else if (setting instanceof ItemListSetting s) {
            registry(s, module, name, ValueType.ITEM, Item.class);
        } else if (setting instanceof BlockListSetting s) {
            registry(s, module, name, ValueType.BLOCK, Block.class);
        } else if (setting instanceof StatusEffectListSetting s) {
            registry(s, module, name, ValueType.MOB_EFFECT, MobEffect.class);
        } else if (setting instanceof SoundEventListSetting s) {
            registry(s, module, name, ValueType.SOUND_EVENT, SoundEvent.class);
        } else if (setting instanceof ScreenHandlerListSetting s) {
            registry(s, module, name, ValueType.MENU, (Class<MenuType<?>>) (Class<?>) MenuType.class);
        } else if (setting instanceof EntityTypeListSetting s) {
            Class<EntityType<?>> type = (Class<EntityType<?>>) (Class<?>) EntityType.class;
            bind(s, module.registryList(name, new LinkedHashSet<>(copy(s.get())), ValueType.ENTITY_TYPE, type),
                    LinkedHashSet::new, LinkedHashSet::new);
        } else if (setting instanceof EnchantmentListSetting s) {
            var ids = mapped(s.get(), ResourceKey::identifier);
            bind(s, module.registryList(name, ids, ValueType.ENCHANTMENT, Identifier.class),
                    keys -> mapped(keys, ResourceKey::identifier),
                    values -> mapped(values, id -> ResourceKey.create(Registries.ENCHANTMENT, id)));
        } else if (setting instanceof ModuleListSetting s) {
            var names = mapped(s.get(), Module::mcl$registeredName);
            bind(s, module.registryList(name, names, ValueType.CLIENT_MODULE, String.class),
                    modules -> mapped(modules, Module::mcl$registeredName), values -> {
                        List<Module> modules = new ArrayList<>();
                        for (String n : values) {
                            Module match = Modules.get().get(n);
                            if (match != null) modules.add(match);
                        }
                        return modules;
                    });
        } else if (setting instanceof PacketListSetting s) {
            var ids = mapped(s.get(), PacketType::id);
            bind(s, module.registryList(name, ids, ValueType.C2S_PACKET, Identifier.class),
                    types -> mapped(types, PacketType::id), PacketTypeBridge::resolveAll);
        } else {
            // Nothing else known: kept inside Meteor, not rendered in the ClickGUI.
            return;
        }

        Value<?> value = lastValue(module, name);
        if (value != null) value.literalDescription(() -> setting.description).visibleWhen(setting::isVisible);
    }

    private static Value<?> lastValue(ValueGroup module, String name) {
        for (Value<?> value : module.getContainedValues()) {
            if (value.getName().equals(name)) return value;
        }
        return null;
    }
}
