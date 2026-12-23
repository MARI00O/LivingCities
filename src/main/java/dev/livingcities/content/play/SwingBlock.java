package dev.livingcities.content.play;

import com.mojang.serialization.MapCodec;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A single item assembles three columns. While swinging, the vehicle draws the two moving sections. */
public final class SwingBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<SwingBlock> CODEC = simpleCodec(SwingBlock::new);
    // 0 saddle, 1 suspension, 2 beam, 3..5 left, 6..8 right, 9..10 animated saddle and suspension.
    public static final IntegerProperty SECTION = IntegerProperty.create("section", 0, 10);
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape FOOT = Shapes.or(POST, Block.box(4, 0, 3, 12, 4, 13));
    private static final VoxelShape BEAM_X = Block.box(0, 10, 6, 16, 15, 10);
    private static final VoxelShape BEAM_Z = Block.box(6, 10, 0, 10, 15, 16);
    private static final VoxelShape SEAT_X = Block.box(0, 7, 3, 16, 11, 13);
    private static final VoxelShape SEAT_Z = Block.box(3, 7, 0, 13, 11, 16);
    private static final VoxelShape LINES_X = Shapes.or(Block.box(0, 0, 7, 2, 16, 9), Block.box(14, 0, 7, 16, 16, 9));
    private static final VoxelShape LINES_Z = Shapes.or(Block.box(7, 0, 0, 9, 16, 2), Block.box(7, 0, 14, 9, 16, 16));

    public SwingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SECTION, 0));
    }

    @Override
    protected MapCodec<SwingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SECTION);
    }

    public static BlockState section(Direction facing, int index) {
        return LCBlocks.PARK_SWING.get().defaultBlockState().setValue(FACING, facing).setValue(SECTION, index);
    }

    public static int column(int i) {
        return i < 3 || i >= 9 ? 0 : i < 6 ? -1 : 1;
    }

    public static BlockPos at(BlockPos base, Direction facing, int i) {
        return base.relative(facing.getClockWise(), column(i)).above(i % 3);
    }

    private static BlockPos base(BlockState state, BlockPos pos) {
        int i = state.getValue(SECTION);
        return pos.relative(state.getValue(FACING).getClockWise(), -column(i)).below(i % 3);
    }

    private static boolean matches(BlockState state, Direction facing, int i) {
        return state.is(LCBlocks.PARK_SWING.get()) && state.getValue(FACING) == facing
                && state.getValue(SECTION) % 9 == i;
    }

    static boolean complete(Level level, BlockPos base, Direction facing) {
        for (int i = 0; i < 9; i++) {
            if (!matches(level.getBlockState(at(base, facing, i)), facing, i)) return false;
        }
        return true;
    }

    static void moving(Level level, BlockPos base, Direction facing, boolean active) {
        for (int i = 0; i <= 1; i++) {
            BlockPos pos = base.above(i);
            if (matches(level.getBlockState(pos), facing, i)) {
                level.setBlock(pos, section(facing, active ? i+9 : i), UPDATE_CLIENTS);
            }
        }
        if (active) level.scheduleTick(base, LCBlocks.PARK_SWING.get(), 40);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SECTION) == 9) RideEntity.checkAnchor(level, pos, state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        int i = state.getValue(SECTION);
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(SECTION, i - column(i)*3);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos();
        for (int i = 0; i < 9; i++) {
            BlockPos p = at(base, facing, i);
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p)
                    || !level.getBlockState(p).isAir()) return null;
            if (i == 3 || i == 6) {
                if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return null;
            }
            if (i >= 2 && !level.isUnobstructed(section(facing, i), p, CollisionContext.empty())) return null;
        }
        return RideEntity.clear(level, base, facing) ? section(facing, 0) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos base, BlockState state, @Nullable LivingEntity owner, ItemStack stack) {
        for (int i = 1; i < 9; i++) {
            Direction facing = state.getValue(FACING);
            level.setBlock(at(base, facing, i), section(facing, i), UPDATE_ALL);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean piston) {
        super.onRemove(state, level, pos, replacement, piston);
        if (level.isClientSide() || replacement.is(this)) return;
        Direction facing = state.getValue(FACING);
        BlockPos origin = base(state, pos);
        // Only the directly broken block drops. Remove the centre first to stop recursive teardown.
        if (!pos.equals(origin)) {
            if (matches(level.getBlockState(origin), facing, 0)) level.removeBlock(origin, false);
            return;
        }
        RideEntity.release(level, origin);
        for (int i = 1; i < 9; i++) {
            BlockPos other = at(origin, facing, i);
            if (matches(level.getBlockState(other), facing, i)) level.removeBlock(other, false);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return RideEntity.board(level, base(state, pos), player, false);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(SECTION) >= 9 ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean x = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        return switch (state.getValue(SECTION)) {
            case 0 -> x ? SEAT_X : SEAT_Z;
            case 1 -> x ? LINES_X : LINES_Z;
            case 2 -> x ? BEAM_X : BEAM_Z;
            case 3, 6 -> FOOT;
            case 4, 7 -> POST;
            case 5, 8 -> Shapes.or(POST, x ? BEAM_X : BEAM_Z);
            default -> Shapes.empty();
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SECTION) % 9 <= 1 ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.livingcities.park_swing").withStyle(ChatFormatting.GRAY));
    }
}
