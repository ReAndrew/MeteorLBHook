package meteordevelopment.meteorclient.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorcompat.MeteorCompatAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * Meteor's command registry. Each command is also published as nodes on LiquidBounce's own
 * dispatcher, so the player types it exactly like a built-in LiquidBounce command.
 */
public class Commands {
    public static final List<Command> COMMANDS = new ArrayList<>();
    public static CommandDispatcher<ClientSuggestionProvider> DISPATCHER = new CommandDispatcher<>();

    public static void init() {}

    public static void add(Command command) {
        COMMANDS.removeIf(c -> c.getName().equals(command.getName()));
        COMMANDS.add(command);

        CommandDispatcher<ClientSuggestionProvider> scratch = new CommandDispatcher<>();
        command.registerTo(scratch);
        List<LiteralCommandNode<ClientSuggestionProvider>> nodes = new ArrayList<>();
        for (CommandNode<ClientSuggestionProvider> node : scratch.getRoot().getChildren()) {
            if (node instanceof LiteralCommandNode<ClientSuggestionProvider> literal) {
                nodes.add(literal);
                DISPATCHER.getRoot().addChild(literal);
            }
        }
        MeteorCompatAddon.registerCommandNodes(command.getName(), nodes);
    }

    public static void dispatch(String message) throws CommandSyntaxException {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        DISPATCHER.execute(message, mc.getConnection().getSuggestionsProvider());
    }

    public static Command get(String name) {
        for (Command command : COMMANDS) {
            if (command.getName().equals(name)) return command;
        }
        return null;
    }

    @SuppressWarnings("unused")
    private static void onJoin(GameJoinedEvent event) {
        MeteorClient.LOG.debug("Commands: joined, {} command(s) registered", COMMANDS.size());
    }
}
