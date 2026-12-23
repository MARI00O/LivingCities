package dev.livingcities.city.gen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * Places cities: at most one per region (see {@link CityGenSettings#regionChunks()}), with a structure start in the
 * middle chunk of every tile of the city. Extends the random spread placement so that {@code /locate structure} and
 * the "exclusion zone" of other structure sets (villages) work with cities.
 */
public final class CityPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<CityPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            placementCodec(instance).apply(instance, CityPlacement::new));

    public CityPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt,
                         Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, 2, 1, RandomSpreadType.LINEAR);
    }

    /** The region size; {@code /locate} steps through the world one region at a time. */
    @Override
    public int spacing() {
        return CityGenSettings.get().regionChunks();
    }

    @Override
    public int separation() {
        return 0;
    }

    /** The centre tile of the region's city (checked by {@code /locate}). */
    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        CityGenSettings settings = CityGenSettings.get();
        CityGeometry geometry = CityGeometry.forChunk(seed, chunkX, chunkZ, settings);
        if (geometry == null) {
            int region = settings.regionChunks();
            return new ChunkPos(Math.floorDiv(chunkX, region) * region, Math.floorDiv(chunkZ, region) * region);
        }
        int middle = geometry.tiles() / 2;
        return geometry.tileStartChunk(middle, middle);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        CityGeometry geometry = CityGeometry.forChunk(state.getLevelSeed(), chunkX, chunkZ, CityGenSettings.get());
        return geometry != null && geometry.tileAtStartChunk(chunkX, chunkZ) != null;
    }

    /** Skips regions without a city before any expensive check. */
    @Override
    public boolean applyAdditionalChunkRestrictions(int chunkX, int chunkZ, long seed) {
        return CityGeometry.forChunk(seed, chunkX, chunkZ, CityGenSettings.get()) != null;
    }

    /** {@code /locate} reports the city centre instead of the tile chunk. */
    @Override
    public BlockPos getLocatePos(ChunkPos chunkPos) {
        CityGenSettings settings = CityGenSettings.get();
        CityGeometry geometry = CityGeometry.forChunk(settings.seed(), chunkPos.x, chunkPos.z, settings);
        if (geometry == null) {
            return super.getLocatePos(chunkPos);
        }
        return new BlockPos(geometry.centerX(), 0, geometry.centerZ());
    }

    @Override
    public StructurePlacementType<?> type() {
        return LCWorldgen.CITY_PLACEMENT.get();
    }
}
