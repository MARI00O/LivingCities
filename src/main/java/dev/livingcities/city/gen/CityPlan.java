package dev.livingcities.city.gen;

import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * The complete plan of a city, computed once per city from the world seed and the terrain: ground height, style,
 * districts and plots. Everything that generates or registers the city works from the same plan.
 *
 * @param citySeed  seed for random choices that are not tied to one plot (street furniture, names)
 * @param baseY     height of the city's ground layer (street surface)
 * @param districts district ordinal per city block, row by row ({@code cellZ * cells + cellX})
 * @param center    a free standing spot on the central square
 * @param topY      highest block of the tallest building
 * @param waterEdges sides of the city that border open water, as bits {@code 1 << Direction.get2DDataValue()}
 *                  (always 0 for version 1 cities); a promenade is built there
 */
public record CityPlan(CityGeometry geometry, long citySeed, int baseY, CityStyle style, byte[] districts,
                       List<PlotSpec> plots, BlockPos center, int topY, int waterEdges) {
    /** Whether the city uses the modern (version 2) architecture. */
    public boolean modern() {
        return geometry.modern();
    }

    /** Whether rooms get the richer furnishing of generator version 3 (Stage 13). */
    public boolean richInteriors() {
        return geometry.richInteriors();
    }

    /** Whether the side of the city towards {@code side} is a waterfront. */
    public boolean waterfront(net.minecraft.core.Direction side) {
        return (waterEdges & (1 << side.get2DDataValue())) != 0;
    }

    public District district(int cellX, int cellZ) {
        int cells = geometry.cells();
        if (cellX < 0 || cellZ < 0 || cellX >= cells || cellZ >= cells) {
            return District.RESIDENTIAL;
        }
        return District.values()[districts[cellZ * cells + cellX]];
    }

    /** District of the city block next to a street position; streets take the district of the block south-east. */
    public District districtNear(int x, int z) {
        int cells = geometry.cells();
        int cellX = Math.min(cells - 1, Math.max(0, geometry.lineX(x)));
        int cellZ = Math.min(cells - 1, Math.max(0, geometry.lineZ(z)));
        return district(cellX, cellZ);
    }
}
