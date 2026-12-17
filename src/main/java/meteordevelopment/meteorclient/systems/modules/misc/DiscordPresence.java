package meteordevelopment.meteorclient.systems.modules.misc;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import meteordevelopment.discordipc.DiscordIPC;
import meteordevelopment.discordipc.RichPresence;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.MeteorStarscript;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup;
import org.meteordev.starscript.Script;

import java.util.ArrayList;
import java.util.List;

/** A Meteor mixin target and message producer. LiquidBounce owns the RPC session. */
public class DiscordPresence extends Module {
    public enum SelectMode { Random, Sequential }
    public static final Object2ObjectLinkedOpenHashMap<String, String> customStates =
            new Object2ObjectLinkedOpenHashMap<>();

    private final Line details = new Line(settings.createGroup("Line 1"), 1, 200);
    private final Line state = new Line(settings.createGroup("Line 2"), 2, 60);
    private ToggleableValueGroup controls;
    private RichPresence rpc;
    private boolean inWorld;

    public DiscordPresence() {
        super(Categories.Misc, "discord-presence", "Custom text for LiquidBounce Rich Presence.");
        runInMainMenu = true;
    }

    public void bindControls(ToggleableValueGroup group) { controls = group; }
    @Override public boolean getEnabled() { return controls != null && controls.getEnabled(); }
    @Override public void setEnabled(boolean enabled) {
        if (controls != null) controls.setEnabled(enabled);
    }

    public static void registerCustomState(String packageName, String status) {
        customStates.put(packageName, status);
    }

    public static void unregisterCustomState(String packageName) { customStates.remove(packageName); }

    @Override
    public void onActivate() {
        // Keep Meteor's call sites for add-on mixins. DiscordIPC never opens a socket.
        DiscordIPC.start(835240968533049424L, null);
        rpc = new RichPresence();
        rpc.setLargeImage("meteor_client", "Meteor");
        details.reset();
        state.reset();
        inWorld = false;
    }

    @Override
    public void onDeactivate() {
        DiscordIPC.stop();
        rpc = null;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        // Numby and other mixins target the in-world and menu invocations by ordinal.
        if (Utils.canUpdate()) {
            if (!inWorld) {
                details.reset();
                state.reset();
            }
            boolean first = details.advance();
            boolean second = state.advance();
            if (!first && !second) return;
            rpc.clearText();
            if (details.current != null) rpc.setDetails(details.current);
            if (state.current != null) {
                // Numby's redirect consumes setState even when its own override is off.
                var numby = settings.get("numby-details", Boolean.class);
                if (numby != null && !numby.get()) setPlainState(state.current);
                else rpc.setState(state.current);
            }
            inWorld = true;
        } else {
            rpc.clearText();
            rpc.setDetails(null);
            rpc.setState(screenState());
            inWorld = false;
        }
        DiscordIPC.setActivity(rpc);
    }

    private void setPlainState(String text) { rpc.setState(text); }

    private String screenState() {
        if (mc == null || mc.gui == null || mc.gui.screen() == null) return null;
        String name = mc.gui.screen().getClass().getName();
        for (var entry : customStates.object2ObjectEntrySet())
            if (name.startsWith(entry.getKey())) return entry.getValue();
        return null;
    }

    /** An empty line leaves the corresponding LiquidBounce value untouched. */
    private static final class Line {
        private final Setting<List<String>> messages;
        private final Setting<Integer> delay;
        private final Setting<SelectMode> mode;
        private final List<Script> compiled = new ArrayList<>();
        private List<String> previous;
        private String current;
        private int index, remaining;

        Line(SettingGroup group, int number, int ticks) {
            String prefix = "line-" + number + "-";
            messages = group.add(new StringListSetting.Builder().name(prefix + "messages")
                    .description("Starscript lines. Leave empty to use LiquidBounce text.")
                    .defaultValue(new ArrayList<String>()).build());
            delay = group.add(new IntSetting.Builder().name(prefix + "update-delay")
                    .description("Ticks between messages.").range(10, 1200).sliderRange(10, 200)
                    .defaultValue(ticks).build());
            mode = group.add(new EnumSetting.Builder<SelectMode>().name(prefix + "select-mode")
                    .description("Message order.").defaultValue(SelectMode.Sequential).build());
        }

        void reset() { previous = null; }

        boolean advance() {
            var input = messages.get();
            if (!input.equals(previous)) {
                previous = List.copyOf(input);
                compiled.clear();
                for (var message : previous) {
                    var script = MeteorStarscript.compile(message);
                    if (script != null) compiled.add(script);
                }
                index = remaining = 0;
                current = null;
            }
            if (remaining > 0) { remaining--; return false; }
            remaining = delay.get() - 1;
            if (!compiled.isEmpty()) {
                int i = mode.get() == SelectMode.Random ? Utils.random(0, compiled.size()) : index;
                index = (i + 1) % compiled.size();
                current = MeteorStarscript.run(compiled.get(i));
            }
            return true;
        }
    }
}
