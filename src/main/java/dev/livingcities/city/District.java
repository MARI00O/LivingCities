package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** City districts. Every city block (cell between streets) belongs to one district. */
public enum District implements StringRepresentable, Translatable {
    DOWNTOWN,
    COMMERCIAL,
    RESIDENTIAL,
    INDUSTRIAL,
    PUBLIC;

    public static final Codec<District> CODEC = StringRepresentable.fromEnum(District::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".district." + getSerializedName();
    }
}
