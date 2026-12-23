package dev.livingcities.furniture;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.property.PropertyProtection;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.shop.ShopBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

public final class GarmentRailBlock extends FurnitureBlock implements EntityBlock {
    public GarmentRailBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isMain(state) ? new RailInventory(pos, state) : new FurniturePartBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RailInventory inv) inv.restore(List.of());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!level.isClientSide && !next.is(this) && isMain(state) && level.getBlockEntity(pos) instanceof RailInventory inv) {
            for (ItemStack item : inv.drain()) {
                if (!item.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    private static int hanger(Direction front, BlockHitResult hit) {
        var offset = hit.getLocation().subtract(hit.getBlockPos().getCenter());
        Direction right = front.getCounterClockWise();
        return offset.x * right.getStepX() + offset.z * right.getStepZ() > 0 ? 1 : 0;
    }

    @Nullable
    private static RailInventory access(Player player, BlockPos foot) {
        if (!(player instanceof ServerPlayer server) || server.isSpectator()) return null;
        var denial = PropertyProtection.denial(server, foot, PropertyProtection.Use.CONTAINER);
        if (denial.isPresent()) {
            server.displayClientMessage(denial.get(), true);
            return null;
        }
        return player.level().getBlockEntity(foot) instanceof RailInventory inv ? inv : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof ArmorItem clothes) || (clothes.getType() != ArmorItem.Type.CHESTPLATE && clothes.getType() != ArmorItem.Type.LEGGINGS)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        BlockPos foot = mainPos(state, pos);
        RailInventory inv = access(player, foot);
        if (inv == null) return ItemInteractionResult.FAIL;
        int target = hanger(state.getValue(FACING), hit);
        if (!inv.get(target).isEmpty()) target = 1 - target;
        if (!inv.get(target).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.livingcities.rack_full"), true);
            return ItemInteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer server && !server.isCreative() && isStoreRack(level, foot)) {
            if (!ShopliftingService.tryReturn(server, stack)) {
                server.displayClientMessage(Component.literal("На стойку магазина можно вернуть только вещь с примерки!").withStyle(ChatFormatting.RED), true);
                return ItemInteractionResult.CONSUME;
            }
            server.displayClientMessage(Component.literal("Вещь возвращена на вешалку.").withStyle(ChatFormatting.GREEN), true);
        }
        inv.put(target, player.isCreative() ? stack.copyWithCount(1) : stack.split(1));
        LCSounds.RAIL_HANG.play(level, foot, .38F);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos foot = mainPos(state, pos);
        RailInventory inv = access(player, foot);
        if (inv == null) return InteractionResult.FAIL;
        int target = hanger(state.getValue(FACING), hit);
        ItemStack taken = inv.get(target);
        if (taken.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.livingcities.rack_empty"), true);
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer server && !server.isCreative() && taken.getItem() instanceof Garment.Clothing clothing && isStoreRack(level, foot)) {
            if (ShopliftingService.isTryingOn(server)) {
                server.displayClientMessage(Component.literal("Сначала верните на вешалку вещь с примерки!").withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            ShopliftingService.startFitting(server, foot, clothing.style);
            server.displayClientMessage(Component.literal("Взято на примерку! Повесьте обратно перед выходом.").withStyle(ChatFormatting.YELLOW), true);
        }
        inv.put(target, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, taken);
        LCSounds.RAIL_TAKE.play(level, foot, .36F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.livingcities.garment_rail").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    static boolean hasWitness(Level level, BlockPos foot, Player player) {
        List<CitizenEntity> citizens = level.getEntitiesOfClass(CitizenEntity.class, new AABB(foot).inflate(12.0));
        for (CitizenEntity citizen : citizens) {
            if (citizen.isAlive() && citizen.hasLineOfSight(player)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isStoreRack(Level level, BlockPos foot) {
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-10, -2, -10), foot.offset(10, 3, 10))) {
            if (level.getBlockEntity(p) instanceof ShopBlockEntity shop && shop.business() == null) {
                return true;
            }
        }
        return false;
    }
}
