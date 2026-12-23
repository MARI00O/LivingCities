package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum Gender implements StringRepresentable, Translatable {
    MALE,
    FEMALE;

    public static final Codec<Gender> CODEC = StringRepresentable.fromEnum(Gender::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".gender." + getSerializedName();
    }
}
