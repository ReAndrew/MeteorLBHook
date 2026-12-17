package test.mcl;

import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.BoatMoveEvent;
import meteordevelopment.meteorclient.events.entity.EntityMoveEvent;
import meteordevelopment.meteorclient.events.entity.player.CanWalkOnFluidEvent;
import meteordevelopment.meteorclient.events.entity.player.JumpVelocityMultiplierEvent;
import meteordevelopment.meteorclient.events.entity.player.PlayerTickMovementEvent;
import meteordevelopment.meteorclient.events.entity.player.SendMovementPacketsEvent;
import meteordevelopment.meteorclient.events.game.ResolutionChangedEvent;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.mixininterface.IVec3;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.event.EventManager;
import net.ccbluex.liquidbounce.event.events.KeyboardKeyEvent;
import net.ccbluex.liquidbounce.event.events.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLKeycode;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe the integrated client's regular ticks and frames, without manufacturing movement. */
final class EventProbe {
    private static final EventProbe INSTANCE = new EventProbe();
    private int movement, before, after, resize, overlays, frames;
    private boolean badOrder, badFrame, timed;
    private final Keybind keyboard = Keybind.fromKey(InputConstants.KEY_F24);
    private final Keybind mouse = Keybind.fromButton(InputConstants.MOUSE_BUTTON_8);
    private int repeats, clicks;

    @EventHandler private void movement(PlayerTickMovementEvent event) { movement++; }
    @EventHandler private void before(SendMovementPacketsEvent.Pre event) {
        badOrder |= before != after;
        before++;
    }
    @EventHandler private void after(SendMovementPacketsEvent.Post event) {
        after++;
        badOrder |= before != after;
    }
    @EventHandler private void resize(ResolutionChangedEvent event) { resize++; }

    @EventHandler private void key(KeyInputEvent event) {
        if (event.key() == InputConstants.KEY_F24 && event.action == KeyAction.Repeat && keyboard.isPressed()) repeats++;
    }

    @EventHandler private void click(MouseClickEvent event) {
        var mc = Minecraft.getInstance();
        if (event.button() == InputConstants.MOUSE_BUTTON_8 && mouse.isPressed() == (event.action == KeyAction.Press)
                && event.click.x() == mc.mouseHandler.getScaledXPos(mc.getWindow())
                && event.click.y() == mc.mouseHandler.getScaledYPos(mc.getWindow())) clicks++;
    }

    private void checkInput() {
        var manager = EventManager.INSTANCE;
        for (int action : new int[]{InputConstants.PRESS, InputConstants.REPEAT, InputConstants.RELEASE}) {
            manager.callEvent(new KeyboardKeyEvent(keyboard.key, SDLKeycode.SDLK_F24, keyboard.key.getValue(), action, 0, null));
            if (action != InputConstants.REPEAT)
                manager.callEvent(new MouseButtonEvent(mouse.key, mouse.key.getValue(), action, 0, null));
        }
        if (repeats != 1 || clicks != 2 || keyboard.isPressed() || mouse.isPressed())
            throw new AssertionError("Input state, repeats=" + repeats + ", clicks=" + clicks);
    }

    @EventHandler private void overlay(Render2DEvent event) {
        overlays++;
        badFrame |= event.screenWidth != event.graphics.guiWidth() || event.screenHeight != event.graphics.guiHeight();
    }

    @EventHandler private void world(Render3DEvent event) {
        var mc = Minecraft.getInstance();
        var pos = mc.gameRenderer.mainCamera().position();
        frames++;
        badFrame |= event.offsetX != pos.x || event.offsetY != pos.y || event.offsetZ != pos.z
                || RenderUtils.center == null || !RenderUtils.center.isFinite()
                || !Double.isFinite(event.frameTime) || event.frameTime < 0;
        timed |= event.frameTime > 0;
    }

    static void start() { MeteorClient.EVENT_BUS.subscribe(INSTANCE); }
    static boolean hasFrames() { return INSTANCE.overlays > 0 && INSTANCE.frames > 0 && INSTANCE.timed; }

    // Exercise the callbacks without mounting a real vehicle or sending its movement/paddle packets.
    private static void callback(Class<?> owner, Object target, String name, String method) throws ReflectiveOperationException {
        for (var handler : owner.getDeclaredMethods()) {
            if (!handler.getName().endsWith(name)) continue;
            handler.setAccessible(true);
            handler.invoke(target, new CallbackInfo(method, false));
            return;
        }
        throw new NoSuchMethodException(name);
    }

