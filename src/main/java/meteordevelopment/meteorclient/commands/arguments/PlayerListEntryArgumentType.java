package meteordevelopment.meteorclient.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** A player from the tab list, addressed by name. */
public class PlayerListEntryArgumentType implements ArgumentType<PlayerInfo> {
    private static final PlayerListEntryArgumentType INSTANCE = new PlayerListEntryArgumentType();
    private static final DynamicCommandExceptionType NO_SUCH_PLAYER =
            new DynamicCommandExceptionType(name -> Component.literal("Player list entry with name " + name + " doesn't exist."));
    private static final Collection<String> EXAMPLES = List.of("seasnail8169", "MineGame159");

    public static PlayerListEntryArgumentType create() {
        return INSTANCE;
    }

    public static PlayerInfo get(CommandContext<?> context) {
        return context.getArgument("player", PlayerInfo.class);
    }

    private PlayerListEntryArgumentType() {}

    @Override
    public PlayerInfo parse(StringReader reader) throws CommandSyntaxException {
        String argument = reader.readString();
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (PlayerInfo info : connection.getOnlinePlayers()) {
                if (info.getProfile().name().equalsIgnoreCase(argument)) return info;
            }
        }
        throw NO_SUCH_PLAYER.create(argument);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return builder.buildFuture();
        return SharedSuggestionProvider.suggest(
                connection.getOnlinePlayers().stream().map(info -> info.getProfile().name()), builder);
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
