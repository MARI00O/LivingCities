package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Furniture slots recorded in plots and units. Stage 5 furnishes them with vanilla blocks; the furniture stage
 * replaces the blocks at these slots with real furniture.
 */
public enum FurnitureKind implements StringRepresentable, Translatable {
    BED,
    SOFA,
    ARMCHAIR,
    COFFEE_TABLE,
    DINING_TABLE,
    CHAIR,
    DESK,
    WARDROBE,
    DRESSER,
    BOOKSHELF,
    TV,
    FRIDGE,
    STOVE,
    SINK,
    KITCHEN_COUNTER,
    TOILET,
    BATHTUB,
    SHOWER,
    LAMP,
    PLANT,
    RUG,
    SHELF,
    COUNTER,
    BENCH,
    LOCKER,
    MACHINE;

    public static final Codec<FurnitureKind> CODEC = StringRepresentable.fromEnum(FurnitureKind::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".furniture." + getSerializedName();
    }
}
