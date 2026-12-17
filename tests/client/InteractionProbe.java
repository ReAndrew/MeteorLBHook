package test.mcl;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.DropItemsEvent;
import meteordevelopment.meteorclient.events.entity.player.*;
import meteordevelopment.meteorclient.events.render.GetFovEvent;
import meteordevelopment.meteorclient.events.world.CollisionShapeEvent;
import meteordevelopment.meteorcompat.mixin.MinecraftInteraction;
import meteordevelopment.orbit.EventHandler;
import net.ccbluex.liquidbounce.event.EventManager;
import net.ccbluex.liquidbounce.event.events.BlockShapeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** All actions are cancelled synchronously in the disposable singleplayer world. */
final class InteractionProbe {
    private int blocks, entities, items, breaks, drops, fovs, targets;
    private BlockHitResult hit;

    @EventHandler private void block(InteractBlockEvent e) {
        if (e.result == hit) blocks++;
        e.cancel();
    }
    @EventHandler private void entity(InteractEntityEvent e) { entities++; e.cancel(); }
    @EventHandler private void item(InteractItemEvent e) { items++; e.toReturn = InteractionResult.FAIL; }
    @EventHandler private void breaking(BreakBlockEvent e) { breaks++; e.cancel(); }
    @EventHandler private void drop(DropItemsEvent e) { drops++; e.cancel(); }
    @EventHandler private void fov(GetFovEvent e) { fovs++; e.fov = 73.125F; }
    @EventHandler private void shape(CollisionShapeEvent e) { e.cancel(); }
    @EventHandler private void target(ItemUseCrosshairTargetEvent e) {
        if (e.target == hit) targets++;
        e.target = null;
    }

    static void check(Minecraft mc) throws ReflectiveOperationException {
        var probe = new InteractionProbe();
        MeteorClient.EVENT_BUS.subscribe(probe);
        try {
            probe.run(mc);
            MeteorClient.LOG.info("MCL TEST interactions, drop cancellation, block shape and FOV passed");
        } finally {
            MeteorClient.EVENT_BUS.unsubscribe(probe);
        }
    }

    private void run(Minecraft mc) throws ReflectiveOperationException {
        var mode = mc.gameMode;
        var player = mc.player;
        var hand = InteractionHand.MAIN_HAND;
        var pos = player.blockPosition().below();
        var original = mc.level.getBlockState(pos);
        var stack = new ItemStack(Items.APPLE);
        var entity = new ItemEntity(mc.level, pos.getX(), pos.getY(), pos.getZ(), stack);
        hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        if (mode.useItemOn(player, hand, hit) != InteractionResult.FAIL || blocks != 1) throw new AssertionError("block");
        if (mode.interact(player, entity, new EntityHitResult(entity), hand) != InteractionResult.FAIL || entities != 1)
            throw new AssertionError("entity");
        if (mode.useItem(player, hand) != InteractionResult.FAIL || items != 1) throw new AssertionError("item");
        var previousHit = mc.hitResult;
        try {
            mc.hitResult = hit;
            ((MinecraftInteraction) mc).meteorCompatUse();
            if (targets == 0 || blocks != 1 || mc.hitResult != hit) throw new AssertionError("item target override");
        } finally {
            mc.hitResult = previousHit;
        }
        if (mode.destroyBlock(pos) || breaks != 1 || mc.level.getBlockState(pos) != original)
            throw new AssertionError("break");
        mode.dropItem(player, false);
        mode.handleCreativeModeItemDrop(stack);
        int menu = player.containerMenu.containerId;
        mode.handleContainerInput(menu, 0, 0, ContainerInput.THROW, player);
        mode.handleContainerInput(menu, AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0, ContainerInput.PICKUP, player);
        if (drops != 4) throw new AssertionError("drop count " + drops);
        var collision = new BlockShapeEvent(original, pos, Shapes.block());
        EventManager.INSTANCE.callEvent(collision);
        if (!collision.getShape().isEmpty()) throw new AssertionError("cancel collision");
        var camera = mc.gameRenderer.mainCamera();
        var calculate = camera.getClass().getDeclaredMethod("calculateFov", float.class);
        calculate.setAccessible(true);
        if ((float) calculate.invoke(camera, 0F) != 73.125F || fovs != 1) throw new AssertionError("FOV");
    }
}
