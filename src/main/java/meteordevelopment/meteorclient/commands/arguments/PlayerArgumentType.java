package meteordevelopment.meteorclient.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** A player currently loaded in the client's world, addressed by name. */
public class PlayerArgumentType implements ArgumentType<Player> {
    private static final PlayerArgumentType INSTANCE = new PlayerArgumentType();
    private static final DynamicCommandExceptionType NO_SUCH_PLAYER =
            new DynamicCommandExceptionType(name -> Component.literal("Player with name " + name + " doesn't exist."));
    private static final Collection<String> EXAMPLES = List.of("seasnail8169", "MineGame159");

    public static PlayerArgumentType create() {
        return INSTANCE;
    }

    public static Player get(CommandContext<?> context) {
        return context.getArgument("player", Player.class);
    }

    private PlayerArgumentType() {}

    @Override
    public Player parse(StringReader reader) throws CommandSyntaxException {
        String argument = reader.readString();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (Player player : mc.level.players()) {
                if (player.getName().getString().equalsIgnoreCase(argument)) return player;
            }
        }
        throw NO_SUCH_PLAYER.create(argument);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return builder.buildFuture();
        return SharedSuggestionProvider.suggest(
                mc.level.players().stream().map(player -> player.getName().getString()), builder);
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
