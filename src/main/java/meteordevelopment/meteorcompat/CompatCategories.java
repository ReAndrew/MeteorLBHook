package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.systems.modules.Category;
import net.ccbluex.liquidbounce.features.module.ModuleCategories;
import net.ccbluex.liquidbounce.features.module.ModuleCategory;

/** Meteor category name to LiquidBounce category object. */
public final class CompatCategories {
    private CompatCategories() {}

    public static synchronized ModuleCategory get(Category category) {
        ModuleCategory existing = ModuleCategories.byName(category.name);
        if (existing != null) return existing;

        try {
            return ModuleCategories.register(new ModuleCategory(category.name));
        } catch (Throwable t) {
            ModuleCategory raced = ModuleCategories.byName(category.name);
            if (raced != null) return raced;
            throw t;
        }
    }
}
