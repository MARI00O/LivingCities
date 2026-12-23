package dev.livingcities.furniture;

import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.LIT;

final class HotelEquipment {
    private HotelEquipment() {}

    static boolean handles(String id) {
        return switch (id) {
            case "hotel_desk", "hotel_bell", "hotel_safe", "quiet_sign" -> true;
            default -> false;
        };
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id) {
        if (player.isSpectator() || !level.mayInteract(player, pos)) return;
        switch (id) {
            case "hotel_desk" -> desk(level, pos, player);
            case "hotel_bell" -> {
                if (state.getValue(LIT)) return;
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                level.scheduleTick(pos, state.getBlock(), 12);
                LCSounds.DESK_CHIME.play(level, pos, .46F);
            }
            case "quiet_sign" -> {
                BlockPos door = pos.below(2).relative(state.getValue(FACING).getOpposite());
                if (!(level.getBlockState(door).getBlock() instanceof HotelDoorBlock)
                        || !player.getUUID().equals(HotelStays.get(level).guest(door))) {
                    tell(player, "guest");
                    return;
                }
                boolean quiet = !state.getValue(LIT);
                level.setBlock(pos, state.setValue(LIT, quiet), Block.UPDATE_ALL);
                (quiet ? LCSounds.SWITCH_ON : LCSounds.SWITCH_OFF).play(level, pos, .28F);
                tell(player, quiet ? "quiet" : "ring");
            }
            case "hotel_safe" -> {
                var store = player.getEnderChestInventory();
                player.openMenu(new SimpleMenuProvider((idNumber, inventory, user) ->
                        new ChestMenu(MenuType.GENERIC_9x3, idNumber, inventory, store, 3) {
                            @Override
                            public boolean stillValid(Player guest) {
                                return guest == player && guest.level() == level
                                        && level.getBlockState(pos).is(state.getBlock()) && guest.canInteractWithBlock(pos, 4.0);
                            }

                            @Override
                            public void removed(Player guest) {
                                super.removed(guest);
                                LCSounds.SAFE_SHUT.play(level, pos, .36F);
                            }
                        }, state.getBlock().getName()));
                LCSounds.SAFE_OPEN.play(level, pos, .36F);
            }
        }
    }

    static void tell(ServerPlayer guest, String key) {
        guest.displayClientMessage(Component.translatable("message.livingcities.hotel_" + key), true);
    }

    static boolean quiet(ServerLevel level, BlockPos door, Direction out, boolean reset) {
        BlockPos at = door.above(2).relative(out);
        if (!level.getChunkSource().hasChunk(at.getX() >> 4, at.getZ() >> 4)) return false;
        BlockState sign = level.getBlockState(at);
        if (!(sign.getBlock() instanceof FurnitureBlock piece) || !piece.type().id().equals("quiet_sign")
                || sign.getValue(FACING) != out || !sign.getValue(LIT)) return false;
        if (reset) level.setBlock(at, sign.setValue(LIT, false), Block.UPDATE_ALL);
        return true;
    }

    private static void desk(ServerLevel level, BlockPos desk, ServerPlayer player) {
        HotelStays stays = HotelStays.get(level);
        var component = LCDataComponents.HOTEL_ROOM.get();
        var card = LCItems.HOTEL_CARD.get();
        BlockPos door = stays.room(player.getUUID());
        GlobalPos address = door == null ? null : GlobalPos.of(level.dimension(), door);
        ItemStack held = player.getMainHandItem();
        if (held.is(card) && held.has(component)) {
            var target = held.get(component);
            if (!level.dimension().equals(target.dimension())) {
                tell(player, "other");
                return;
            }
            if (target.equals(address)) {
                if (level.getChunkSource().hasChunk(door.getX() >> 4, door.getZ() >> 4)) {
                    var state = level.getBlockState(door);
                    if (state.getBlock() instanceof HotelDoorBlock) quiet(level, door, state.getValue(FACING), true);
                }
                stays.release(door);
                held.shrink(1);
                tell(player, "out");
            } else if (stays.guest(target.pos()) == null) {
                held.remove(component);
                tell(player, "reset");
            } else {
                tell(player, "other");
                return;
            }
        } else {
            var inv = player.getInventory();
            ItemStack blank = ItemStack.EMPTY;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (!stack.is(card)) continue;
                if (address != null && address.equals(stack.get(component))) {
                    tell(player, "held");
                    return;
                }
                if (!stack.has(component)) blank = stack;
            }
            if (blank.isEmpty()) {
                if (inv.getFreeSlot() < 0) {
                    tell(player, "full");
                    return;
                }
                ItemStack fresh = new ItemStack(card);
                if (address != null) fresh.set(component, address);
                inv.add(fresh);
            } else if (address != null) {
                blank.set(component, address);
            }
            tell(player, address == null ? "card" : "back");
        }
        LCSounds.ENCODE_CARD.play(level, desk, .39F);
    }
}
