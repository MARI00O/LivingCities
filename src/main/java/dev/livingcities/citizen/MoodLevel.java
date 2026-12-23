package dev.livingcities.citizen;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Mood bands of the 0–100 mood value. */
public enum MoodLevel implements Translatable {
    AWFUL(0),
    BAD(20),
    OKAY(40),
    GOOD(60),
    GREAT(80);

    private final int min;

    MoodLevel(int min) {
        this.min = min;
    }

    public static MoodLevel of(int mood) {
        MoodLevel result = AWFUL;
        for (MoodLevel level : values()) {
            if (mood >= level.min) {
                result = level;
            }
        }
        return result;
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".mood." + name().toLowerCase(Locale.ROOT);
    }
}
