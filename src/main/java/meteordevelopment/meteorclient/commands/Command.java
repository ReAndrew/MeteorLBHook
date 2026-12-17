package meteordevelopment.meteorclient.commands;

import meteordevelopment.meteorcompat.BugNotifier;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;

import java.util.List;

/** Base class of Meteor chat commands. {@link Commands#add} hands them to LiquidBounce's dispatcher. */
public abstract class Command {
    protected static CommandBuildContext REGISTRY_ACCESS;
    protected static final int SINGLE_SUCCESS = com.mojang.brigadier.Command.SINGLE_SUCCESS;
    protected static final Minecraft mc = Minecraft.getInstance();

    static {
        try {
            HolderLookup.Provider lookup = VanillaRegistries.createWorldLookup();
            REGISTRY_ACCESS = CommandBuildContext.simple(lookup, FeatureFlags.VANILLA_SET);
        } catch (Throwable t) {
            BugNotifier.report("реестре команд", t);
        }
    }

    private final String name;
    private final String title;
    private final String description;
    private final List<String> aliases;

    public Command(String name, String description, String... aliases) {
        this.name = name;
        this.title = Utils.nameToTitle(name);
        this.description = description;
        this.aliases = List.of(aliases);
    }

    protected static <T> RequiredArgumentBuilder<ClientSuggestionProvider, T> argument(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }

    protected static LiteralArgumentBuilder<ClientSuggestionProvider> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    public final void registerTo(CommandDispatcher<ClientSuggestionProvider> dispatcher) {
        register(dispatcher, name);
        for (String alias : aliases) register(dispatcher, alias);
    }

    public void register(CommandDispatcher<ClientSuggestionProvider> dispatcher, String name) {
        LiteralArgumentBuilder<ClientSuggestionProvider> builder = LiteralArgumentBuilder.literal(name);
        build(builder);
        dispatcher.register(builder);
    }

    public abstract void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder);

    public String getName() { return name; }

    public String getDescription() { return description; }

    public List<String> getAliases() { return aliases; }

    @Override
    public String toString() { return "." + name; }

    public String toString(String... args) {
        StringBuilder base = new StringBuilder(toString());
        for (String arg : args) base.append(' ').append(arg);
        return base.toString();
    }

    public void info(Component message) { ChatUtils.sendMsg(message); }

    public void info(String message, Object... args) { ChatUtils.info(message, args); }

    public void warning(String message, Object... args) { ChatUtils.warning(message, args); }

    public void error(String message, Object... args) { ChatUtils.error(message, args); }
}
