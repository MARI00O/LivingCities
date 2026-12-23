package dev.livingcities.phone;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Colours of phone cases (Stage 11). The case is drawn around the phone screen and tints the phone item. */
public enum PhoneCase implements Translatable {
    BLACK(0xFF24262B),
    WHITE(0xFFE8E8EC),
    RED(0xFFC8373B),
    ORANGE(0xFFE57A2E),
    YELLOW(0xFFE8C53A),
    GREEN(0xFF4E9A4C),
    BLUE(0xFF3466C2),
    PINK(0xFFE07BB0);

    private final int color;

    PhoneCase(int color) {
        this.color = color;
    }

    /** ARGB colour of the case. */
    public int color() {
        return color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The case with this ordinal, or {@code null} for -1 / out of range. */
    public static PhoneCase byOrdinal(int ordinal) {
        PhoneCase[] values = values();
        return ordinal < 0 || ordinal >= values.length ? null : values[ordinal];
    }

    @Override
    public String translationKey() {
        return LivingCities.MOD_ID + ".phone.case." + id();
    }
}
