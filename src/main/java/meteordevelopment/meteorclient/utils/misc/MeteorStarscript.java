package meteordevelopment.meteorclient.utils.misc;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.world.TickRate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.meteordev.starscript.Script;
import org.meteordev.starscript.Section;
import org.meteordev.starscript.Starscript;
import org.meteordev.starscript.StandardLib;
import org.meteordev.starscript.compiler.Compiler;
import org.meteordev.starscript.compiler.Parser;
import org.meteordev.starscript.utils.Error;
import org.meteordev.starscript.utils.StarscriptError;
import org.meteordev.starscript.value.Value;
import org.meteordev.starscript.value.ValueMap;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/** Meteor's Starscript instance with a reduced set of variables (player, position, fps, time, meteor). */
public class MeteorStarscript {
    public static Starscript ss = new Starscript();
    private static boolean ready;

    private static Minecraft mc() { return MeteorClient.mc; }

    public static void init() {
        if (ready) return;
        ready = true;
        StandardLib.init(ss);

        ss.set("mc_version", net.minecraft.SharedConstants.getCurrentVersion().name());
        ss.set("fps", () -> Value.number(mc().getFps()));
        ss.set("time", () -> Value.string(LocalTime.now().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))));

        ss.set("player", new ValueMap()
                .set("health", () -> Value.number(mc().player != null ? mc().player.getHealth() : 0))
                .set("pos", new ValueMap()
                        .set("x", () -> Value.number(mc().player != null ? mc().player.getX() : 0))
                        .set("y", () -> Value.number(mc().player != null ? mc().player.getY() : 0))
                        .set("z", () -> Value.number(mc().player != null ? mc().player.getZ() : 0))));

        ss.set("server", new ValueMap().set("tps", () -> Value.number(TickRate.INSTANCE.getTickRate())));

        ss.set("meteor", new ValueMap()
                .set("name", MeteorClient.NAME)
                .set("modules", () -> Value.number(Modules.get().getAll().size()))
                .set("active_modules", () -> Value.number(Modules.get().getActive().size())));
    }

    public static Script compile(String source) {
        Parser.Result result = Parser.parse(source);
        if (result.hasErrors()) {
            for (Error error : result.errors) printChatError(error);
            return null;
        }
        return Compiler.compile(result);
    }

    public static Section runSection(Script script, StringBuilder sb) {
        try {
            return ss.run(script, sb);
        } catch (StarscriptError error) {
            printChatError(error);
            return null;
        }
    }

    public static Section runSection(Script script) { return runSection(script, new StringBuilder()); }

    public static String run(Script script, StringBuilder sb) {
        Section section = runSection(script, sb);
        return section != null ? section.toString() : null;
    }

    public static String run(Script script) { return run(script, new StringBuilder()); }

    public static void printChatError(int i, Error error) {
        ChatUtils.error("Starscript: %d '%c': %s", error.character, error.ch, error.message);
    }

    public static void printChatError(Error error) { printChatError(0, error); }

    public static void printChatError(StarscriptError error) { ChatUtils.error("Starscript: %s", error.getMessage()); }

    public static Identifier popIdentifier(Starscript ss, String errorMessage) {
        String s = ss.popString(errorMessage);
        Identifier id = Identifier.tryParse(s);
        if (id == null) ss.error(errorMessage);
        return id;
    }

    public static Value wrap(ItemStack itemStack) {
        return Value.map(new ValueMap()
                .set("name", itemStack.getHoverName().getString())
                .set("count", itemStack.getCount()));
    }

    public static Value wrap(BlockPos blockPos, BlockState blockState) {
        return Value.map(new ValueMap()
                .set("name", blockState.getBlock().getName().getString())
                .set("x", blockPos.getX()).set("y", blockPos.getY()).set("z", blockPos.getZ()));
    }

    public static Value wrap(Entity entity) {
        return Value.map(new ValueMap()
                .set("name", entity.getName().getString())
                .set("x", entity.getX()).set("y", entity.getY()).set("z", entity.getZ()));
    }

    public static Value wrap(HorizontalDirection direction) { return Value.string(direction.toString()); }

    public static Value wrap(MobEffectInstance effect) {
        return Value.map(new ValueMap()
                .set("duration", effect.getDuration())
                .set("level", effect.getAmplifier() + 1));
    }
}
