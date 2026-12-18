package meteordevelopment.meteorcompat;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.DropItemsEvent;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.entity.player.PlayerMoveEvent;
import meteordevelopment.meteorclient.events.entity.player.PlayerTickMovementEvent;
import meteordevelopment.meteorclient.events.entity.player.SendMovementPacketsEvent;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.game.ItemStackTooltipEvent;
import meteordevelopment.meteorclient.events.game.ResolutionChangedEvent;
import meteordevelopment.meteorclient.events.game.ResourcePacksReloadedEvent;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.CollisionShapeEvent;
import meteordevelopment.meteorclient.events.world.ServerConnectBeginEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.EChestMemory;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.orbit.IEventBus;
import net.ccbluex.liquidbounce.event.EventListener;
import net.ccbluex.liquidbounce.event.events.ChatReceiveEvent;
import net.ccbluex.liquidbounce.event.events.GameTickEvent;
import net.ccbluex.liquidbounce.event.events.ItemLoreQueryEvent;
import net.ccbluex.liquidbounce.event.events.KeyboardKeyEvent;
import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent;
import net.ccbluex.liquidbounce.event.events.PacketEvent;
import net.ccbluex.liquidbounce.event.events.PlayerMovementTickEvent;
import net.ccbluex.liquidbounce.event.events.PlayerNetworkMovementTickEvent;
import net.ccbluex.liquidbounce.event.events.ResourceReloadEvent;
import net.ccbluex.liquidbounce.event.events.ScaleFactorChangeEvent;
import net.ccbluex.liquidbounce.event.events.ServerConnectEvent;
import net.ccbluex.liquidbounce.event.events.TransferOrigin;
import net.ccbluex.liquidbounce.event.events.WorldChangeEvent;
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.PacketFlow;

/** Translates LiquidBounce events into the Meteor event bus. */
public final class EventBridge implements EventListener {
    private final IEventBus bus = MeteorClient.EVENT_BUS;
    private final Renderer3D renderer = new Renderer3D(false);
    private final Renderer3D depthRenderer = new Renderer3D(true);

    private static boolean tickStarted;
    private net.minecraft.client.multiplayer.ClientLevel joining;

    public static void endTick() {
        if (!tickStarted) return;
        tickStarted = false;
        MeteorClient.EVENT_BUS.post(new TickEvent.Post());
        if (Utils.canUpdate()) Hud.get().tick();
    }

    private <E extends net.ccbluex.liquidbounce.event.Event> void hook(
            Class<E> type, java.util.function.Consumer<E> handler) {
        on(type, event -> {
            try { handler.accept(event); }
            catch (Exception | LinkageError failure) { BugNotifier.lb(type.getSimpleName(), failure); }
        });
    }

