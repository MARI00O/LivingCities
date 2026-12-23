package dev.livingcities.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import dev.livingcities.registry.LCSounds;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** Two folding glass panels. The frame stays in place and the leaves fold against the sides. */
public final class ShowerBlock extends FurnitureBlock {
    private final Map<Direction, VoxelShape> closedLower = new EnumMap<>(Direction.class);
    private final Map<Direction, VoxelShape> closedUpper = new EnumMap<>(Direction.class);

    public ShowerBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
        var lower = Shapes.or(type.shape(), Block.box(2, 1, 0, 14, 16, 1.5));
        var upper = Shapes.or(type.upperShape(), Block.box(2, 0, 0, 14, 14.5, 1.5));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            closedLower.put(facing, rotate(lower, facing));
            closedUpper.put(facing, rotate(upper, facing));
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(OPEN)) {
            return super.getShape(state, level, pos, context);
        }
        var shapes = state.getValue(HALF) == DoubleBlockHalf.LOWER ? closedLower : closedUpper;
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockState result = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (result.is(this) && neighborPos.equals(partner(state, pos)) && neighbor.is(this)) {
            return result.setValue(OPEN, neighbor.getValue(OPEN));
        }
        return result;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos bottom = mainPos(state, pos);
        BlockState lower = level.getBlockState(bottom);
        BlockState upper = level.getBlockState(bottom.above());
        if (!lower.is(this) || lower.getValue(HALF) != DoubleBlockHalf.LOWER ||
                !upper.is(this) || upper.getValue(HALF) != DoubleBlockHalf.UPPER ||
                lower.getValue(FACING) != upper.getValue(FACING)) {
            return InteractionResult.PASS;
        }
        boolean opening = !lower.getValue(OPEN);
        if (!opening) {
            var doorway = rotate(Block.box(2, 1, 0, 14, 30.5, 1.5), lower.getValue(FACING)).bounds().move(bottom);
            if (!level.getEntitiesOfClass(LivingEntity.class, doorway, e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
                return InteractionResult.CONSUME;
            }
        }
        // The vertical neighbour update copies the new state to the upper block.
        level.setBlock(bottom, lower.setValue(OPEN, opening), Block.UPDATE_ALL);
        (opening ? LCSounds.SHOWER_SLIDE : LCSounds.SHOWER_STOP).play(level, bottom, 0.43F);
        return InteractionResult.CONSUME;
    }
}
