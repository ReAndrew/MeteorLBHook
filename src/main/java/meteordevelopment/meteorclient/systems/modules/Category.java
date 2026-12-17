package meteordevelopment.meteorclient.systems.modules;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/** Meteor's module category. Mirrored to a LiquidBounce {@code ModuleCategory} on first use. */
public class Category {
    public final String name;
    public final Supplier<ItemStack> icon;
    private final int nameHash;

    public Category(String name, Supplier<ItemStack> icon) {
        this.name = name;
        this.icon = icon;
        this.nameHash = name.hashCode();
    }

    /** Older Meteor releases take the icon stack directly. */
    public Category(String name, ItemStack icon) {
        this(name, () -> icon);
    }

    public Category(String name) {
        this(name, () -> new ItemStack(Items.GRASS_BLOCK));
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Category other)) return false;
        return nameHash == other.nameHash && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return nameHash;
    }
}
