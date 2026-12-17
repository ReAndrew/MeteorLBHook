package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import net.minecraft.nbt.CompoundTag;

/** A direct add-on request for one module opens its existing settings in an LB panel. */
public class ModuleScreen extends WindowScreen {
    private final Module module;

    public ModuleScreen(GuiTheme theme, Module module) {
        super(theme, module.title);
        this.module = module;
    }

    @Override public void initWidgets() {
        if (!module.settings.groups.isEmpty()) {
            add(theme.settings(module.settings)).expandX();
            add(theme.button("Copy settings")).widget().action = this::toClipboard;
            add(theme.button("Paste settings")).widget().action = this::fromClipboard;
        }
        if (minecraft != null && minecraft.level != null) {
            var widget = module.getWidget(theme);
            if (widget != null) add(widget).expandX();
        }
    }

    @Override public boolean toClipboard() {
        var tag = new CompoundTag();
        tag.putString("name", module.name);
        var settings = module.settings.toTag();
        if (!settings.isEmpty()) tag.put("settings", settings);
        return NbtUtils.toClipboard(tag);
    }

    @Override public boolean fromClipboard() {
        var tag = NbtUtils.fromClipboard();
        if (tag == null || !module.name.equals(tag.getStringOr("name", ""))) return false;
        if (tag.contains("settings") && tag.getCompound("settings").isEmpty()) return false;
        module.settings.fromTag(tag.getCompoundOrEmpty("settings"));
        return true;
    }
}
