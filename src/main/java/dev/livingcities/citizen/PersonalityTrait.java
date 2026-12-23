package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Personality traits. They shift the daily schedule, the choice of leisure activities, the baseline mood and
 * the way a citizen greets the player. Opposite traits are never combined.
 */
public enum PersonalityTrait implements StringRepresentable, Translatable {
    FRIENDLY,
    SHY,
    CHEERFUL,
    GRUMPY,
    HARDWORKING,
    LAZY,
    EARLY_BIRD,
    NIGHT_OWL,
    THRIFTY,
    SPENDTHRIFT,
    SPORTY,
    CURIOUS;

    public static final Codec<PersonalityTrait> CODEC = StringRepresentable.fromEnum(PersonalityTrait::values);

    /** The trait that cannot appear together with this one, if any. */
    @Nullable
    public PersonalityTrait opposite() {
        return switch (this) {
            case FRIENDLY -> SHY;
            case SHY -> FRIENDLY;
            case CHEERFUL -> GRUMPY;
            case GRUMPY -> CHEERFUL;
            case HARDWORKING -> LAZY;
            case LAZY -> HARDWORKING;
            case EARLY_BIRD -> NIGHT_OWL;
            case NIGHT_OWL -> EARLY_BIRD;
            case THRIFTY -> SPENDTHRIFT;
            case SPENDTHRIFT -> THRIFTY;
            case SPORTY, CURIOUS -> null;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".trait." + getSerializedName();
    }
}
