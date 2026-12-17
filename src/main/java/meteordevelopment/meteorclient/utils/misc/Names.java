package meteordevelopment.meteorclient.utils.misc;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;

/** Readable names for registry objects; falls back to the key when no translation exists. */
public class Names {
    private Names() {}

    public static void init() {}

    public static String get(Item item) {
        return item == null ? "" : translate(item.getDescriptionId());
    }

    /** 26.3 Block has no getDescriptionId(); getName() already resolves the translation. */
    public static String get(Block block) {
        return block == null ? "" : block.getName().getString();
    }

    public static String get(EntityType<?> entityType) {
        return entityType == null ? "" : translate(entityType.getDescriptionId());
    }

    public static String get(ItemStack stack) {
        return stack == null ? "" : stack.getHoverName().getString();
    }

    public static String get(MobEffect mobEffect) {
        return mobEffect == null ? "" : translate(mobEffect.getDescriptionId());
    }

    /** 26.3 ParticleType has no name method; build the lang key from the registry id. */
    public static String get(ParticleType<?> particleType) {
        if (particleType == null) return "";
        Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(particleType);
        if (id == null) return particleType.toString();
        return translate("particle." + id.getNamespace() + "." + id.getPath().replace('/', '.'));
    }

    public static String get(ResourceKey<Enchantment> key) {
        if (key == null) return "";
        Identifier id = key.identifier();
        String path = id.getPath().replace('/', '.');
        String langKey = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
            ? "enchantment." + path
            : "enchantment." + id.getNamespace() + "." + path;
        return translate(langKey, path);
    }

    public static String get(Holder<Enchantment> holder) {
        if (holder == null) return "";
        var key = holder.unwrapKey();
        return key.isPresent() ? get(key.get()) : holder.getRegisteredName();
    }

    public static String getSoundName(Identifier id) {
        return id == null ? "" : id.getPath().replace('_', ' ');
    }

    /** I18n.get returns the key itself when untranslated; then fall back to the given default. */
    private static String translate(String key, String fallback) {
        String s = I18n.get(key);
        return s == null || s.equals(key) ? fallback : s;
    }

    private static String translate(String key) {
        return translate(key, key);
    }
}