    public EventBridge() {
        hook(GameTickEvent.class, event -> {
            var mc = Minecraft.getInstance();
            if (joining != null && mc.level == joining && mc.player != null) {
                joining = null;
                Modules.get().worldChanged(true);
                bus.post(new GameJoinedEvent());
            }
            if (mc.player != null) BugNotifier.tick();
            tickStarted = true;
            meteordevelopment.meteorclient.utils.player.Rotations.syncFromLB();
            bus.post(new TickEvent.Pre());

            Modules.get().refreshBuiltins();
        });

        hook(GameTickEvent.class, event -> PresenceBridge.tick());
        hook(GameTickEvent.class, event -> ChatBridge.tick());
        hook(GameTickEvent.class, event -> EChestMemory.tick());
        hook(GameTickEvent.class, event -> WidgetBridge.tick());
        hook(GameTickEvent.class, event -> ClickGuiRefresh.tick());
        hook(GameTickEvent.class, event -> WindowBridge.tick());
        hook(GameTickEvent.class, event -> Utils.openPendingScreen());

        hook(PlayerMovementTickEvent.class, event -> bus.post(PlayerTickMovementEvent.get()));
        hook(PlayerNetworkMovementTickEvent.class, event -> {
            switch (event.getState()) {
                case PRE -> bus.post(SendMovementPacketsEvent.Pre.get());
                case POST -> bus.post(SendMovementPacketsEvent.Post.get());
            }
        });

        hook(ServerConnectEvent.class, event -> {
            if (!event.isCancelled()) bus.post(ServerConnectBeginEvent.get(event.getAddress(), event.getServerInfo()));
        });
        hook(ResourceReloadEvent.class, event -> {
            // LB also reports the initial resource load, before Minecraft has finished starting.
            if (Minecraft.getInstance().isGameLoadFinished()) bus.post(ResourcePacksReloadedEvent.get());
        });
        hook(ScaleFactorChangeEvent.class, event -> bus.post(ResolutionChangedEvent.get()));
        hook(ItemLoreQueryEvent.class, event -> bus.post(new ItemStackTooltipEvent(event.getItemStack(), event.getLore())));

        hook(OverlayRenderEvent.class, event -> {
            var graphics = event.getContext();
            Utils.frameTime = Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks() / 20.0;
            Renderer2D.graphics = graphics;
            try {
                bus.post(Render2DEvent.get(graphics, graphics.guiWidth(), graphics.guiHeight(), event.getTickDelta()));
                if (Utils.canUpdate()) Hud.get().render(graphics, Utils.frameTime);
            } finally {
                Renderer2D.graphics = null;
            }
        });

        hook(WorldRenderEvent.class, event -> {
            var mc = Minecraft.getInstance();
            var camera = event.getCamera().position();
            var state = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            RenderUtils.updateScreenCenter(state.projectionMatrix, state.viewRotationMatrix);
            Utils.frameTime = mc.getDeltaTracker().getRealtimeDeltaTicks() / 20.0;
            renderer.setEnvironment(event.getEnvironment());
            depthRenderer.setEnvironment(event.getEnvironment());
            try {
                bus.post(Render3DEvent.get(event.getPoseStack(), renderer, depthRenderer, event.getPartialTicks(),
                        camera.x, camera.y, camera.z));
            } finally {
                // LB closes this render batch and recycles its matrices as soon as the event returns.
                renderer.setEnvironment(null);
                depthRenderer.setEnvironment(null);
            }
        });

        hook(PacketEvent.class, event -> {
            // The integrated server also goes through LB's connection hooks.
            boolean outgoing = event.getOrigin() == TransferOrigin.OUTGOING;
            if (outgoing != (event.getPacket().type().flow() == PacketFlow.SERVERBOUND)) return;
            var connection = Minecraft.getInstance().getConnection();
            if (connection == null) return;

            if (outgoing) {
                if (bus.post(new meteordevelopment.meteorclient.events.packets.PacketEvent.Send(
                        event.getPacket(), connection.getConnection())).isCancelled()) event.cancelEvent();
            } else {
                if (bus.post(new meteordevelopment.meteorclient.events.packets.PacketEvent.Receive(
                        event.getPacket(), connection.getConnection())).isCancelled()) event.cancelEvent();
            }
        });

        hook(WorldChangeEvent.class, event -> {
            // The LB event fires before Minecraft has finished installing the new player.
            joining = event.getWorld();
            if (joining == null) {
                EChestMemory.clear();
                bus.post(new GameLeftEvent());
                Modules.get().worldChanged(false);
                meteordevelopment.meteorclient.pathing.PathManagers.disconnect();
            }
        });

        hook(net.ccbluex.liquidbounce.event.events.ChatSendEvent.class, event -> {
            var sent = bus.post(meteordevelopment.meteorclient.events.game.SendMessageEvent.get(event.getMessage()));
            if (sent.isCancelled()) event.cancelEvent();
            else ChatBridge.changed(event.getMessage(), sent.message);
        });

        hook(ChatReceiveEvent.class, event -> {
            if (bus.post(meteordevelopment.meteorclient.events.game.ReceiveMessageEvent
                        .get(event.getTextData(), null, 0)).isCancelled()) event.cancelEvent();
        });

        hook(net.ccbluex.liquidbounce.event.events.AttackEntityEvent.class, event -> {
            AttackEntityEvent meteor = AttackEntityEvent.get(event.getEntity());
            if (bus.post(meteor).isCancelled()) event.cancelEvent();
        });

        hook(net.ccbluex.liquidbounce.event.events.MouseButtonEvent.class, event -> {
            KeyAction action = KeyAction.get(event.getAction());
            Input.setButtonState(event.getButton(), action != KeyAction.Release);
            var mc = Minecraft.getInstance();
            var mouse = mc.mouseHandler;
            var click = new net.minecraft.client.input.MouseButtonEvent(
                    mouse.getScaledXPos(mc.getWindow()), mouse.getScaledYPos(mc.getWindow()),
                    new net.minecraft.client.input.MouseButtonInfo(event.getButton(), event.getMods()));
            bus.post(meteordevelopment.meteorclient.events.meteor.MouseClickEvent.get(click, action));
        });

        hook(net.ccbluex.liquidbounce.event.events.ChunkLoadEvent.class, event -> {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var chunk = level.getChunkSource().getChunkNow(event.getX(), event.getZ());
            if (chunk != null) bus.post(new meteordevelopment.meteorclient.events.world.ChunkDataEvent(chunk));
        });

        hook(KeyboardKeyEvent.class, event -> {
            KeyAction action = KeyAction.get(event.getAction());
            var keyEvent = new net.minecraft.client.input.KeyEvent(event.getScanCode(), event.getKeyCode(), event.getMods());
            Input.setKeyState(keyEvent.key(), action != KeyAction.Release);
            if (bus.post(KeyInputEvent.get(keyEvent, action)).isCancelled()) return;
            if (action == KeyAction.Press && !Modules.get().isBinding()
                    && Minecraft.getInstance().gui.screen() == null) {
                for (var macro : meteordevelopment.meteorclient.systems.macros.Macros.get()) {
                    try {
                        if (macro.keybind.get().matches(keyEvent)) macro.onAction();
                    } catch (Throwable t) {
                        BugNotifier.report("макросе " + macro.name.get(), t);
                    }
                }
            }
        });

        hook(net.ccbluex.liquidbounce.event.events.PlayerMoveEvent.class, event -> {
            if (!bus.isListening(PlayerMoveEvent.class)) return;
            var movement = new MutableVec3(event.getMovement());
            bus.post(PlayerMoveEvent.get(event.getType(), movement));
            // add-ons may have rewritten the vector through IVec3
            if (movement.x != event.getMovement().x || movement.y != event.getMovement().y || movement.z != event.getMovement().z) {
                event.setMovement(new net.minecraft.world.phys.Vec3(movement.x, movement.y, movement.z));
            }
        });

        hook(net.ccbluex.liquidbounce.event.events.MouseScrollEvent.class, event -> {
            var meteor = bus.post(meteordevelopment.meteorclient.events.meteor.MouseScrollEvent.get(event.getVertical()));
            if (meteor.isCancelled()) event.cancelEvent();
        });

        hook(net.ccbluex.liquidbounce.event.events.ScreenEvent.class, event -> {
            var meteor = bus.post(meteordevelopment.meteorclient.events.game.OpenScreenEvent.get(event.getScreen()));
            if (meteor.isCancelled()) event.cancelEvent();
            else EChestMemory.opened(event.getScreen());
        });

        hook(net.ccbluex.liquidbounce.event.events.BlockChangeEvent.class, event -> {
            var level = Minecraft.getInstance().level;
            var old = level != null ? level.getBlockState(event.getBlockPos()) : event.getNewState();
            bus.post(meteordevelopment.meteorclient.events.world.BlockUpdateEvent
                    .get(event.getBlockPos(), old, event.getNewState()));
        });

        hook(net.ccbluex.liquidbounce.event.events.BlockAttackEvent.class, event -> {
            net.minecraft.core.Direction dir = net.minecraft.core.Direction.UP;
            if (Minecraft.getInstance().hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) dir = hit.getDirection();
            var meteor = bus.post(meteordevelopment.meteorclient.events.entity.player.StartBreakingBlockEvent
                    .get(event.getPos(), dir));
            if (meteor.isCancelled()) event.cancelEvent();
        });

        hook(net.ccbluex.liquidbounce.event.events.BlockShapeEvent.class, event -> {
            var mc = Minecraft.getInstance();
            if (mc.level == null || !mc.isSameThread()) return;
            var collision = bus.post(CollisionShapeEvent.get(event.getState(), event.getPos(), event.getShape()));
            event.setShape(collision.isCancelled() ? net.minecraft.world.phys.shapes.Shapes.empty() : collision.shape);
        });

        hook(net.ccbluex.liquidbounce.event.events.PlayerContainerInputEvent.class, event -> {
            var player = Minecraft.getInstance().player;
            if (player == null || event.isCancelled()) return;
            var menu = player.containerMenu;
            int slot = event.getSlot();
            if (event.getInput() == net.minecraft.world.inventory.ContainerInput.THROW && slot >= 0 && slot < menu.slots.size()) {
                if (bus.post(DropItemsEvent.get(menu.getSlot(slot).getItem())).isCancelled()) event.cancelEvent();
            } else if (slot == net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE
                    && event.getInput() == net.minecraft.world.inventory.ContainerInput.PICKUP) {
                if (bus.post(DropItemsEvent.get(menu.getCarried())).isCancelled()) event.cancelEvent();
            }
        });
    }
}
