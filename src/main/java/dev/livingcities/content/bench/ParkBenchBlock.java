package dev.livingcities.content.bench;

import com.mojang.serialization.MapCodec;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A park bench. {@link #FACING} is the direction someone sitting on it looks to (towards the player who placed it).
 * Players sit down with an empty-handed right click; citizens find benches through their point of interest type.
 */
public class ParkBenchBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ParkBenchBlock> CODEC = simpleCodec(ParkBenchBlock::new);

    /** Shapes for a bench facing north: seat, backrest at the south side, two legs. */
    private static final VoxelShape NORTH_SHAPE = Shapes.or(
            Block.box(0, 6, 2, 16, 8, 13),
            Block.box(0, 8, 12, 16, 16, 14),
            Block.box(1, 0, 3, 3, 6, 13),
            Block.box(13, 0, 3, 15, 6, 13));
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            SHAPES.put(direction, rotate(NORTH_SHAPE, direction));
        }
    }

    public ParkBenchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Rotates a north-facing shape clockwise around the block centre. */
    private static VoxelShape rotate(VoxelShape shape, Direction to) {
        int turns = to.get2DDataValue() - Direction.NORTH.get2DDataValue();
        turns = Math.floorMod(turns, 4);
        VoxelShape result = shape;
        for (int i = 0; i < turns; i++) {
            VoxelShape[] rotated = {Shapes.empty()};
            result.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    rotated[0] = Shapes.or(rotated[0], Shapes.box(1.0D - maxZ, minY, minX, 1.0D - minZ, maxY, maxX)));
            result = rotated[0];
        }
        return result;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCLang.PARK_BENCH_TOOLTIP).withStyle(ChatFormatting.GRAY));
    }

    /** Mobs and the path finder see the shape raised to fence height (see {@link dev.livingcities.util.MobBlocking}). */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return dev.livingcities.util.MobBlocking.collision(super.getCollisionShape(state, level, pos, context), context);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return super.getCollisionShape(state, level, pos, CollisionContext.empty());
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isPassenger() || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        return SeatEntity.sit(level, pos, player) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }
}
