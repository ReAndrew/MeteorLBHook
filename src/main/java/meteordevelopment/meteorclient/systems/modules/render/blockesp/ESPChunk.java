package meteordevelopment.meteorclient.systems.modules.render.blockesp;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import meteordevelopment.meteorclient.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import java.util.List;
import java.util.Set;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** In-memory index over the supplied client chunk. Does not request additional chunk data. */
public class ESPChunk {
    private final int x, z;
    public Long2ObjectMap<ESPBlock> blocks = new Long2ObjectOpenHashMap<>();

    public ESPChunk(int x, int z) { this.x = x; this.z = z; }
    public ESPBlock get(int x, int y, int z) { return blocks.get(ESPBlock.getKey(x, y, z)); }
    public void add(BlockPos pos) { add(pos, true); }

    public void add(BlockPos pos, boolean update) {
        var old = blocks.put(ESPBlock.getKey(pos), new ESPBlock(pos.getX(), pos.getY(), pos.getZ()));
        if (old != null) old.loaded = false;
    }
    public void remove(BlockPos pos) {
        var old = blocks.remove(ESPBlock.getKey(pos));
        if (old != null) old.loaded = false;
    }
    public int size() { return blocks.size(); }

    public boolean shouldBeDeleted() {
        if (!Utils.canUpdate()) return true;
        var current = mc.player.chunkPosition();
        int distance = Utils.getRenderDistance() + 1;
        return Math.abs(x - current.x()) > distance || Math.abs(z - current.z()) > distance;
    }

    public static ESPChunk searchChunk(ChunkAccess chunk, List<Block> blocks) {
        var result = new ESPChunk(chunk.getPos().x(), chunk.getPos().z());
        if (blocks.isEmpty() || result.shouldBeDeleted()) return result;
        var selected = Set.copyOf(blocks);
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            var section = chunk.getSection(i);
            if (!section.maybeHas(state -> selected.contains(state.getBlock()))) continue;
            int minY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int dy = 0; dy < 16; dy++) for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
                if (selected.contains(section.getBlockState(dx, dy, dz).getBlock()))
                    result.add(pos.set(chunk.getPos().getMinBlockX() + dx, minY + dy, chunk.getPos().getMinBlockZ() + dz), false);
            }
        }
        return result;
    }
}
