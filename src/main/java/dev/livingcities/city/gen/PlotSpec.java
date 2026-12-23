package dev.livingcities.city.gen;

import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.ShopKind;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * A planned plot: what to build where. Plots are rectangles inside one city block; {@code facing} is the side with
 * the street the plot fronts on.
 *
 * @param id       index inside the city (also the saved plot id)
 * @param variant  seed for every random choice of the building
 * @param shop     kind of shop for shops, cafes and gas stations
 */
public record PlotSpec(int id, PlotType type, District district, int minX, int minZ, int maxX, int maxZ,
                       Direction facing, int floors, long variant, @Nullable ShopKind shop) {
    /** Width along the street. */
    public int width() {
        return facing.getAxis() == Direction.Axis.Z ? maxX - minX + 1 : maxZ - minZ + 1;
    }

    /** Depth away from the street. */
    public int depth() {
        return facing.getAxis() == Direction.Axis.Z ? maxZ - minZ + 1 : maxX - minX + 1;
    }

    public int centerX() {
        return (minX + maxX) / 2;
    }

    public int centerZ() {
        return (minZ + maxZ) / 2;
    }

    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }
}
