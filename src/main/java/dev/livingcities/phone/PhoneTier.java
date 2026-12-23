package dev.livingcities.phone;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/**
 * Smartphone models (Stage 11). A better model drains its battery slower, charges faster, takes sharper photos, keeps
 * more of them and gets express delivery from the online shop.
 *
 * @param drain        battery drain multiplier (1 = the configured rate)
 * @param charge       charging speed multiplier on a charger
 * @param photoWidth   widest photo the camera saves, in pixels (0 = the full window)
 * @param galleryLimit most photos the gallery keeps
 * @param express      online orders arrive twice as fast
 * @param frame        ARGB colour of the phone body in the screen
 */
public enum PhoneTier implements Translatable {
    LITE(1.5D, 1.0D, 640, 40, false, 0xFF2B2F36),
    PLUS(1.0D, 1.3D, 1280, 120, false, 0xFF3C4A63),
    PRO(0.6D, 1.7D, 0, 400, true, 0xFF56504A);

    private final double drain;
    private final double charge;
    private final int photoWidth;
    private final int galleryLimit;
    private final boolean express;
    private final int frame;

    PhoneTier(double drain, double charge, int photoWidth, int galleryLimit, boolean express, int frame) {
        this.drain = drain;
        this.charge = charge;
        this.photoWidth = photoWidth;
        this.galleryLimit = galleryLimit;
        this.express = express;
        this.frame = frame;
    }

    public double drain() {
        return drain;
    }

    public double charge() {
        return charge;
    }

    public int photoWidth() {
        return photoWidth;
    }

    public int galleryLimit() {
        return galleryLimit;
    }

    public boolean express() {
        return express;
    }

    public int frame() {
        return frame;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Model state of the charger showing this phone (0 = empty). */
    public int chargerState() {
        return ordinal() + 1;
    }

    public static PhoneTier byOrdinal(int ordinal) {
        PhoneTier[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    @Override
    public String translationKey() {
        return LivingCities.MOD_ID + ".phone.tier." + id();
    }
}
