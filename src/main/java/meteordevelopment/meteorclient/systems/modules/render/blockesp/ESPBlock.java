package meteordevelopment.meteorclient.systems.modules.render.blockesp;

import net.minecraft.core.BlockPos;

/** Coordinates and lifecycle of a block in an add-on's local chunk index. */
public class ESPBlock {
    public final int x, y, z;
    public boolean loaded = true;

    public ESPBlock(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static long getKey(int x, int y, int z) {
        return (long)y << 16 | (long)(z & 15) << 8 | x & 15;
    }
    public static long getKey(BlockPos pos) { return getKey(pos.getX(), pos.getY(), pos.getZ()); }
}
