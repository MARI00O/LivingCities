package dev.livingcities.furniture;

import dev.livingcities.property.PropertyProtection;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** A single manual batch. No polling, moving item entities or inventories in the rollers. */
final class DepotEquipment {
    private DepotEquipment() {}

    static boolean pulse(String id) {
        return id.equals("roller_line") || id.equals("dock_beacon");
    }

    static boolean handles(String id) {
        return pulse(id) || id.equals("pallet_jack");
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id) {
        if (player.isSpectator() || !level.mayInteract(player, pos)) return;
        if (id.equals("pallet_jack")) {
            BlockPos base = FurnitureBlock.mainPos(state, pos);
            var main = level.getBlockState(base);
            if (!main.is(state.getBlock()) || !FurnitureBlock.isMain(main)
                    || !level.getBlockState(base.above()).equals(FurnitureBlock.partnerState(main))
                    || !level.mayInteract(player, base) || !level.mayInteract(player, base.above())) return;
            var next = main.cycle(LIT);
            level.setBlock(base.above(), FurnitureBlock.partnerState(next), Block.UPDATE_ALL);
            level.setBlock(base, next, Block.UPDATE_ALL);
            (next.getValue(LIT) ? LCSounds.JACK_RAISE : LCSounds.JACK_LOWER).play(level, base, .47F);
            return;
        }
        if (state.getValue(LIT)) return;
        if (id.equals("dock_beacon")) {
            light(level, pos, state);
            LCSounds.DOCK_CALL.play(level, pos, .36F);
            return;
        }

        // Clockwise from the panel normal is the operator's left.
        var front = state.getValue(FACING);
        BlockPos left = pos.relative(front.getClockWise());
        BlockPos right = pos.relative(front.getCounterClockWise());
        var input = bin(level, left, "inbound_bin", player);
        var output = bin(level, right, "dispatch_bin", player);
        if (input == null || output == null) {
            reject(level, pos, player, "layout");
            return;
        }
        var sample = player.getMainHandItem();
        for (int i = 0; i < input.getContainerSize(); i++) {
            var stack = input.getItem(i);
            if (stack.isEmpty() || (!sample.isEmpty() && !stack.is(sample.getItem()))) continue;
            int count = stack.getCount();
            var name = stack.getHoverName();
            if (!transfer(input, i, output)) {
                reject(level, pos, player, "full");
                return;
            }
            light(level, pos, state);
            var lamp = level.getBlockState(right.above());
            if (lamp.getBlock() instanceof FurnitureBlock piece && piece.type().id().equals("dock_beacon")
                    && !lamp.getValue(LIT) && level.mayInteract(player, right.above())) {
                light(level, right.above(), lamp);
            }
            LCSounds.ROLLER_RUN.play(level, pos, .47F);
            player.displayClientMessage(Component.translatable("message.livingcities.depot_sent", count, name), true);
            return;
        }
        reject(level, pos, player, sample.isEmpty() ? "empty" : "missing");
    }

    private static void light(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), 24);
    }

    static FurnitureStorageBlockEntity bin(ServerLevel level, BlockPos pos, String expected, ServerPlayer player) {
        if (!level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                || !(level.getBlockState(pos).getBlock() instanceof FurnitureBlock piece)
                || !piece.type().id().equals(expected) || !level.mayInteract(player, pos)
                || PropertyProtection.denial(player, pos, PropertyProtection.Use.CONTAINER).isPresent()
                || !(level.getBlockEntity(pos) instanceof FurnitureStorageBlockEntity storage)) return null;
        return storage;
    }

    /** Plan against real stack limits first. A full dispatch bin must never split a shipment. */
    private static boolean transfer(FurnitureStorageBlockEntity source, int slot, FurnitureStorageBlockEntity destination) {
        var stack = source.getItem(slot);
        int[] take = new int[source.getContainerSize()];
        take[slot] = stack.getCount();
        return moveBatch(source, take, destination, stack);
    }

    /** One synchronous commit for the depot and the factory. Plan all output before touching either bin. */
    static boolean moveBatch(FurnitureStorageBlockEntity source, int[] take, FurnitureStorageBlockEntity destination,
                             ItemStack stack) {
        int[] amounts = new int[destination.getContainerSize()];
        int remaining = stack.getCount();
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (int i = 0; i < amounts.length && remaining > 0; i++) {
                var old = destination.getItem(i);
                if (old.isEmpty() != (pass == 1) || !destination.canPlaceItem(i, stack)) continue;
                if (!old.isEmpty() && !ItemStack.isSameItemSameComponents(stack, old)) continue;
                int space = Math.min(stack.getMaxStackSize(), destination.getMaxStackSize()) - old.getCount();
                amounts[i] = Math.clamp(space, 0, remaining);
                remaining -= amounts[i];
            }
        }
        if (remaining > 0) return false;
        for (int i = 0; i < take.length; i++) {
            if (take[i] == 0) continue;
            var old = source.getItem(i);
            source.setItem(i, old.getCount() == take[i] ? ItemStack.EMPTY : old.copyWithCount(old.getCount() - take[i]));
        }
        for (int i = 0; i < amounts.length; i++) {
            if (amounts[i] > 0) {
                int total = destination.getItem(i).getCount() + amounts[i];
                destination.setItem(i, stack.copyWithCount(total));
            }
        }
        source.setChanged();
        destination.setChanged();
        return true;
    }

    private static void reject(ServerLevel level, BlockPos pos, ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.livingcities.depot_" + key), true);
        LCSounds.ROLLER_STOP.play(level, pos, .26F);
    }
}
