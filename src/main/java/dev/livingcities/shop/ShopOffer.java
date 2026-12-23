package dev.livingcities.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.economy.Money;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * One line of a shop's assortment.
 *
 * @param item          the lot sold or bought (count = items per lot)
 * @param buyPrice      price in cents the player pays per lot; {@code 0} = the shop does not sell it
 * @param sellPrice     price in cents the shop pays per lot; {@code 0} = the shop does not buy it
 * @param maxStock      maximum number of lots in stock
 * @param restockAmount lots added per restock cycle
 */
public record ShopOffer(ItemStack item, long buyPrice, long sellPrice, int maxStock, int restockAmount) {
    public static final int MAX_STOCK = 10_000;

    private static final Codec<Long> PRICE = Codec.LONG.validate(value -> value >= 0 && value <= Money.MAX_AMOUNT
            ? DataResult.success(value)
            : DataResult.error(() -> "Price must be between 0 and " + Money.MAX_AMOUNT + " cents: " + value));

    public static final Codec<ShopOffer> CODEC = RecordCodecBuilder.<ShopOffer>create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("item").forGetter(ShopOffer::item),
            PRICE.optionalFieldOf("buy_price_cents", 0L).forGetter(ShopOffer::buyPrice),
            PRICE.optionalFieldOf("sell_price_cents", 0L).forGetter(ShopOffer::sellPrice),
            Codec.intRange(1, MAX_STOCK).optionalFieldOf("max_stock", 64).forGetter(ShopOffer::maxStock),
            Codec.intRange(1, MAX_STOCK).optionalFieldOf("restock_amount").forGetter(offer -> Optional.of(offer.restockAmount()))
    ).apply(instance, (item, buy, sell, max, restock) -> new ShopOffer(item, buy, sell, max, restock.orElse(max))))
            .validate(offer -> offer.isSold() || offer.isBought()
                    ? DataResult.success(offer)
                    : DataResult.error(() -> "Shop offer must have buy_price_cents or sell_price_cents above 0"));

    public ShopOffer {
        item = item.copy();
        restockAmount = Math.min(restockAmount, maxStock);
    }

    /** Whether players can buy this lot. */
    public boolean isSold() {
        return buyPrice > 0;
    }

    /** Whether players can sell this lot to the shop. */
    public boolean isBought() {
        return sellPrice > 0;
    }

    /** A fresh copy of the lot. */
    public ItemStack lot() {
        return item.copy();
    }
}
