package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.BetterTooltips;
import meteordevelopment.meteorclient.systems.modules.render.BreakIndicators;
import meteordevelopment.meteorclient.systems.modules.render.ItemHighlight;
import meteordevelopment.meteorclient.systems.modules.render.NoRender;
import net.ccbluex.liquidbounce.config.types.group.ValueGroup;
import net.ccbluex.liquidbounce.features.addon.LiquidBounceAddon;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleAntiBlind;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

import java.util.Collection;
import java.util.List;

/**
 * The single LiquidBounce add-on that owns the shim. It presents itself to Fabric as
 * {@code meteor-client} so unmodified Meteor add-ons satisfy their dependency.
 */
public final class MeteorCompatAddon extends LiquidBounceAddon {
    private static MeteorCompatAddon instance;

    public MeteorCompatAddon() {
        instance = this;
    }

    @Override
    public void onInitialize() {
        meteordevelopment.meteorclient.utils.misc.MeteorStarscript.init();
        meteordevelopment.meteorclient.utils.world.BlockIterator.init();
        meteordevelopment.meteorclient.utils.render.RenderUtils.init();
        meteordevelopment.meteorclient.gui.GuiThemes.init();
        AddonManager.init();
        try { ChatBridge.install(this); }
        catch (Exception | LinkageError failure) { BugNotifier.lb("BetterChat", failure); }
        try { PresenceBridge.install(this); }
        catch (Exception | LinkageError failure) { BugNotifier.lb("RichPresence", failure); }

        // LB's ItemESP is for dropped entities, and its Peek command has no tooltip settings.
        for (var type : List.of(BetterTooltips.class, ItemHighlight.class)) {
            try { Modules.get().add(Modules.get().get(type)); }
            catch (Exception | LinkageError failure) { BugNotifier.lb(type.getSimpleName(), failure); }
        }

        for (MeteorAddon addon : AddonManager.ADDONS) {
            try {
                addon.onRegisterCategories();
            } catch (Throwable t) {
                BugNotifier.report(addon.name + " / категории", t);
            }
        }

        for (MeteorAddon addon : AddonManager.ADDONS) {
            try {
                MeteorClient.LOG.info("Initializing Meteor addon {}", addon.name);
                addon.onInitialize();
            } catch (Throwable t) {
                BugNotifier.report(addon.name + " / запуск", t);
            }
        }

        try {
            var indicators = Modules.get().get(BreakIndicators.class);
            if (indicators != null && indicators.hasExtension()) Modules.get().add(indicators);
        } catch (Exception | LinkageError failure) { BugNotifier.lb("BreakIndicators", failure); }
        try {
            var render = Modules.get().get(NoRender.class);
            if (render != null) {
                var options = new ValueGroup("Meteor");
                SettingBridge.attach(render, options, java.util.Set.of());
                if (options.getContainedValues().length != 0) registerValueGroup(ModuleAntiBlind.INSTANCE, options);
            }
        } catch (Exception | LinkageError failure) { BugNotifier.lb("AntiBlind", failure); }
        try {
            meteordevelopment.meteorclient.gui.GuiThemes.postInit();
            WidgetBridge.attachTabs(this);
        }
        catch (Exception | LinkageError failure) { BugNotifier.lb("Meteor Tabs", failure); }
        // Commands and tabs can add settings to modules already registered by their add-on.
        for (var module : Modules.get().getAll()) {
            try { SettingBridge.attach(module); }
            catch (Exception | LinkageError failure) { BugNotifier.lb(module.name + " / settings", failure); }
        }
        try { HudBridge.install(this); }
        catch (Exception | LinkageError failure) { BugNotifier.lb("Meteor HUD", failure); }
        try { registerListeners(new EventBridge()); }
        catch (Exception | LinkageError failure) { BugNotifier.lb("EventBridge", failure); }
        meteordevelopment.meteorclient.commands.Commands.add(new MeteorHudCommand());
    }

    @Override
    public void onStopping() {
        Modules.get().stop();
        WindowBridge.close();
        ChatBridge.shutdown();
        meteordevelopment.meteorclient.systems.accounts.AccountCache.closeTextures();
        try { meteordevelopment.meteorclient.pathing.PathManagers.get().stop(); }
        catch (Exception | LinkageError failure) { BugNotifier.lb("AutoWalk", failure); }
        PresenceBridge.shutdown();
    }

    /**
     * Publishes Meteor command nodes on LiquidBounce's dispatcher. Done per node: a name that clashes
     * with a built-in command would otherwise fail the whole batch.
     */
    public static void registerCommandNodes(String command, Collection<? extends LiteralCommandNode<ClientSuggestionProvider>> nodes) {
        if (instance == null) {
            MeteorClient.LOG.error("Cannot register command {}: shim add-on is not constructed", command);
            return;
        }
        for (var node : nodes) {
            try {
                var mapped = CommandBridge.adapt(node);
                instance.registerCommandNodes(List.of(mapped));
                if (!mapped.getLiteral().equalsIgnoreCase(node.getLiteral()))
                    MeteorClient.LOG.info("Command .{} is taken, using .{} for Meteor", node.getLiteral(), mapped.getLiteral());
            } catch (Throwable t) {
                BugNotifier.lb("." + node.getLiteral(), t);
            }
        }
    }

    public static void registerModule(Module module) {
        if (instance == null) {
            MeteorClient.LOG.error("Cannot register module {}: shim add-on is not constructed", module.name);
            return;
        }

        try {
            instance.registerModules(module);
        } catch (Throwable t) {
            BugNotifier.lb(module.name + " / регистрация", t);
        }
    }
}
