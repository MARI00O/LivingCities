package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Separately enterable part of a building, e.g. an apartment, a hotel room or an office. */
public enum UnitType implements StringRepresentable, Translatable {
    APARTMENT,
    HOTEL_ROOM,
    OFFICE;

    public static final Codec<UnitType> CODEC = StringRepresentable.fromEnum(UnitType::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".unit." + getSerializedName();
    }
}
