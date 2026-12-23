package dev.livingcities.economy.atm;

import com.mojang.serialization.MapCodec;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.card.DebitCardItem;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * ATM of LC Bank: a two-block-tall kiosk (cabinet with cash dispenser and keypad below, screen and lit sign above).
 * Right-click either half with a Debit Card in the inventory to open the banking screen. An unlinked card is linked
 * to the player automatically on first use. Breaking one half removes the other; only the lower half drops the item.
 */
public class AtmBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AtmBlock> CODEC = simpleCodec(AtmBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final Map<Direction, VoxelShape> LOWER_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> UPPER_SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // Boxes for a north-facing ATM (front at z = 0), matching the block models.
            LOWER_SHAPES.put(facing, Shapes.or(
                    rotated(facing, 0, 0, 0, 16, 1, 16),
                    rotated(facing, .25, 1, 1, 15.75, 14.25, 16),
                    rotated(facing, .25, 14.25, 3.75, 15.75, 16, 16),
                    rotated(facing, .25, 14.25, .875, 1.75, 16, 3.75),
                    rotated(facing, 14.25, 14.25, .875, 15.75, 16, 3.75),
                    rotated(facing, 4.625, 14.25, 1, 11.375, 15.375, 3.75)));
            UPPER_SHAPES.put(facing, Shapes.or(
                    rotated(facing, .25, 0, 2.625, 15.75, 11, 16),
                    rotated(facing, .25, 0, .875, 1.75, 11, 2.625),
                    rotated(facing, 14.25, 0, .875, 15.75, 11, 2.625),
                    rotated(facing, 0, 11, 0, 16, 16, 16)));
        }
    }

    public AtmBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    /** A box given in pixels for a north-facing block, turned to {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER_SHAPES : UPPER_SHAPES).get(state.getValue(FACING));
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    /** The other half must stay: if it disappears, this half goes too. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            boolean partner = neighbor.is(this) && neighbor.getValue(HALF) != half && neighbor.getValue(FACING) == state.getValue(FACING);
            return partner ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** In creative mode breaking the upper half must not drop the item from the lower half. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);
            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, below, Block.getId(lower));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos machine = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (!DebitCardItem.hasOwnCard(serverPlayer)) {
            ItemStack unlinked = DebitCardItem.findCard(serverPlayer, false);
            if (unlinked == null) {
                LCSounds.ATM_PROMPT.play(level, machine, .32F);
                serverPlayer.displayClientMessage(Component.translatable(LCLang.ATM_NEED_CARD).withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            DebitCardItem.link(unlinked, serverPlayer);
            serverPlayer.displayClientMessage(Component.translatable(LCLang.CARD_LINKED).withStyle(ChatFormatting.GREEN), true);
        }
        LCSounds.ATM_READ.play(level, machine, .38F);
        BankService.processDays(serverPlayer, false);
        BankService.sync(serverPlayer);
        serverPlayer.openMenu(new SimpleMenuProvider(
                (containerId, inventory, p) -> new AtmMenu(containerId, inventory, machine),
                Component.translatable(LCLang.ATM_TITLE)), machine);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCLang.ATM_TOOLTIP).withStyle(ChatFormatting.GRAY));
    }
}
