package dev.livingcities.shop;

import dev.livingcities.business.BusinessRecord;
import dev.livingcities.business.BusinessService;

import dev.livingcities.city.ShopKind;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.economy.card.DebitCardItem;
import dev.livingcities.furniture.Garment;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Server-side shop trading. Prices are per lot; a lot is the offer's item stack (e.g. 8 torches). */
public final class ShopService {
    private static final int MAX_DETAIL_LENGTH = 64;

    private ShopService() {
    }

    /**
     * Executes a trade requested from the shop screen.
     *
     * @param buy      {@code true} = the player buys from the shop, {@code false} = the player sells to it
     * @param quantity lots, already clamped to 1..64 by the caller
     * @param useCard  pay or get paid via the bank account instead of cash
     * @return the result to show, or {@code null} if the request was invalid and should be ignored
     */
    @Nullable
    public static OperationResult trade(ServerPlayer player, ShopMenu menu, int offerIndex, boolean buy, int quantity, boolean useCard) {
        ShopBlockEntity shop = menu.shop();
        if (shop == null || shop.isRemoved()) {
            return null;
        }
        Optional<ShopDefinition> found = shop.definition();
        if (found.isEmpty()) {
            return null;
        }
        ShopDefinition definition = found.get();
        if (offerIndex < 0 || offerIndex >= definition.offers().size()) {
            return null;
        }
        shop.refreshStock(definition);
        ShopOffer offer = definition.offers().get(offerIndex);
        if (useCard && !DebitCardItem.hasOwnCard(player)) {
            return OperationResult.fail(LCLang.SHOP_NEED_CARD);
        }
        String detail = truncate(menu.shopId().toString());
        BusinessRecord business = shop.business();
        if (business != null && !BusinessService.counterOpen(business, player.getUUID())) {
            return OperationResult.fail(LCLang.BUSINESS_COUNTER_CLOSED);
        }
        OperationResult result = buy
                ? buy(player, shop, business, offerIndex, offer, quantity, useCard, detail)
                : sell(player, shop, business, offerIndex, offer, quantity, useCard, detail);
        if (result.success()) {
            (useCard ? LCSounds.CARD_ACCEPT : LCSounds.CASH_DRAWER).play(player.level(), menu.pos(), 0.55F);
            if (buy && (ShopKind.CAFE.shopId().equals(menu.shopId()) || ShopKind.BAKERY.shopId().equals(menu.shopId()))) {
                LCSounds.ORDER_READY.play(player.level(), menu.pos(), 0.36F);
            }
            BankService.sync(player);
        }
        return result;
    }

    private static OperationResult buy(ServerPlayer player, ShopBlockEntity shop, @Nullable BusinessRecord business, int index,
                                       ShopOffer offer, int quantity, boolean useCard, String detail) {
        if (!offer.isSold()) {
            return OperationResult.fail(LCLang.SHOP_NOT_SOLD);
        }
        int stock = shop.stock(business, index);
        if (stock < quantity) {
            return OperationResult.fail(LCLang.SHOP_OUT_OF_STOCK, stock);
        }
        long unit = business == null ? offer.buyPrice() : BusinessService.unitPrice(offer, business.price(index));
        if (business == null) {
            unit = Garment.applyStyleDiscount(unit, offer.isBought() ? offer.sellPrice() : 0L, player);
        }
        long total = unit * quantity;
        if (total > Money.MAX_AMOUNT) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        
        if (useCard) {
            if (!BankService.charge(player, total, TransactionType.SHOP_PURCHASE, detail)) {
                return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
            }
        } else {
            if (CashHelper.countCash(player) < total) {
                return OperationResult.fail(LCLang.BANK_INSUFFICIENT_CASH);
            }
            CashHelper.take(player, total);
        }
        shop.setStock(business, index, stock - quantity);
        if (business != null) {
            BusinessService.recordSale(player.server, business, total);
        }
        ItemStack lot = offer.lot();
        long items = (long) lot.getCount() * quantity;
        while (items > 0) {
            int size = (int) Math.min(items, lot.getMaxStackSize());
            CashHelper.deliverQuietly(player, lot.copyWithCount(size));
            items -= size;
        }
        return OperationResult.ok(LCLang.SHOP_BOUGHT, lot.getCount() * quantity, lot.getHoverName(), Money.text(total, player));
    }

    private static OperationResult sell(ServerPlayer player, ShopBlockEntity shop, @Nullable BusinessRecord business, int index,
                                        ShopOffer offer, int quantity, boolean useCard, String detail) {
        if (!offer.isBought()) {
            return OperationResult.fail(LCLang.SHOP_NOT_BOUGHT);
        }
        int stock = shop.stock(business, index);
        if (stock + quantity > offer.maxStock()) {
            return OperationResult.fail(LCLang.SHOP_FULL);
        }
        ItemStack lot = offer.lot();
        long needed = (long) lot.getCount() * quantity;
        if (countMatching(player, lot) < needed) {
            return OperationResult.fail(LCLang.SHOP_NO_ITEMS);
        }
        long total = offer.sellPrice() * quantity;
        if (total > Money.MAX_AMOUNT) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        if (business != null && !BusinessService.canAfford(business, total)) {
            return OperationResult.fail(LCLang.BUSINESS_CANNOT_AFFORD);
        }
        if (useCard) {
            if (!BankService.credit(player, total, TransactionType.SHOP_SALE, detail)) {
                return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
            }
        } else {
            CashHelper.giveProceeds(player, total);
        }
        removeMatching(player, lot, needed);
        shop.setStock(business, index, stock + quantity);
        if (business != null) {
            BusinessService.recordPurchase(player.server, business, total);
        }
        return OperationResult.ok(LCLang.SHOP_SOLD, lot.getCount() * quantity, lot.getHoverName(), Money.text(total, player));
    }

    private static List<List<ItemStack>> playerStacks(ServerPlayer player) {
        return List.of(player.getInventory().items, player.getInventory().offhand);
    }

    private static long countMatching(ServerPlayer player, ItemStack lot) {
        long count = 0L;
        for (List<ItemStack> list : playerStacks(player)) {
            for (ItemStack stack : list) {
                if (ItemStack.isSameItemSameComponents(stack, lot)) {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }

    private static void removeMatching(ServerPlayer player, ItemStack lot, long amount) {
        long remaining = amount;
        for (List<ItemStack> list : playerStacks(player)) {
            for (ItemStack stack : list) {
                if (remaining <= 0) {
                    return;
                }
                if (ItemStack.isSameItemSameComponents(stack, lot)) {
                    int taken = (int) Math.min(remaining, stack.getCount());
                    stack.shrink(taken);
                    remaining -= taken;
                }
            }
        }
        player.getInventory().setChanged();
    }

    private static String truncate(String value) {
        return value.length() <= MAX_DETAIL_LENGTH ? value : value.substring(0, MAX_DETAIL_LENGTH);
    }
}
