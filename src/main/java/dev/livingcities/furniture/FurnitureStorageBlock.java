package dev.livingcities.furniture;

import dev.livingcities.property.PropertyProtection;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.Optional;

/** Furniture with an inventory (wardrobes, fridges, dressers…). The main block holds the items. */
public class FurnitureStorageBlock extends FurnitureBlock implements EntityBlock {
    public FurnitureStorageBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMain(state) ? new FurnitureStorageBlockEntity(pos, state) : new FurniturePartBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos main = mainPos(state, pos);
        if (!main.equals(pos) && player instanceof ServerPlayer serverPlayer) {
            // The upper half has no block entity, so the usual container protection does not see it.
            Optional<Component> denial = PropertyProtection.denial(serverPlayer, main, PropertyProtection.Use.CONTAINER);
            if (denial.isPresent()) {
                player.displayClientMessage(denial.get().copy().withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
        }
        if (level.getBlockEntity(main) instanceof FurnitureStorageBlockEntity storage) {
            player.openMenu(storage);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
