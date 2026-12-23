package dev.livingcities.phone;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/**
 * Apps of the smartphone, in home screen order (Stage 11). The server keeps track of the app a player looks at to
 * refresh its live data; {@link #HOME} is the home screen itself.
 */
public enum PhoneApp implements Translatable {
    HOME,
    PHONE,
    MESSAGES,
    BANK,
    SHOP,
    HOMES,
    JOBS,
    MAP,
    BUSINESS,
    NEWS,
    CAMERA,
    GALLERY,
    SETTINGS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PhoneApp byOrdinal(int ordinal) {
        PhoneApp[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : HOME;
    }

    @Override
    public String translationKey() {
        return LivingCities.MOD_ID + ".phone.app." + id();
    }
}
