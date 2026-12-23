package dev.livingcities.content.street;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/**
 * Traffic light head. {@link #FACING} is the side with the lamps. All lights follow the same world-wide cycle
 * derived from the game time: lights facing north or south show green while lights facing east or west show red,
 * then the other way round. The block only ticks when its colour changes.
 */
public class TrafficLightBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TrafficLightBlock> CODEC = simpleCodec(TrafficLightBlock::new);
    public static final EnumProperty<Signal> SIGNAL = EnumProperty.create("signal", Signal.class);
    /** Full cycle length in ticks. */
    public static final int CYCLE = 600;
    private static final int GREEN_TICKS = 260;
    private static final int YELLOW_TICKS = 40;

    private static final VoxelShape SHAPE_Z = Block.box(5, 0, 4, 11, 16, 12);
    private static final VoxelShape SHAPE_X = Block.box(4, 0, 5, 12, 16, 11);

    public enum Signal implements StringRepresentable {
        RED, YELLOW, GREEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public TrafficLightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIGNAL, Signal.RED));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIGNAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Position in the cycle for a light facing the given direction. */
    private static int phase(long gameTime, Direction facing) {
        long shifted = gameTime + (facing.getAxis() == Direction.Axis.X ? CYCLE / 2 : 0);
        return (int) Math.floorMod(shifted, (long) CYCLE);
    }

    public static Signal signalAt(long gameTime, Direction facing) {
        int phase = phase(gameTime, facing);
        return phase < GREEN_TICKS ? Signal.GREEN : phase < GREEN_TICKS + YELLOW_TICKS ? Signal.YELLOW : Signal.RED;
    }

    /** Ticks until the colour of a light facing the given direction changes. */
    public static int ticksUntilChange(long gameTime, Direction facing) {
        int phase = phase(gameTime, facing);
        int next = phase < GREEN_TICKS ? GREEN_TICKS : phase < GREEN_TICKS + YELLOW_TICKS ? GREEN_TICKS + YELLOW_TICKS : CYCLE;
        return Math.max(1, next - phase);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        long time = level.getGameTime();
        Direction facing = state.getValue(FACING);
        Signal signal = signalAt(time, facing);
        if (state.getValue(SIGNAL) != signal) {
            level.setBlock(pos, state.setValue(SIGNAL, signal), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, ticksUntilChange(time, facing));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_Z : SHAPE_X;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
