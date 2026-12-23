package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** What stands on a plot of a generated city. */
public enum PlotType implements StringRepresentable, Translatable {
    HOUSE_SMALL(true),
    HOUSE_MEDIUM(true),
    HOUSE_LARGE(true),
    APARTMENT_BUILDING(true),
    SKYSCRAPER(true),
    SHOP(true),
    CAFE(true),
    BANK(true),
    SCHOOL(true),
    HOSPITAL(true),
    POLICE_STATION(true),
    FIRE_STATION(true),
    CITY_HALL(true),
    HOTEL(true),
    GAS_STATION(true),
    JOB_CENTER(true),
    REAL_ESTATE_AGENCY(true),
    WAREHOUSE(true),
    FACTORY(true),
    PARK(false),
    SQUARE(false),
    PARKING_LOT(false);

    public static final Codec<PlotType> CODEC = StringRepresentable.fromEnum(PlotType::values);

    private final boolean building;

    PlotType(boolean building) {
        this.building = building;
    }

    /** Whether the plot holds a building (otherwise it is an open space). */
    public boolean isBuilding() {
        return building;
    }

    /** Private houses: the whole plot is one home. */
    public boolean isHouse() {
        return this == HOUSE_SMALL || this == HOUSE_MEDIUM || this == HOUSE_LARGE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".plot." + getSerializedName();
    }
}
