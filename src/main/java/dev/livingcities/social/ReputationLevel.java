package dev.livingcities.social;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Named bands of a player's reputation in a city (−1000 … 1000). */
public enum ReputationLevel implements Translatable {
    VILLAIN(Integer.MIN_VALUE),
    OUTLAW(-500),
    SUSPICIOUS(-200),
    NEUTRAL(-50),
    RESPECTED(50),
    HONORED(200),
    HERO(500);

    private final int min;

    ReputationLevel(int min) {
        this.min = min;
    }

    public static ReputationLevel of(int reputation) {
        ReputationLevel result = VILLAIN;
        for (ReputationLevel level : values()) {
            if (reputation >= level.min) {
                result = level;
            }
        }
        return result;
    }

    @Override
    public String translationKey() {
        return "social." + LivingCities.MOD_ID + ".reputation." + name().toLowerCase(Locale.ROOT);
    }
}
