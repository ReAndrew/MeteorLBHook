package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Optional credits requested by an add-on. Show local authors without contacting repositories. */
public final class TitleScreenCredits {
    private static final Set<MeteorAddon> expanded = new HashSet<>();
    private static final Map<MeteorAddon, Component> labels = new IdentityHashMap<>();
    private TitleScreenCredits() {}

    private static void add(MeteorAddon addon) {
        var label = Component.empty().append(Component.literal(addon.name).withColor(addon.color.getPacked() & 0xffffff));
        if (expanded.contains(addon) && addon.authors != null && addon.authors.length > 0)
            label.append(Component.literal(" (" + String.join(", ", addon.authors) + ")"));
        labels.put(addon, label);
    }

    public static void render(GuiGraphicsExtractor graphics) {
        rows(graphics, -1, -1);
    }

    public static boolean onClicked(double x, double y) {
        return rows(null, x, y);
    }

    private static boolean rows(GuiGraphicsExtractor graphics, double x, double y) {
        var mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || mc.gui.screen() == null) return false;
        int right = mc.gui.screen().width - 3;
        int top = 3;
        for (var addon : AddonManager.ADDONS) {
            if (addon.name == null) continue;
            if (!labels.containsKey(addon)) add(addon);
            var text = labels.get(addon);
            int left = right - mc.font.width(text);
            if (graphics != null) graphics.text(mc.font, text, left, top, -1);
            else if (x >= left && x <= right && y >= top && y < top + mc.font.lineHeight) {
                if (!expanded.add(addon)) expanded.remove(addon);
                add(addon);
                return true;
            }
            top += mc.font.lineHeight + 2;
        }
        return false;
    }
}