    static void check(Minecraft mc) throws ReflectiveOperationException {
        var p = INSTANCE;
        try {
            p.checkInput();
            new Physics().check(mc);
            p.resize = 0;
            mc.resizeGui();
            if (p.resize != 1) throw new AssertionError("GUI resize count " + p.resize);
            if (p.badOrder || p.movement == 0 || p.before == 0 || p.before != p.after)
                throw new AssertionError("Movement events " + p.movement + "/" + p.before + "/" + p.after);
            if (p.badFrame || !p.timed || p.overlays == 0 || p.frames == 0)
                throw new AssertionError("Render events " + p.overlays + "/" + p.frames + ", bad frame=" + p.badFrame);
            int previous = p.before;
            callback(LocalPlayer.class, mc.player, "meteorCompatPassengerPre", "sendChanges");
            callback(LocalPlayer.class, mc.player, "meteorCompatPassengerPost", "sendChanges");
            if (p.badOrder || p.before != previous + 1 || p.after != p.before) throw new AssertionError("passenger phases");
            MeteorClient.LOG.info("MCL TEST passenger movement callbacks passed");
            MeteorClient.LOG.info("MCL TEST resize, movement phases and camera data passed ({}/{} frames)", p.overlays, p.frames);
            MeteorClient.LOG.info("MCL TEST held keys, SDL repeat and scaled mouse input passed");
        } finally {
            MeteorClient.EVENT_BUS.unsubscribe(p);
        }
    }

    /** A separate subscription keeps the overrides confined to these synchronous calls. */
    private static final class Physics {
        private int moves, jumps, fluids, boats;
        private boolean nested;
        private ArmorStand stand;
        private Boat boat;

        @EventHandler private void move(EntityMoveEvent event) {
            if (event.entity == stand) {
                moves++;
                ((IVec3) event.movement).meteor$setY(0.5);
            }
        }

        @EventHandler private void jump(JumpVelocityMultiplierEvent event) {
            jumps++;
            event.multiplier = 1.25F;
        }

        @EventHandler private void fluid(CanWalkOnFluidEvent event) {
            if (++fluids == 1) nested = Minecraft.getInstance().player.canStandOnFluid(event.fluidState);
            event.walkOnFluid = !event.walkOnFluid;
        }

        @EventHandler private void boat(BoatMoveEvent event) {
            if (event.boat == boat) boats++;
        }

        void check(Minecraft mc) throws ReflectiveOperationException {
            var jump = Entity.class.getDeclaredMethod("getBlockJumpFactor");
            jump.setAccessible(true);
            float base = (float) jump.invoke(mc.player);
            var water = Fluids.WATER.defaultFluidState();
            boolean initial = mc.player.canStandOnFluid(water);
            stand = new ArmorStand(mc.level, 0, 100, 0);
            stand.noPhysics = true;
            boat = new Boat(EntityTypes.OAK_BOAT, mc.level, () -> Items.OAK_BOAT);
            MeteorClient.EVENT_BUS.subscribe(this);
            try {
                var delta = new Vec3(1, 0, 0);
                stand.move(MoverType.SELF, delta);
                if (moves != 1 || stand.getY() != 100.5 || delta.y != 0) throw new AssertionError("entity movement");
                jump.invoke(stand);
                stand.canStandOnFluid(water);
                if ((float) jump.invoke(mc.player) != base * 1.25F || jumps != 1) throw new AssertionError("jump factor");
                if (mc.player.canStandOnFluid(water) == initial || nested != initial || fluids != 1)
                    throw new AssertionError("fluid query recursion or scope");

                callback(AbstractBoat.class, boat, "meteorCompatBoatMove", "tick");
                if (boats != 1) throw new AssertionError("boat callback " + boats);
            } finally {
                MeteorClient.EVENT_BUS.unsubscribe(this);
            }
            if ((float) jump.invoke(mc.player) != base || mc.player.canStandOnFluid(water) != initial)
                throw new AssertionError("physics hooks after unsubscribe");
            MeteorClient.LOG.info("MCL TEST local entity movement, jump factor, fluid recursion and boat callback passed");
        }
    }
}
