package dev.livingcities.city.gen;

import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SnowAndFreezeFeature;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/**
 * Keeps natural world generation features (trees, grass patches, flowers, bamboo, boulders…) out of generated cities.
 * Cities are placed in the surface structure step; vegetation comes later and used to grow giant trees in yards and
 * leave crowns and grass floating over the streets. Only features started at or above the city ground inside the
 * street grid are skipped (ores and caves below stay), snow and ice still form, and features grown in a loaded world
 * (saplings, bone meal) are never touched. Called from {@code ConfiguredFeatureMixin}.
 */
public final class CityFeatureFilter {
    /** Blocks around the street grid where features are skipped as well (the blend ring beyond stays natural). */
    private static final int MARGIN = 4;
    /** Features starting this far below the city ground still run (they are underground). */
    private static final int DEPTH = 3;

    private CityFeatureFilter() {
    }

    public static boolean skip(Feature<?> feature, WorldGenLevel level, ChunkGenerator generator, BlockPos origin) {
        if (!(level instanceof WorldGenRegion region) || feature instanceof SnowAndFreezeFeature) {
            return false;
        }
        ServerLevel server = region.getLevel();
        if (server.dimension() != Level.OVERWORLD) {
            return false;
        }
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        CityGenSettings settings = CityGenSettings.get();
        CityGeometry geometry = CityGeometry.forChunk(region.getSeed(), chunkX, chunkZ, settings);
        if (geometry == null || origin.getX() < geometry.originX() - MARGIN || origin.getX() > geometry.maxX() + MARGIN
                || origin.getZ() < geometry.originZ() - MARGIN || origin.getZ() > geometry.maxZ() + MARGIN) {
            return false;
        }
        if (!region.hasChunk(chunkX, chunkZ)) {
            return false;
        }
        Optional<Structure> city = region.registryAccess().registryOrThrow(Registries.STRUCTURE).getOptional(LCWorldgen.CITY);
        if (city.isEmpty()) {
            return false;
        }
        ChunkAccess chunk = region.getChunk(chunkX, chunkZ);
        if (chunk.getReferencesForStructure(city.get()).isEmpty()) {
            // The tile of this chunk was not built (for example a river biome at its start).
            return false;
        }
        Optional<CityPlan> plan = CityPlanner.plan(geometry, region.getSeed(), generator,
                server.getChunkSource().randomState(), region);
        return plan.isPresent() && origin.getY() >= plan.get().baseY() - DEPTH;
    }
}
