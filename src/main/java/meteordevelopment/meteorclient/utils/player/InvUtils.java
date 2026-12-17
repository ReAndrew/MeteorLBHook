package meteordevelopment.meteorclient.utils.player;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

public class InvUtils {
    public static int previousSlot = -1;

    private static final FindItemResult NOT_FOUND = new FindItemResult(-1, 0);

    private static Predicate<ItemStack> items(Item... items) {
        return stack -> {
            for (Item item : items) if (stack.is(item)) return true;
            return false;
        };
    }

    // Hand tests

    public static boolean testInMainHand(Predicate<ItemStack> predicate) {
        return MeteorClient.mc.player != null && predicate.test(MeteorClient.mc.player.getMainHandItem());
    }

    public static boolean testInMainHand(Item... items) { return testInMainHand(items(items)); }

    public static boolean testInOffHand(Predicate<ItemStack> predicate) {
        return MeteorClient.mc.player != null && predicate.test(MeteorClient.mc.player.getOffhandItem());
    }

    public static boolean testInOffHand(Item... items) { return testInOffHand(items(items)); }

    public static boolean testInHands(Predicate<ItemStack> predicate) {
        return testInMainHand(predicate) || testInOffHand(predicate);
    }

    public static boolean testInHands(Item... items) { return testInHands(items(items)); }

    public static boolean testInHotbar(Predicate<ItemStack> predicate) {
        if (testInHands(predicate)) return true;
        if (MeteorClient.mc.player == null) return false;
        for (int i = SlotUtils.HOTBAR_START; i <= SlotUtils.HOTBAR_END; i++) {
            if (predicate.test(MeteorClient.mc.player.getInventory().getItem(i))) return true;
        }
        return false;
    }

    public static boolean testInHotbar(Item... items) { return testInHotbar(items(items)); }

    // Finding items

    public static FindItemResult findEmpty() { return find(ItemStack::isEmpty); }

    public static FindItemResult findInHotbar(Item... items) { return findInHotbar(items(items)); }

    public static FindItemResult findInHotbar(Predicate<ItemStack> isGood) {
        if (MeteorClient.mc.player == null) return NOT_FOUND;
        if (testInOffHand(isGood)) {
            return new FindItemResult(SlotUtils.OFFHAND, MeteorClient.mc.player.getOffhandItem().getCount());
        }
        if (testInMainHand(isGood)) {
            return new FindItemResult(MeteorClient.mc.player.getInventory().getSelectedSlot(),
                    MeteorClient.mc.player.getMainHandItem().getCount());
        }
        return find(isGood, SlotUtils.HOTBAR_START, SlotUtils.HOTBAR_END);
    }

    public static FindItemResult find(Item... items) { return find(items(items)); }

    public static FindItemResult find(Predicate<ItemStack> isGood) {
        if (MeteorClient.mc.player == null) return NOT_FOUND;
        return find(isGood, 0, MeteorClient.mc.player.getInventory().getContainerSize());
    }

    public static FindItemResult find(Predicate<ItemStack> isGood, int start, int end) {
        if (MeteorClient.mc.player == null) return NOT_FOUND;
        int slot = -1, count = 0;
        for (int i = start; i <= end; i++) {
            ItemStack stack = MeteorClient.mc.player.getInventory().getItem(i);
            if (isGood.test(stack)) {
                if (slot == -1) slot = i;
                count += stack.getCount();
            }
        }
        return new FindItemResult(slot, count);
    }

    public static FindItemResult findFastestTool(BlockState state) {
        if (MeteorClient.mc.player == null) return NOT_FOUND;
        float best = 1;
        int slot = -1;
        for (int i = 0; i < 9; i++) {
            float speed = MeteorClient.mc.player.getInventory().getItem(i).getDestroySpeed(state);
            if (speed > best) {
                best = speed;
                slot = i;
            }
        }
        return new FindItemResult(slot, 1);
    }

    // Interactions

    public static boolean swap(int slot, boolean swapBack) {
        if (slot == SlotUtils.OFFHAND) return true;
        if (slot < 0 || slot > 8 || MeteorClient.mc.player == null) return false;
        if (swapBack && previousSlot == -1) previousSlot = MeteorClient.mc.player.getInventory().getSelectedSlot();
        else if (!swapBack) previousSlot = -1;

        MeteorClient.mc.player.getInventory().setSelectedSlot(slot);
        MeteorClient.mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
        return true;
    }

