package dev.livingcities.property;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** What kind of property a listing is. Ordinals are sent over the network (append only). */
public enum PropertyKind implements Translatable {
    /** A private house: the whole plot with its yard. */
    HOUSE,
    /** An apartment in an apartment building or skyscraper. */
    APARTMENT,
    /** A business: a shop, cafe or gas station plot, or an office unit. */
    BUSINESS;

    public static PropertyKind byOrdinal(int ordinal) {
        PropertyKind[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    @Override
    public String translationKey() {
        return "property." + LivingCities.MOD_ID + ".kind." + name().toLowerCase(Locale.ROOT);
    }
}
