package dev.livingcities.family;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/**
 * What a family member needs, each from 0 (neglected) to 100 (fully satisfied). Food comes from the pantry, fun from
 * playing with the player, attention from chats, shared meals and help with homework.
 */
public enum FamilyNeed implements Translatable {
    FOOD,
    FUN,
    ATTENTION;

    /** Below this value the need shows in greetings and lowers the mood. */
    public static final int LOW = 30;
    public static final int MAX = 100;

    @Override
    public String translationKey() {
        return "family." + LivingCities.MOD_ID + ".need." + name().toLowerCase(Locale.ROOT);
    }
}
