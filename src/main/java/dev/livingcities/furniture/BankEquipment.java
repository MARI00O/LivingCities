package dev.livingcities.furniture;

import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Short signals at the counter. Only the interacting player sees their inventory total. */
final class BankEquipment {
    private BankEquipment() {}

    static boolean handles(String id) {
        return id.equals("cash_counter") || id.equals("teller_window");
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id) {
        if (player.isSpectator() || !level.mayInteract(player, pos) || state.getValue(FurnitureBlock.LIT)) return;
        boolean counting = id.equals("cash_counter");
        if (counting) {
            var value = Money.text(CashHelper.countCash(player), player);
            player.displayClientMessage(Component.translatable("message.livingcities.cash_total", value), true);
            LCSounds.BILL_FEED.play(level, pos, .46F);
        } else {
            player.displayClientMessage(Component.translatable("message.livingcities.teller_bell"), true);
            LCSounds.TELLER_BELL.play(level, pos, .48F);
        }
        level.setBlock(pos, state.setValue(FurnitureBlock.LIT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), counting ? 20 : 40);
    }
}
