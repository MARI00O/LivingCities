package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Biome-adapted building style of a city (materials, ground, trees). Chosen from the biomes under the city. */
public enum CityStyle implements StringRepresentable, Translatable {
    TEMPERATE,
    DESERT,
    SNOWY,
    TROPICAL,
    SAVANNA;

    public static final Codec<CityStyle> CODEC = StringRepresentable.fromEnum(CityStyle::values);

    /** The style with the serialized name, or {@link #TEMPERATE}. */
    public static CityStyle byName(String name) {
        for (CityStyle style : values()) {
            if (style.getSerializedName().equals(name)) {
                return style;
            }
        }
        return TEMPERATE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".style." + getSerializedName();
    }
}
