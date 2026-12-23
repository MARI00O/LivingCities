package dev.livingcities.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.HALF;

/** A two-block rail. Ends are named as seen from the aisle looking at the clothes. */
public final class ClothesRack {
    private ClothesRack() {}

    public enum Section implements StringRepresentable {
        SINGLE, LEFT, MIDDLE, RIGHT, COMPACT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Section mirrored() {
            return this == LEFT ? RIGHT : this == RIGHT ? LEFT : this;
        }
    }

    public static final EnumProperty<Section> SECTION = EnumProperty.create("section", Section.class);

    /** Allow an extension by clicking either half of an end post, even from the side. */
    public static final class RailItem extends BlockItem {
        public RailItem(Block block) {
            super(block, new Properties());
        }

        @Override
        public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
            BlockState clicked = support(context, getBlock());
            if (clicked == null || clicked.getValue(HALF) == DoubleBlockHalf.LOWER) return context;
            BlockPos foot = context.getClickedPos().below();
            BlockPlaceContext next = BlockPlaceContext.at(context, foot, context.getClickedFace());
            return next.getClickedPos().equals(foot) && next.canPlace() ? next : null;
        }
    }

    private static BlockState support(BlockPlaceContext context, Block rack) {
        Direction side = context.getClickedFace();
        if (!side.getAxis().isHorizontal() || context.isSecondaryUseActive()) return null;
        BlockState other = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));
        return other.is(rack) && !compact(other) && side.getAxis() != other.getValue(FACING).getAxis() ? other : null;
    }

    static Direction facing(BlockPlaceContext context, Block rack, Direction fallback) {
        BlockState other = support(context, rack);
        return other == null ? fallback : other.getValue(FACING);
    }

    static boolean compact(BlockState state) {
        return state.hasProperty(SECTION) && state.getValue(SECTION) == Section.COMPACT;
    }

    public static Section section(boolean left, boolean right) {
        return left ? (right ? Section.MIDDLE : Section.RIGHT) : (right ? Section.LEFT : Section.SINGLE);
    }

    private static boolean joins(BlockState other, BlockState state) {
        return other.is(state.getBlock()) && !compact(other)
                && other.getValue(FACING) == state.getValue(FACING) && other.getValue(HALF) == state.getValue(HALF);
    }

    public static BlockState joined(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(SECTION) || compact(state)) return state;
        Direction front = state.getValue(FACING);
        boolean left = joins(level.getBlockState(pos.relative(front.getClockWise())), state);
        boolean right = joins(level.getBlockState(pos.relative(front.getCounterClockWise())), state);
        return state.setValue(SECTION, section(left, right));
    }

    // R39 and earlier saved only the facing. Defer changes until after the chunk load callback.
    static void onLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        List<BlockPos> old = new ArrayList<>();
        chunk.findBlocks(s -> s.hasProperty(SECTION) && s.getValue(HALF) == DoubleBlockHalf.LOWER, (p, state) -> {
            BlockState above = chunk.getBlockState(p.above());
            if ((compact(state) ? above.isAir() : !isTop(state, above))
                    || !chunk.getBlockEntities().containsKey(p)
                    || (!compact(state) && !chunk.getBlockEntities().containsKey(p.above()))) old.add(p.immutable());
        });
        if (old.isEmpty()) return;
        var server = level.getServer();
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (level.getChunkSource().getChunkNow(chunk.getPos().x, chunk.getPos().z) != chunk) return;
            for (BlockPos p : old) {
                upgrade(level, p);
                BlockState state = chunk.getBlockState(p);
                if (!state.hasProperty(SECTION) || state.getValue(HALF) != DoubleBlockHalf.LOWER) continue;
                // R40 stored only block states. Load pending NBT before creating missing block entities.
                if (chunk.getBlockEntity(p, LevelChunk.EntityCreationType.IMMEDIATE) instanceof RailInventory rack) {
                    rack.stockOnce(level);
                }
                if (isTop(state, chunk.getBlockState(p.above()))) {
                    chunk.getBlockEntity(p.above(), LevelChunk.EntityCreationType.IMMEDIATE);
                }
            }
        }));
    }

    private static boolean isTop(BlockState base, BlockState above) {
        return above.is(base.getBlock()) && above.getValue(HALF) == DoubleBlockHalf.UPPER
                && above.getValue(FACING) == base.getValue(FACING);
    }

    static void upgrade(ServerLevel level, BlockPos pos) {
        BlockState base = level.getBlockState(pos);
        if (!base.hasProperty(SECTION) || base.getValue(HALF) != DoubleBlockHalf.LOWER) return;
        BlockPos top = pos.above();
        BlockState above = level.getBlockState(top);
        if (isTop(base, above)) return;
        if (level.isOutsideBuildHeight(top) || !above.isAir()) {
            // Keep the original one-block rack beneath shelves or low ceilings.
            level.setBlock(pos, base.setValue(SECTION, Section.COMPACT), Block.UPDATE_ALL);
            return;
        }
        BlockState lower = joined(level, pos, base.setValue(SECTION, Section.SINGLE));
        level.setBlock(pos, lower, Block.UPDATE_ALL);
        level.setBlock(top, lower.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }
}

