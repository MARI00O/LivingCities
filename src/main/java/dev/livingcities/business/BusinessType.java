package dev.livingcities.business;

import dev.livingcities.LivingCities;
import dev.livingcities.city.PlotType;
import dev.livingcities.lang.Translatable;
import dev.livingcities.property.PropertyInfo;

import javax.annotation.Nullable;
import java.util.Locale;

/** What a business does. Shops, cafes and gas stations sell goods from their counter; offices sell services. */
public enum BusinessType implements Translatable {
    SHOP,
    CAFE,
    GAS_STATION,
    OFFICE;

    public static BusinessType byOrdinal(int ordinal) {
        BusinessType[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    /** The type of a business property, or {@code null} if it is no business. */
    @Nullable
    public static BusinessType of(PropertyInfo info) {
        if (info.unit() != null) {
            return info.unit().type() == dev.livingcities.city.UnitType.OFFICE ? OFFICE : null;
        }
        PlotType type = info.plot().type();
        return switch (type) {
            case SHOP -> SHOP;
            case CAFE -> CAFE;
            case GAS_STATION -> GAS_STATION;
            default -> null;
        };
    }

    /** Whether the business sells goods from a stock (everything but offices). */
    public boolean sellsGoods() {
        return this != OFFICE;
    }

    @Override
    public String translationKey() {
        return "business." + LivingCities.MOD_ID + ".type." + name().toLowerCase(Locale.ROOT);
    }
}
