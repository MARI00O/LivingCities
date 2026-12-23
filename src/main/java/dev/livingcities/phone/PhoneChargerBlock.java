package dev.livingcities.phone;

import com.mojang.serialization.MapCodec;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import dev.livingcities.registry.LCSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A desk charging dock for smartphones (Stage 11). Right-click with a phone to put it on the charger, right-click with
 * an empty hand to take it back (Shift + right-click only shows the charge). {@link #PHONE} shows which model lies on it.
 */
public class PhoneChargerBlock extends BaseEntityBlock {
    public static final MapCodec<PhoneChargerBlock> CODEC = simpleCodec(PhoneChargerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 0 = empty, otherwise {@link PhoneTier#chargerState()}. */
    public static final IntegerProperty PHONE = IntegerProperty.create("phone", 0, PhoneTier.values().length);

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 3, 13);

    public PhoneChargerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PHONE, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PHONE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhoneChargerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, LCBlockEntities.PHONE_CHARGER.get(), PhoneChargerBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof SmartphoneItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof PhoneChargerBlockEntity charger) || !charger.phone().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            charger.insert(stack.split(1));
            LCSounds.DEVICE_PLUG.play(level, pos, 0.37F);
            player.displayClientMessage(Component.translatable(LCPhoneLang.CHARGER_PLACED,
                    SmartphoneItem.state(charger.phone()).percent()).withStyle(ChatFormatting.GREEN), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PhoneChargerBlockEntity charger)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (charger.phone().isEmpty()) {
            player.displayClientMessage(Component.translatable(LCPhoneLang.CHARGER_EMPTY), true);
            return InteractionResult.CONSUME;
        }
        int percent = SmartphoneItem.state(charger.phone()).percent();
        if (player.isShiftKeyDown()) {
            player.displayClientMessage(Component.translatable(LCPhoneLang.CHARGER_STATUS, percent), true);
            return InteractionResult.CONSUME;
        }
        ItemStack phone = charger.take();
        if (!player.getInventory().add(phone)) {
            player.drop(phone, false);
        }
        LCSounds.DEVICE_UNPLUG.play(level, pos, 0.33F);
        player.displayClientMessage(Component.translatable(LCPhoneLang.CHARGER_TAKEN, percent), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PhoneChargerBlockEntity charger
                && !charger.phone().isEmpty()) {
            Block.popResource(level, pos, charger.take());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCPhoneLang.CHARGER_TOOLTIP).withStyle(ChatFormatting.GRAY));
    }
}
