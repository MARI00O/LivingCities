package dev.livingcities.property;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Colour class of a plot on the ownership map. Ordinals are sent over the network (append only). */
public enum PropertyMapStatus implements Translatable {
    /** A public or commercial city building nobody holds. */
    CITY,
    /** Homes of city residents. */
    OCCUPIED,
    /** At least one property here is on the market. */
    FOR_SALE,
    /** The viewer owns or rents property here. */
    MINE,
    /** The viewer lives here as a roommate. */
    SHARED,
    /** Another player holds property here. */
    OTHER_PLAYER,
    /** Parks, squares and parking lots. */
    OPEN_SPACE;

    public static PropertyMapStatus byOrdinal(int ordinal) {
        PropertyMapStatus[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    @Override
    public String translationKey() {
        return "property." + LivingCities.MOD_ID + ".map." + name().toLowerCase(Locale.ROOT);
    }
}
