package dev.livingcities.furniture;

import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Empty block entity of the second block of storage furniture and of both furniture bed blocks. Blocks of these
 * classes are entity blocks for every state, so each state needs a block entity; without one, chunks that were
 * generated with furniture log a warning for every such block when they load.
 */
public final class FurniturePartBlockEntity extends BlockEntity {
    public FurniturePartBlockEntity(BlockPos pos, BlockState state) {
        super(LCBlockEntities.FURNITURE_PART.get(), pos, state);
    }
}
