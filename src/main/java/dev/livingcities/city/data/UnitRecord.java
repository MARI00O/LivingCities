package dev.livingcities.city.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.city.UnitType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * A separately enterable part of a building (apartment, hotel room, office), ready for real estate and jobs.
 *
 * @param id        index inside its plot
 * @param floor     storey, 0 = ground floor
 * @param bounds    interior volume including its walls
 * @param entrance  the floor-level block inside the unit's front door
 * @param beds      foot blocks of the beds
 * @param furniture furniture slots inside the unit
 */
public record UnitRecord(int id, UnitType type, int floor, BoundingBox bounds, BlockPos entrance, List<BlockPos> beds,
                         List<FurnitureSlot> furniture) {
    public static final Codec<UnitRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("id").forGetter(UnitRecord::id),
            UnitType.CODEC.fieldOf("type").forGetter(UnitRecord::type),
            Codec.INT.fieldOf("floor").forGetter(UnitRecord::floor),
            BoundingBox.CODEC.fieldOf("bounds").forGetter(UnitRecord::bounds),
            BlockPos.CODEC.fieldOf("entrance").forGetter(UnitRecord::entrance),
            BlockPos.CODEC.listOf().optionalFieldOf("beds", List.of()).forGetter(UnitRecord::beds),
            FurnitureSlot.CODEC.listOf().optionalFieldOf("furniture", List.of()).forGetter(UnitRecord::furniture)
    ).apply(instance, UnitRecord::new));

    public UnitRecord {
        beds = List.copyOf(beds);
        furniture = List.copyOf(furniture);
    }
}
