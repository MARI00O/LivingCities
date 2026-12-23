package dev.livingcities.property;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** How a player holds a property. */
public enum Tenure implements StringRepresentable, Translatable {
    /** Bought: no rent, can be sold to the city or to another player. */
    OWNED,
    /** Rented: rent is paid every in-game day, unpaid rent leads to eviction. */
    RENTED;

    public static Tenure byName(String name) {
        for (Tenure tenure : values()) {
            if (tenure.getSerializedName().equals(name)) {
                return tenure;
            }
        }
        return OWNED;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "property." + LivingCities.MOD_ID + ".tenure." + getSerializedName();
    }
}
