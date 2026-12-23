package dev.livingcities.property;

import dev.livingcities.city.District;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.lang.LCLang;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Static facts about one property, derived from the generated city: where it is, how big it is and what it
 * costs. The changing part (owner, tenants, keys…) is a {@link PropertyRecord}.
 *
 * @param area     protected volume (the plot from below the ground to above the roof, or the unit with its walls)
 * @param entrance standing spot just inside the front door
 * @param floors   storeys (1 for apartments and offices)
 * @param floor    storey of a unit (0 = ground floor), 0 for whole plots
 * @param size     floor area in square metres (blocks): the lot for plots, the rooms inside the walls for units
 * @param beds     beds inside
 * @param occupied a planned city resident lives here, so it is not on the market
 */
public record PropertyInfo(PropertyId id, PropertyKind kind, CityRecord city, PlotRecord plot, @Nullable UnitRecord unit,
                           BoundingBox area, BlockPos entrance, int floors, int floor, int size, int beds,
                           boolean occupied) {
    public District district() {
        return plot.district();
    }

    /** "Small house · lot 12" or "Apartment 4 · lot 31". */
    public Component label() {
        if (unit == null) {
            return Component.translatable(LCLang.PROPERTY_LABEL_PLOT, plot.type().component(), plot.id() + 1);
        }
        return Component.translatable(LCLang.PROPERTY_LABEL_UNIT, unit.type().component(), unit.id() + 1, plot.id() + 1);
    }

    /** The label followed by the city name. */
    public Component labelWithCity(String language) {
        return Component.translatable(LCLang.PROPERTY_LABEL_CITY, label(), city.name(language));
    }
}
