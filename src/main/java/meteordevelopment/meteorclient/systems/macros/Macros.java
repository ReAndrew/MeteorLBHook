package meteordevelopment.meteorclient.systems.macros;

import meteordevelopment.meteorclient.systems.System;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Macros extends System<Macros> implements Iterable<Macro> {
    private static Macros instance;
    private final List<Macro> macros = new ArrayList<>();

    public Macros() { super("macros"); }

    public static Macros get() {
        if (instance == null) instance = new Macros();
        return instance;
    }

    public void add(Macro macro) { if (!macros.contains(macro)) macros.add(macro); }

    public Macro get(String name) {
        for (Macro m : macros) if (m.name.get().equalsIgnoreCase(name)) return m;
        return null;
    }

    public List<Macro> getAll() { return macros; }

    public void remove(Macro macro) { macros.remove(macro); }

    public boolean isEmpty() { return macros.isEmpty(); }

    @Override
    public Iterator<Macro> iterator() { return macros.iterator(); }

    @Override
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Macro m : macros) list.add(m.toTag());
        tag.put("macros", list);
        return tag;
    }

    @Override
    public Macros fromTag(CompoundTag tag) {
        macros.clear();
        tag.getList("macros").ifPresent(l -> l.forEach(t -> macros.add(new Macro(t))));
        return this;
    }
}
