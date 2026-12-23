package dev.livingcities.family;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** The place of a citizen in a player's family. */
public enum FamilyRole implements Translatable {
    SPOUSE,
    CHILD;

    public static FamilyRole byOrdinal(int ordinal) {
        FamilyRole[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    @Override
    public String translationKey() {
        return "family." + LivingCities.MOD_ID + ".role." + name().toLowerCase(Locale.ROOT);
    }
}
