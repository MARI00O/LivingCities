package dev.livingcities.economy;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Physical currency: coins and banknotes. Values are in cents. */
public enum Denomination {
    COIN_1("coin_1", 1L, true),
    COIN_5("coin_5", 5L, true),
    COIN_10("coin_10", 10L, true),
    COIN_25("coin_25", 25L, true),
    BANKNOTE_1("banknote_1", 100L, false),
    BANKNOTE_5("banknote_5", 500L, false),
    BANKNOTE_10("banknote_10", 1_000L, false),
    BANKNOTE_20("banknote_20", 2_000L, false),
    BANKNOTE_50("banknote_50", 5_000L, false),
    BANKNOTE_100("banknote_100", 10_000L, false);

    private static final List<Denomination> ASCENDING = Arrays.stream(values())
            .sorted(Comparator.comparingLong(Denomination::value)).toList();
    private static final List<Denomination> DESCENDING = ASCENDING.reversed();

    private final String itemName;
    private final long value;
    private final boolean coin;

    Denomination(String itemName, long value, boolean coin) {
        this.itemName = itemName;
        this.value = value;
        this.coin = coin;
    }

    /** Registry path of the item. */
    public String itemName() {
        return itemName;
    }

    /** Value of one item in cents. */
    public long value() {
        return value;
    }

    public boolean isCoin() {
        return coin;
    }

    public static List<Denomination> ascending() {
        return ASCENDING;
    }

    public static List<Denomination> descending() {
        return DESCENDING;
    }
}
