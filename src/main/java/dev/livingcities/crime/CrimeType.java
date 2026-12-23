package dev.livingcities.crime;

import dev.livingcities.LivingCities;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Crimes citizens notice. Fines and reputation losses come from the config. */
public enum CrimeType implements Translatable {
    ASSAULT,
    MURDER,
    THEFT,
    VANDALISM;

    public long fine() {
        return switch (this) {
            case ASSAULT -> LCGameplayConfig.CRIME.assaultFine.get();
            case MURDER -> LCGameplayConfig.CRIME.murderFine.get();
            case THEFT -> LCGameplayConfig.CRIME.theftFine.get();
            case VANDALISM -> LCGameplayConfig.CRIME.vandalismFine.get();
        };
    }

    public int reputation() {
        return switch (this) {
            case ASSAULT -> LCGameplayConfig.CRIME.assaultReputation.get();
            case MURDER -> LCGameplayConfig.CRIME.murderReputation.get();
            case THEFT -> LCGameplayConfig.CRIME.theftReputation.get();
            case VANDALISM -> LCGameplayConfig.CRIME.vandalismReputation.get();
        };
    }

    /** Ticks before the same crime by the same player counts again (a flurry of punches is one assault). */
    public int cooldownTicks() {
        return switch (this) {
            case ASSAULT -> 60;
            case MURDER -> 0;
            case THEFT -> 20;
            case VANDALISM -> 100;
        };
    }

    @Override
    public String translationKey() {
        return "crime." + LivingCities.MOD_ID + "." + name().toLowerCase(Locale.ROOT);
    }
}
