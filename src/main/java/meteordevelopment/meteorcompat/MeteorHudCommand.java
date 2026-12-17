package meteordevelopment.meteorcompat;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

/** There is no Meteor HUD editor in the shim: this command shows and hides registered Meteor HUD elements. */
public class MeteorHudCommand extends Command {
    public MeteorHudCommand() {
        super("meteorhud", "Shows or hides Meteor HUD elements registered by add-ons.");
    }

    @Override
    public void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder) {
        builder.then(literal("list").executes(ctx -> {
            Hud hud = Hud.get();
            ChatUtils.info("Meteor HUD elements: " + String.join(", ", hud.infos.keySet()));
            return SINGLE_SUCCESS;
        }));
        builder.then(literal("add").then(argument("name", StringArgumentType.word())
                .suggests((ctx, b) -> {
                    Hud.get().infos.keySet().forEach(b::suggest);
                    return b.buildFuture();
                })
                .executes(ctx -> {
                    var info = Hud.get().find(StringArgumentType.getString(ctx, "name"));
                    if (info == null) ChatUtils.error("No such HUD element.");
                    else {
                        Hud.get().add(info);
                        ChatUtils.info("Added " + info.name + ".");
                    }
                    return SINGLE_SUCCESS;
                })));
        builder.then(literal("remove").then(argument("name", StringArgumentType.word())
                .executes(ctx -> {
                    var info = Hud.get().find(StringArgumentType.getString(ctx, "name"));
                    if (info == null || !Hud.get().remove(info)) ChatUtils.error("That HUD element is not shown.");
                    else ChatUtils.info("Removed " + info.name + ".");
                    return SINGLE_SUCCESS;
                })));
    }
}
