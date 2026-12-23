package dev.livingcities.city.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.city.District;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.PlotType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * One plot of a generated city: a building or an open space, saved with the world so that jobs, real estate and
 * citizens can use it.
 *
 * @param id        index inside its city
 * @param bounds    the whole lot, from the ground layer to the roof
 * @param facing    the side that faces the street (front door side)
 * @param floors    storeys of the building (0 for open spaces)
 * @param entrances floor-level blocks just inside the outer doors (or the gate of an open space)
 * @param units     apartments, hotel rooms and offices
 * @param furniture furniture slots outside units
 * @param workSpots job positions
 * @param beds      beds outside units (private houses, hospital wards, fire station)
 * @param shop      shop definition sold at the plot's counter, if any
 */
public record PlotRecord(int id, PlotType type, District district, BoundingBox bounds, Direction facing, int floors,
                         List<BlockPos> entrances, List<UnitRecord> units, List<FurnitureSlot> furniture,
                         List<WorkSpot> workSpots, List<BlockPos> beds, Optional<ResourceLocation> shop) {
    public static final Codec<PlotRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("id").forGetter(PlotRecord::id),
            PlotType.CODEC.fieldOf("type").forGetter(PlotRecord::type),
            District.CODEC.fieldOf("district").forGetter(PlotRecord::district),
            BoundingBox.CODEC.fieldOf("bounds").forGetter(PlotRecord::bounds),
            Direction.CODEC.fieldOf("facing").forGetter(PlotRecord::facing),
            Codec.INT.optionalFieldOf("floors", 0).forGetter(PlotRecord::floors),
            BlockPos.CODEC.listOf().optionalFieldOf("entrances", List.of()).forGetter(PlotRecord::entrances),
            UnitRecord.CODEC.listOf().optionalFieldOf("units", List.of()).forGetter(PlotRecord::units),
            FurnitureSlot.CODEC.listOf().optionalFieldOf("furniture", List.of()).forGetter(PlotRecord::furniture),
            WorkSpot.CODEC.listOf().optionalFieldOf("work_spots", List.of()).forGetter(PlotRecord::workSpots),
            BlockPos.CODEC.listOf().optionalFieldOf("beds", List.of()).forGetter(PlotRecord::beds),
            ResourceLocation.CODEC.optionalFieldOf("shop").forGetter(PlotRecord::shop)
    ).apply(instance, PlotRecord::new));

    public PlotRecord {
        entrances = List.copyOf(entrances);
        units = List.copyOf(units);
        furniture = List.copyOf(furniture);
        workSpots = List.copyOf(workSpots);
        beds = List.copyOf(beds);
    }

    /** Whether the position lies on this plot (horizontally). */
    public boolean contains(int x, int z) {
        return x >= bounds.minX() && x <= bounds.maxX() && z >= bounds.minZ() && z <= bounds.maxZ();
    }

    /** Also works with old saves. A student needs a desk in front of the chair, outside staff positions. */
    public List<BlockPos> studentSeats() {
        var slots = new ArrayList<>(furniture);
        for (var unit : units) {
            slots.addAll(unit.furniture());
        }
        var desks = new HashSet<BlockPos>();
        var staff = new HashSet<BlockPos>();
        // WorkSpot stores the floor beneath a worker. FurnitureSlot stores the chair itself.
        workSpots.forEach(w -> staff.add(w.pos().above()));
        for (var slot : slots) {
            if (slot.kind() == FurnitureKind.DESK) {
                desks.add(slot.pos());
            }
        }
        var seats = new ArrayList<BlockPos>();
        for (var slot : slots) {
            if (slot.kind() == FurnitureKind.CHAIR && !staff.contains(slot.pos())
                    && desks.contains(slot.pos().relative(slot.facing()))) {
                seats.add(slot.pos());
            }
        }
        return seats;
    }

    /** Total number of furniture slots, including those inside units. */
    public int furnitureCount() {
        int count = furniture.size();
        for (UnitRecord unit : units) {
            count += unit.furniture().size();
        }
        return count;
    }
}
