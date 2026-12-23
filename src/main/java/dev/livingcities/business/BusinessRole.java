package dev.livingcities.business;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** A player's part in a business. Ordinals are sent over the network (append only). */
public enum BusinessRole implements Translatable {
    /** Owner or tenant of the business property: full control. */
    OWNER,
    /** Shares the profit and helps run the business; cannot withdraw money or change partners. */
    CO_OWNER,
    /** Works there for a daily wage; can only view the business. */
    EMPLOYEE;

    public static BusinessRole byOrdinal(int ordinal) {
        BusinessRole[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    /** Owner or co-owner. */
    public boolean manages() {
        return this != EMPLOYEE;
    }

    @Override
    public String translationKey() {
        return "business." + LivingCities.MOD_ID + ".role." + name().toLowerCase(Locale.ROOT);
    }
}
