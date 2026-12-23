package dev.livingcities.shop;

import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.List;

/**
 * Stock levels of one shop counter. Restocking is lazy: elapsed restock cycles are applied whenever the
 * stock is read, so unloaded shops cost nothing.
 * <p>
 * Offers the shop sells start full and are refilled each cycle. Offers the shop only buys start empty and
 * are shipped away each cycle, freeing storage for new purchases from players.
 */
final class ShopStock {
    private static final String TAG_STOCK = "stock";
    private static final String TAG_LAST_RESTOCK = "last_restock";

    private int[] stock = new int[0];
    private long lastRestock = -1L;

    /**
     * Applies elapsed restock cycles and adapts to a changed definition.
     *
     * @return whether anything changed (the block entity must then be marked dirty)
     */
    boolean update(long gameTime, ShopDefinition definition) {
        List<ShopOffer> offers = definition.offers();
        boolean changed = false;
        if (stock.length != offers.size()) {
            int[] resized = new int[offers.size()];
            for (int i = 0; i < resized.length; i++) {
                resized[i] = i < stock.length ? stock[i] : initial(offers.get(i));
            }
            stock = resized;
            changed = true;
        }
        if (lastRestock < 0L || gameTime < lastRestock) {
            for (int i = 0; i < stock.length; i++) {
                stock[i] = initial(offers.get(i));
            }
            lastRestock = gameTime;
            return true;
        }
        long interval = definition.restockIntervalTicks();
        long cycles = (gameTime - lastRestock) / interval;
        if (cycles > 0) {
            for (int i = 0; i < stock.length; i++) {
                ShopOffer offer = offers.get(i);
                long change = Math.min((long) offer.maxStock(), cycles * offer.restockAmount());
                stock[i] = offer.isSold()
                        ? (int) Math.min(offer.maxStock(), stock[i] + change)
                        : (int) Math.max(0L, stock[i] - change);
            }
            lastRestock += cycles * interval;
            changed = true;
        }
        for (int i = 0; i < stock.length; i++) {
            int clamped = Math.clamp(stock[i], 0, offers.get(i).maxStock());
            if (clamped != stock[i]) {
                stock[i] = clamped;
                changed = true;
            }
        }
        return changed;
    }

    private static int initial(ShopOffer offer) {
        return offer.isSold() ? offer.maxStock() : 0;
    }

    int get(int index) {
        return index >= 0 && index < stock.length ? stock[index] : 0;
    }

    void set(int index, int value) {
        if (index >= 0 && index < stock.length) {
            stock[index] = Math.max(0, value);
        }
    }

    long ticksUntilRestock(long gameTime, int interval) {
        if (lastRestock < 0L) {
            return 0L;
        }
        return Math.max(0L, lastRestock + interval - gameTime);
    }

    void save(CompoundTag tag) {
        tag.putIntArray(TAG_STOCK, Arrays.copyOf(stock, stock.length));
        tag.putLong(TAG_LAST_RESTOCK, lastRestock);
    }

    void load(CompoundTag tag) {
        stock = tag.getIntArray(TAG_STOCK);
        lastRestock = tag.contains(TAG_LAST_RESTOCK) ? tag.getLong(TAG_LAST_RESTOCK) : -1L;
    }
}
