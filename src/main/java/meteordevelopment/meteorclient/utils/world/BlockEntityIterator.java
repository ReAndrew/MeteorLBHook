package meteordevelopment.meteorclient.utils.world;

import meteordevelopment.meteorclient.utils.Utils;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Iterator;

public class BlockEntityIterator implements Iterator<BlockEntity> {
    private final Iterator<BlockEntity> it = Utils.blockEntities().iterator();

    @Override public boolean hasNext() { return it.hasNext(); }

    @Override public BlockEntity next() { return it.next(); }
}