    public static boolean swapBack() {
        if (previousSlot == -1) return false;
        boolean result = swap(previousSlot, false);
        previousSlot = -1;
        return result;
    }

    /** Container clicks, sent straight away (LiquidBounce's InventoryManager timing is bypassed). */
    public static class Action {
        private net.minecraft.world.inventory.ContainerInput type;
        private boolean two;
        private int from = -1;
        private int to = -1;
        private int data;

        private Action() {}

        private Action(net.minecraft.world.inventory.ContainerInput type, boolean two, int data) {
            this.type = type;
            this.two = two;
            this.data = data;
        }

        public Action fromId(int id) { from = id; return this; }
        public Action from(int index) { return fromId(SlotUtils.indexToId(index)); }
        public Action fromHotbar(int i) { return from(SlotUtils.HOTBAR_START + i); }
        public Action fromOffhand() { return from(SlotUtils.OFFHAND); }
        public Action fromMain(int i) { return from(SlotUtils.MAIN_START + i); }
        public Action fromArmor(int i) { return from(SlotUtils.ARMOR_START + (3 - i)); }

        public void toId(int id) { to = id; run(); }
        public void to(int index) { toId(SlotUtils.indexToId(index)); }
        public void toHotbar(int i) {
            if (type == net.minecraft.world.inventory.ContainerInput.SWAP) {
                data = i;
                to = from;
                run();
            } else to(SlotUtils.HOTBAR_START + i);
        }
        public void toOffhand() { to(SlotUtils.OFFHAND); }
        public void toMain(int i) { to(SlotUtils.MAIN_START + i); }
        public void toArmor(int i) { to(SlotUtils.ARMOR_START + (3 - i)); }

        public void slotId(int id) { from = to = id; run(); }
        public void slot(int index) { slotId(SlotUtils.indexToId(index)); }
        public void slotHotbar(int i) { slot(SlotUtils.HOTBAR_START + i); }
        public void slotOffhand() { slot(SlotUtils.OFFHAND); }
        public void slotMain(int i) { slot(SlotUtils.MAIN_START + i); }
        public void slotArmor(int i) { slot(SlotUtils.ARMOR_START + (3 - i)); }

        private void run() {
            var player = MeteorClient.mc.player;
            if (player == null || MeteorClient.mc.gameMode == null) return;
            boolean hadEmptyCursor = player.containerMenu.getCarried().isEmpty();

            if (type != null && from != -1 && to != -1) {
                click(from);
                if (two) {
                    click(to);
                    // Return the displaced stack before clearing the PICKUP action.
                    if (hadEmptyCursor && type == net.minecraft.world.inventory.ContainerInput.PICKUP
                            && !player.containerMenu.getCarried().isEmpty()) click(from);
                }
            }
            type = null;
            two = false;
            from = -1;
            to = -1;
            data = 0;
        }

        private void click(int id) {
            var mc = MeteorClient.mc;
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, id, data, type, mc.player);
        }
    }

    public static Action move() { return new Action(net.minecraft.world.inventory.ContainerInput.PICKUP, true, 0); }

    public static Action click() { return new Action(net.minecraft.world.inventory.ContainerInput.PICKUP, false, 0); }

    public static Action quickSwap() { return new Action(net.minecraft.world.inventory.ContainerInput.SWAP, false, 0); }

    public static Action shiftClick() { return new Action(net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, false, 0); }

    public static Action drop() { return new Action(net.minecraft.world.inventory.ContainerInput.THROW, false, 1); }

    public static Action dropOne() { return new Action(net.minecraft.world.inventory.ContainerInput.THROW, false, 0); }

    public static void dropHand() {
        var player = MeteorClient.mc.player;
        if (player != null && !player.containerMenu.getCarried().isEmpty()) {
            MeteorClient.mc.gameMode.handleContainerInput(player.containerMenu.containerId,
                    net.minecraft.world.inventory.AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, 0,
                    net.minecraft.world.inventory.ContainerInput.PICKUP, player);
        }
    }
}
