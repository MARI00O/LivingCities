package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Catalog sections of the furniture store and the home edit mode. */
public enum FurnitureCategory implements Translatable {
    SEATING,
    TABLES,
    BEDROOM,
    KITCHEN,
    BATHROOM,
    ELECTRONICS,
    LIGHTING,
    DECOR,
    /** Garden and patio pieces (added after Stage 8). */
    OUTDOOR,
    /** Music, games, sports and hobbies (Stage 13). */
    LEISURE,
    OFFICE,
    SHOP,
    MATERIALS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "furniture." + LivingCities.MOD_ID + ".category." + id();
    }
}
