package dev.livingcities.economy;

import dev.livingcities.registry.LCItems;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;

import java.util.List;

/** Counts, takes and gives physical cash (currency items) in a player's inventory. Server-side mutations only. */
public final class CashHelper {
    private CashHelper() {
    }

    /** Total value of all coins and banknotes in the main inventory and offhand, in cents. */
    public static long countCash(Player player) {
        long total = 0L;
        for (NonNullList<ItemStack> list : cashLists(player.getInventory())) {
            for (ItemStack stack : list) {
                if (stack.getItem() instanceof CurrencyItem currency) {
                    total = Math.min(Money.MAX_AMOUNT, total + currency.denomination().value() * stack.getCount());
                }
            }
        }
        return total;
    }

    /**
     * Removes cash worth at least {@code amount}, smallest denominations first, and returns change.
     *
     * @return {@code false} (and changes nothing) if the player does not carry enough cash
     */
    public static boolean take(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return true;
        }
        if (countCash(player) < amount) {
            return false;
        }
        long removed = 0L;
        outer:
        for (Denomination denomination : Denomination.ascending()) {
            for (NonNullList<ItemStack> list : cashLists(player.getInventory())) {
                for (ItemStack stack : list) {
                    if (stack.getItem() instanceof CurrencyItem currency && currency.denomination() == denomination) {
                        while (!stack.isEmpty() && removed < amount) {
                            stack.shrink(1);
                            removed += denomination.value();
                        }
                        if (removed >= amount) {
                            break outer;
                        }
                    }
                }
            }
        }
        long change = removed - amount;
        if (change > 0) {
            giveProceeds(player, change);
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    /** Gives {@code amount} as the fewest possible coins and banknotes; drops what does not fit. */
    public static void give(ServerPlayer player, long amount) {
        give(player, amount, false);
    }

    /** A sale or change already has its own sound. Avoid a pickup pop per denomination. */
    public static void giveProceeds(ServerPlayer player, long amount) {
        give(player, amount, true);
    }

    private static void give(ServerPlayer player, long amount, boolean quiet) {
        long remaining = amount;
        for (Denomination denomination : Denomination.descending()) {
            long count = remaining / denomination.value();
            remaining -= count * denomination.value();
            while (count > 0) {
                ItemStack stack = new ItemStack(LCItems.currency(denomination).get());
                int size = (int) Math.min(count, stack.getMaxStackSize());
                stack.setCount(size);
                if (quiet) {
                    deliverQuietly(player, stack);
                } else {
                    ItemHandlerHelper.giveItemToPlayer(player, stack);
                }
                count -= size;
            }
        }
        player.inventoryMenu.broadcastChanges();
    }

    /** Same main-inventory insertion and overflow behaviour as giveItemToPlayer, without its pickup effect. */
    public static void deliverQuietly(ServerPlayer player, ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.getInventory()), stack, false);
        if (!rest.isEmpty()) {
            var drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), rest);
            drop.setPickUpDelay(40);
            drop.setDeltaMovement(0, drop.getDeltaMovement().y, 0);
            player.level().addFreshEntity(drop);
        }
    }

    private static List<NonNullList<ItemStack>> cashLists(Inventory inventory) {
        return List.of(inventory.items, inventory.offhand);
    }
}
