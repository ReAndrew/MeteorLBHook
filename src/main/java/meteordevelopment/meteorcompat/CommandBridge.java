package meteordevelopment.meteorcompat;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import net.ccbluex.liquidbounce.features.command.CommandManager;
import net.ccbluex.liquidbounce.features.command.brigadier.ClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.function.Predicate;

/** Keep Brigadier's argument tree, but supply Meteor callbacks with Minecraft's own source. */
final class CommandBridge {
    private final IdentityHashMap<CommandNode<ClientSuggestionProvider>, CommandNode<ClientCommandSource>> mapped =
            new IdentityHashMap<>();

    static LiteralCommandNode<ClientCommandSource> adapt(LiteralCommandNode<ClientSuggestionProvider> root) {
        var manager = CommandManager.INSTANCE;
        String name = root.getLiteral().toLowerCase(Locale.ROOT);
        if (manager.isRootTaken(name)) {
            String base = "meteor-" + name;
            name = base;
            for (int n = 2; manager.isRootTaken(name); n++) name = base + "-" + n;
        }
        return (LiteralCommandNode<ClientCommandSource>) new CommandBridge().adapt(root, name);
    }

    private static ClientSuggestionProvider provider() {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getSuggestionsProvider();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static CommandContext<ClientSuggestionProvider> context(CommandContext<ClientCommandSource> input) {
        // Brigadier only allows copyFor(S) with the same type parameter. Source is replaced here,
        // while parsed arguments and positions are identical in both dispatchers.
        return ((CommandContext) input).copyFor(provider());
    }

    private CommandNode<ClientCommandSource> adapt(CommandNode<ClientSuggestionProvider> node, String name) {
        var existing = mapped.get(node);
        if (existing != null) return existing;
        Command<ClientCommandSource> execute = node.getCommand() == null ? null : ctx -> {
            try { return node.getCommand().run(context(ctx)); }
            catch (RuntimeException | LinkageError error) {
                BugNotifier.report("." + name, error);
                return 0;
            }
        };
        Predicate<ClientCommandSource> requires = ignored -> {
            var source = provider();
            if (source == null) return false;
            try { return node.canUse(source); }
            catch (RuntimeException | LinkageError error) {
                BugNotifier.report("." + name, error);
                return false;
            }
        };
        var target = node.getRedirect();
        var redirect = target == null ? null : adapt(target, target.getName());
        CommandNode<ClientCommandSource> result;
        if (node instanceof LiteralCommandNode<?>)
            result = new LiteralCommandNode<>(name.toLowerCase(Locale.ROOT), execute, requires, redirect, null, node.isFork());
        else if (node instanceof ArgumentCommandNode<ClientSuggestionProvider, ?> arg)
            result = new ArgumentCommandNode<>(name, arg.getType(), execute, requires, redirect, null, node.isFork(),
                    (ctx, builder) -> {
                        if (provider() == null) return Suggestions.empty();
                        try { return arg.listSuggestions(context(ctx), builder); }
                        catch (RuntimeException | LinkageError error) {
                            BugNotifier.report("." + name + " / suggestions", error);
                            return Suggestions.empty();
                        }
                    });
        else if (node instanceof RootCommandNode<?>) result = new RootCommandNode<>();
        else throw new IllegalArgumentException("Unsupported Brigadier node " + node.getClass());
        mapped.put(node, result);
        for (var child : node.getChildren()) result.addChild(adapt(child, child.getName()));
        return result;
    }
}
