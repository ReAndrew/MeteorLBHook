package meteordevelopment.meteorclient.systems.macros;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** A chat macro: sends its messages when triggered. Keybind triggering is not wired. */
public class Macro implements ISerializable<Macro> {
    public final Settings settings = new Settings();

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public Setting<String> name = sgGeneral.add(new StringSetting.Builder()
            .name("name").description("The name of the macro.").build());

    public Setting<List<String>> messages = sgGeneral.add(new StringListSetting.Builder()
            .name("messages").description("The messages for the macro to send.").defaultValue(new ArrayList<>()).build());

    public Setting<Keybind> keybind = sgGeneral.add(new KeybindSetting.Builder()
            .name("keybind").description("The bind to run the macro.").defaultValue(Keybind.none()).build());

    public Macro() {}

    public Macro(Tag tag) {
        if (tag instanceof CompoundTag c) fromTag(c);
    }

    public boolean onAction(boolean isKey, int value, int modifiers) {
        return onAction();
    }

    public boolean onAction() {
        for (String m : messages.get()) ChatUtils.sendPlayerMsg(m);
        return true;
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("settings", settings.toTag());
        return tag;
    }

    @Override
    public Macro fromTag(CompoundTag tag) {
        tag.getCompound("settings").ifPresent(settings::fromTag);
        return this;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof Macro m && java.util.Objects.equals(name.get(), m.name.get());
    }

    @Override
    public int hashCode() { return java.util.Objects.hashCode(name.get()); }
}
