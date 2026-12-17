package meteordevelopment.meteorclient.gui.widgets.input;

import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;

public class WBlockPosEdit extends WHorizontalList {
    public Runnable action;
    public Runnable actionOnRelease;
    private BlockPos value, lastValue;
    private WTextBox textBoxX, textBoxY, textBoxZ;
    // Add-ons shadow these two fields. LB's Locate button needs no screen switch.
    @SuppressWarnings("unused") private Screen previousScreen;
    @SuppressWarnings("unused") private boolean clicking;

    public WBlockPosEdit(BlockPos value) { set(value); }
    public BlockPos get() { return value; }
    public void set(BlockPos value) {
        this.value = value.immutable();
        if (textBoxX == null || textBoxY == null || textBoxZ == null || masked()) return;
        textBoxX.set(Integer.toString(value.getX()));
        textBoxY.set(Integer.toString(value.getY()));
        textBoxZ.set(Integer.toString(value.getZ()));
    }

    @Override public void init() {
        if (theme != null && cells.isEmpty()) addTextBox();
    }

    // Retain Meteor's per-axis editing callbacks for add-ons. ClickGUI shows one native vector.
    private void addTextBox() {
        textBoxX = axis(value.getX(), x -> new BlockPos(x, value.getY(), value.getZ()));
        textBoxY = axis(value.getY(), y -> new BlockPos(value.getX(), y, value.getZ()));
        textBoxZ = axis(value.getZ(), z -> new BlockPos(value.getX(), value.getY(), z));
    }

    private WTextBox axis(int initial, java.util.function.IntFunction<BlockPos> update) {
        var box = add(theme.textBox(Integer.toString(initial),
                (text, c) -> Character.isDigit(c) || (c == '-' && text.isEmpty()))).widget();
        box.actionOnUnfocused = () -> {
            if (masked()) return;
            int coordinate;
            try { coordinate = Integer.parseInt(box.get()); }
            catch (NumberFormatException ignored) { set(value); return; }
            commit(update.apply(coordinate));
        };
        return box;
    }

    public boolean masked() {
        return masked(textBoxX) || masked(textBoxY) || masked(textBoxZ);
    }

    private static boolean masked(WTextBox box) {
        return box != null && "***".equals(box.get());
    }

    public void commit(BlockPos next) {
        lastValue = value;
        set(next);
        newValueCheck();
    }

    private void newValueCheck() {
        if (value.equals(lastValue)) return;
        if (action != null) action.run();
        if (actionOnRelease != null) actionOnRelease.run();
    }
}
