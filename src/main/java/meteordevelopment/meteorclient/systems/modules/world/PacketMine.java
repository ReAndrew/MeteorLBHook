package meteordevelopment.meteorclient.systems.modules.world;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.world.packetmine.ModulePacketMine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/** Read-only progress for overlays. No block actions or packets are emitted. */
public class PacketMine extends Module {
    public List<MyBlock> blocks = List.of();
    public PacketMine() { super(StandIns.CATEGORY, "packet-mine", "LiquidBounce PacketMine"); }

    @Override public void refreshProxy() {
        var progress = isActive() ? ModulePacketMine.INSTANCE.breakingProgress() : null;
        if (progress == null || mc.level == null) {
            blocks = List.of();
            return;
        }
        var block = new MyBlock();
        block.blockPos = progress.pos().immutable();
        block.blockState = mc.level.getBlockState(block.blockPos);
        block.mining = true;
        block.progress = progress.value();
        blocks = List.of(block);
    }

    public class MyBlock {
        public BlockPos blockPos;
        public BlockState blockState;
        public boolean mining;
        private double progress;
        public double progress() { return progress; }
    }
}
