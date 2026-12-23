package dev.livingcities.business;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Random event of a business day. Ordinals are saved and sent over the network (append only). */
public enum BusinessEvent implements Translatable {
    NONE,
    /** Twice the customers. */
    SALES_BOOM,
    /** Fewer customers than usual. */
    SLOW_DAY,
    /** A health and safety inspection found nothing wrong. */
    INSPECTION_PASSED,
    /** The inspection found problems: a fine. */
    INSPECTION_FINED,
    /** Robbers took part of the day's takings and some stock. */
    ROBBERY,
    /** Robbers gave up because the owner or a partner was there. */
    ROBBERY_PREVENTED,
    /** One employee called in sick. */
    STAFF_SICK;

    public static BusinessEvent byOrdinal(int ordinal) {
        BusinessEvent[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
    }

    /** Events that can be forced with {@code /lc business event} (the outcome of inspections and robberies is rolled). */
    public static final BusinessEvent[] FORCEABLE = {SALES_BOOM, SLOW_DAY, INSPECTION_PASSED, ROBBERY, STAFF_SICK};

    /** Shown in red in reports. */
    public boolean bad() {
        return this == SLOW_DAY || this == INSPECTION_FINED || this == ROBBERY || this == STAFF_SICK;
    }

    @Override
    public String translationKey() {
        return "business." + LivingCities.MOD_ID + ".event." + name().toLowerCase(Locale.ROOT);
    }
}
