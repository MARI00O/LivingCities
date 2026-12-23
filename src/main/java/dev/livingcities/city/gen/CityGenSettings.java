package dev.livingcities.city.gen;

import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.CitySavedData;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.world.level.ChunkPos;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Immutable snapshot of the city generation settings, readable from world generation threads.
 * <p>
 * The server thread installs a snapshot when the overworld loads (and refreshes it whenever a city is registered);
 * world generation code only ever reads the current snapshot. Cities that already exist keep the size and floor limit
 * they were planned with, so changing the config only affects cities in regions nobody has visited yet.
 *
 * @param seed            world seed
 * @param enabled         whether new cities are generated
 * @param regionChunks    side length of a city region in chunks (fixed per world)
 * @param chance          chance that a region contains a city
 * @param size            side length of new cities in blocks
 * @param minDistance     minimum distance between the world origin and a city centre
 * @param maxFloors       floor limit of new cities
 * @param maxVariation    allowed ground height variation
 * @param known           planning parameters of registered cities by region key
 */
public record CityGenSettings(long seed, boolean enabled, int regionChunks, double chance, int size, int minDistance, int maxFloors,
                              int maxVariation, Map<Long, Known> known) {
    /** Free border inside a region around the city, in blocks. Keeps neighbouring cities at least twice this apart. */
    public static final int REGION_MARGIN = 128;

    /** Settings used before a world is loaded and on clients: no cities. */
    public static final CityGenSettings DISABLED = new CityGenSettings(0L, false, 64, 0.0D, 400, 0, 24, 28,
            new ConcurrentHashMap<>());

    private static volatile CityGenSettings current = DISABLED;

    /** Planning parameters an existing city was created with. */
    public record Known(int size, int maxFloors, int genVersion) {
    }

    public static CityGenSettings get() {
        return current;
    }

    /** The region side length needed for a city of {@code sizeBlocks}. */
    public static int requiredRegionChunks(int sizeBlocks) {
        return (sizeBlocks + 2 * REGION_MARGIN + 15) / 16;
    }

    /** Builds and installs the snapshot for a loaded world (server thread). Locks the region size on first use. */
    public static CityGenSettings install(CitySavedData data, long seed) {
        LCGameplayConfig.City config = LCGameplayConfig.CITY;
        int size = config.sizeBlocks.get();
        if (data.regionChunks() <= 0) {
            data.setRegionChunks(Math.max(config.regionSizeChunks.get(), requiredRegionChunks(size)));
        }
        int regionChunks = data.regionChunks();
        int maxSize = regionChunks * 16 - 2 * REGION_MARGIN;
        Map<Long, Known> known = new ConcurrentHashMap<>();
        for (CityRecord city : data.cities()) {
            known.put(ChunkPos.asLong(city.regionX(), city.regionZ()), new Known(city.size(), city.maxFloors(), Math.max(1, city.genVersion())));
        }
        CityGenSettings settings = new CityGenSettings(seed, config.enabled.get(), regionChunks, config.generationChance.get(),
                Math.min(size, maxSize), config.minDistanceFromSpawn.get(), config.maxBuildingFloors.get(),
                config.maxTerrainVariation.get(), known);
        current = settings;
        return settings;
    }

    /** Removes the snapshot when the server stops. */
    public static void clear() {
        current = DISABLED;
        CityPlanner.clearCache();
    }

    /** Records the parameters of a newly registered city in the current snapshot. */
    public void remember(int regionX, int regionZ, int citySize, int cityMaxFloors, int genVersion) {
        known.put(ChunkPos.asLong(regionX, regionZ), new Known(citySize, cityMaxFloors, genVersion));
    }

    public Known knownAt(int regionX, int regionZ) {
        return known.get(ChunkPos.asLong(regionX, regionZ));
    }
}
