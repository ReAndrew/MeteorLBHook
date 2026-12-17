package meteordevelopment.meteorclient.utils.world;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public class BlockUtils {
    public static boolean breaking;

    public enum MobSpawn { Never, Potential, Always }

    private static Minecraft mc() { return MeteorClient.mc; }

    public static void init() {}

    // Placing

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, int rotationPriority) {
        return place(blockPos, findItemResult, true, rotationPriority, true);
    }

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, boolean rotate, int rotationPriority) {
        return place(blockPos, findItemResult, rotate, rotationPriority, true);
    }

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, int rotationPriority, boolean checkEntities) {
        return place(blockPos, findItemResult, true, rotationPriority, true, checkEntities);
    }

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, boolean rotate, int rotationPriority, boolean checkEntities) {
        return place(blockPos, findItemResult, rotate, rotationPriority, true, checkEntities);
    }

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, boolean rotate, int rotationPriority, boolean swingHand, boolean checkEntities) {
        return place(blockPos, findItemResult, rotate, rotationPriority, swingHand, checkEntities, true);
    }

    public static boolean place(BlockPos blockPos, FindItemResult findItemResult, boolean rotate, int rotationPriority, boolean swingHand, boolean checkEntities, boolean swapBack) {
        if (findItemResult.isOffhand()) {
            return place(blockPos, InteractionHand.OFF_HAND, mc().player.getInventory().getSelectedSlot(), rotate, rotationPriority, swingHand, checkEntities, swapBack);
        } else if (findItemResult.isHotbar()) {
            return place(blockPos, InteractionHand.MAIN_HAND, findItemResult.slot(), rotate, rotationPriority, swingHand, checkEntities, swapBack);
        }
        return false;
    }

    public static boolean place(BlockPos blockPos, InteractionHand hand, int slot, boolean rotate, int rotationPriority, boolean swingHand, boolean checkEntities, boolean swapBack) {
        if (slot < 0 || slot > 8) return false;
        ItemStack stack = hand == InteractionHand.OFF_HAND ? mc().player.getOffhandItem() : mc().player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof BlockItem blockItem)) return false;
        if (!canPlaceBlock(blockPos, checkEntities, blockItem.getBlock())) return false;

        Direction side = getPlaceSide(blockPos);
        BlockPos neighbour;
        Direction clicked;
        Vec3 hitPos;
        if (side == null) {
            clicked = Direction.UP;
            neighbour = blockPos;
            hitPos = Vec3.atCenterOf(blockPos);
        } else {
            neighbour = blockPos.relative(side);
            clicked = side.getOpposite();
            hitPos = Vec3.atCenterOf(neighbour).add(clicked.getStepX() * 0.5, clicked.getStepY() * 0.5, clicked.getStepZ() * 0.5);
        }

        BlockHitResult hit = new BlockHitResult(hitPos, clicked, neighbour, false);
        if (rotate) {
            Rotations.rotate(Rotations.getYaw(hitPos), Rotations.getPitch(hitPos), rotationPriority,
                    () -> placeAt(hit, hand, slot, swingHand, swapBack));
        } else {
            placeAt(hit, hand, slot, swingHand, swapBack);
        }
        return true;
    }

    private static void placeAt(BlockHitResult hit, InteractionHand hand, int slot, boolean swing, boolean swapBack) {
        if (hand == InteractionHand.MAIN_HAND) InvUtils.swap(slot, swapBack);
        interact(hit, hand, swing);
        if (hand == InteractionHand.MAIN_HAND && swapBack) InvUtils.swapBack();
    }

    public static InteractionResult interact(BlockHitResult hit, InteractionHand hand, boolean swing) {
        var player = mc().player;
        if (player == null || mc().gameMode == null) return InteractionResult.PASS;
        boolean wasSneaking = player.isShiftKeyDown();
        player.setShiftKeyDown(false);
        try {
            var result = mc().gameMode.useItemOn(player, hand, hit);
            if (result instanceof InteractionResult.Success success
                    && success.swingSource() == InteractionResult.SwingSource.PREDICTED) {
                if (swing) player.swing(hand, player.getItemInHand(hand).getInteractAnimation(), true);
                else player.connection.send(ServerboundPunchPacket.INSTANCE);
            }
            return result;
        } finally {
            player.setShiftKeyDown(wasSneaking);
        }
    }

    public static boolean canPlaceBlock(BlockPos blockPos, boolean checkEntities, Block block) {
        if (blockPos == null) return false;
        if (!mc().level.isInSpawnableBounds(blockPos)) return false;
        if (!mc().level.getBlockState(blockPos).canBeReplaced()) return false;
        return !checkEntities || mc().level.isUnobstructed(block.defaultBlockState(), blockPos, CollisionContext.empty());
    }

    public static boolean canPlace(BlockPos blockPos, boolean checkEntities) {
        return canPlaceBlock(blockPos, checkEntities, Blocks.OBSIDIAN);
    }

    public static boolean canPlace(BlockPos blockPos) { return canPlace(blockPos, true); }

    private static boolean isPlaceSupport(BlockPos neighbour) {
        BlockState state = mc().level.getBlockState(neighbour);
        return !state.isAir() && !isClickable(state.getBlock()) && state.getFluidState().isEmpty();
    }

    public static Direction getPlaceSide(BlockPos blockPos) {
        for (Direction side : Direction.values()) {
            if (isPlaceSupport(blockPos.relative(side))) return side;
        }
        return null;
    }

    public static Direction getClosestPlaceSide(BlockPos blockPos) {
        return getClosestPlaceSide(blockPos, mc().player.getEyePosition());
    }

    public static Direction getClosestPlaceSide(BlockPos blockPos, Vec3 pos) {
        Direction best = null;
        double bestDist = Double.MAX_VALUE;
        for (Direction side : Direction.values()) {
            BlockPos neighbour = blockPos.relative(side);
            if (!isPlaceSupport(neighbour)) continue;
            double d = Vec3.atCenterOf(neighbour).distanceToSqr(pos);
            if (d < bestDist) {
                bestDist = d;
                best = side;
            }
        }
        return best;
    }

    // Breaking

    public static boolean breakBlock(BlockPos blockPos, boolean swing) {
        var mc = mc();
        BlockState state = mc.level.getBlockState(blockPos);
        if (!canBreak(blockPos, state)) return false;

        Direction direction = getDirection(blockPos);
        breaking = true;
        boolean ok = mc.gameMode.isDestroying() ? mc.gameMode.continueDestroyBlock(blockPos, direction)
                : mc.gameMode.startDestroyBlock(blockPos, direction);
        breaking = false;
        if (ok && swing) mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), true);
        return ok;
    }

    public static boolean canBreak(BlockPos blockPos, BlockState state) {
        if (mc().player.isCreative()) return true;
        return state.getDestroySpeed(mc().level, blockPos) >= 0;
    }

    public static boolean canBreak(BlockPos blockPos) { return canBreak(blockPos, mc().level.getBlockState(blockPos)); }

    public static boolean canInstaBreak(BlockPos blockPos, float breakSpeed) {
        return mc().player.isCreative() || calcBlockBreakingDelta2(blockPos, breakSpeed) >= 1;
    }

    public static boolean canInstaBreak(BlockPos blockPos) {
        BlockState state = mc().level.getBlockState(blockPos);
        return canInstaBreak(blockPos, mc().player.getDestroySpeed(state));
    }

    public static float calcBlockBreakingDelta2(BlockPos pos, float breakSpeed) {
        BlockState state = mc().level.getBlockState(pos);
        float hardness = state.getDestroySpeed(mc().level, pos);
        if (hardness == -1) return 0;
        return breakSpeed / hardness / (mc().player.hasCorrectToolForDrops(state) ? 30 : 100);
    }

    public static double getBreakDelta(int slot, BlockState state) {
        float hardness = state.getDestroySpeed(mc().level, BlockPos.ZERO);
        if (hardness == -1) return 0;
        ItemStack stack = mc().player.getInventory().getItem(slot);
        return stack.getDestroySpeed(state) / hardness / (stack.isCorrectToolForDrops(state) ? 30 : 100);
    }

    // Queries

    public static boolean isClickable(Block block) {
        return block instanceof ChestBlock || block instanceof EnderChestBlock || block instanceof ShulkerBoxBlock
                || block instanceof CraftingTableBlock || block instanceof AnvilBlock || block instanceof BedBlock
                || block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock
                || block instanceof ButtonBlock || block instanceof LeverBlock || block instanceof BarrelBlock
                || block instanceof AbstractFurnaceBlock || block instanceof HopperBlock || block instanceof DispenserBlock
                || block instanceof NoteBlock || block instanceof EnchantingTableBlock || block instanceof BeaconBlock;
    }

    /** Simplified: light-level based spawn rules are not ported. */
    public static MobSpawn isValidMobSpawn(BlockPos blockPos, BlockState blockState, int spawnLightLimit) {
        return MobSpawn.Never;
    }

    public static boolean isValidSpawnBlock(BlockState state) { return state.canOcclude(); }

    public static Direction getDirection(BlockPos blockPos) {
        Vec3 eye = mc().player.getEyePosition();
        Vec3 c = Vec3.atCenterOf(blockPos);
        return Direction.getApproximateNearest(eye.x - c.x, eye.y - c.y, eye.z - c.z);
    }

    public static boolean isExposed(BlockPos blockPos) {
        for (Direction side : Direction.values()) {
            BlockState state = mc().level.getBlockState(blockPos.relative(side));
            if (state.isAir() || !state.canOcclude()) return true;
        }
        return false;
    }

    public static BlockPos.MutableBlockPos mutateAround(BlockPos.MutableBlockPos mutable, BlockPos origin, int offsetX, int offsetY, int offsetZ) {
        return mutable.set(origin.getX() + offsetX, origin.getY() + offsetY, origin.getZ() + offsetZ);
    }
}
