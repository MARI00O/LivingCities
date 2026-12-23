package dev.livingcities.shop;

import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Shop Counter: a self-service shop whose assortment comes from a datapack shop definition. */
public class ShopCounterBlock extends BaseEntityBlock {
    public static final MapCodec<ShopCounterBlock> CODEC = simpleCodec(ShopCounterBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public ShopCounterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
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
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShopBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof ShopBlockEntity shop) {
            if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
                if (!dev.livingcities.business.BusinessService.openFromCounter(serverPlayer, pos, shop.shopId())) {
                    steal(serverPlayer, (ServerLevel) level, pos, shop);
                }
            } else {
                shop.open(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Sneak + right-click with an empty hand grabs one lot from the counter: theft if a citizen sees it. */
    private static void steal(ServerPlayer player, ServerLevel level, BlockPos pos, ShopBlockEntity shop) {
        ItemStack loot = shop.steal(level.getRandom());
        if (loot.isEmpty()) {
            player.displayClientMessage(Component.translatable(LCLang.SHOP_NOTHING_TO_STEAL).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!player.getInventory().add(loot)) {
            player.drop(loot, false);
        }
        GlobalPos here = GlobalPos.of(level.dimension(), pos);
        CitizenEntity keeper = CitizenManager.shopkeeperOf(level.getServer(), here)
                .filter(record -> CitizenManager.isOnDuty(level.getServer(), record, here))
                .flatMap(record -> CitizenManager.entity(level.getServer(), record.id()))
                .orElse(null);
        if (!CrimeService.onTheft(player, pos, keeper)) {
            player.displayClientMessage(Component.translatable(LCLang.SHOP_STOLEN_UNSEEN).withStyle(ChatFormatting.DARK_GRAY), true);
        }
    }
}
