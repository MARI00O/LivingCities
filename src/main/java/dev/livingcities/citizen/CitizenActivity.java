package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** What a citizen is doing right now; shown by commands and used by greetings and shops. */
public enum CitizenActivity implements StringRepresentable, Translatable {
    IDLE,
    SLEEPING,
    AT_HOME,
    GOING_HOME,
    COMMUTING,
    WORKING,
    LUNCH,
    SHOPPING,
    BANKING,
    WALKING,
    RESTING;

    public static final Codec<CitizenActivity> CODEC = StringRepresentable.fromEnum(CitizenActivity::values);

    /** Free-time activities that end on their own and are then replaced by another one. */
    public boolean isErrand() {
        return this == SHOPPING || this == BANKING || this == WALKING || this == RESTING;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".activity." + getSerializedName();
    }
}
