package dev.livingcities.city.gen;

import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/**
 * Where a city lies and how its street grid is laid out. A pure function of the world seed, the region and the city
 * parameters, so every thread computes the same answer without shared state.
 * <p>
 * The grid has {@code cells × cells} city blocks separated by streets {@link #STREET} blocks wide, repeating every
 * {@link #PITCH} blocks, with streets on all four edges. The city is split into tiles of {@link #TILE_CELLS}² city
 * blocks; every tile is its own structure start (in the tile's middle chunk), so no start has to reach further than
 * the 8 chunks Minecraft allows. Tile borders run along street lines, so no building crosses a tile border.
 *
 * @param regionX   city region x
 * @param regionZ   city region z
 * @param originX   west edge of the street grid
 * @param originZ   north edge of the street grid
 * @param cells     city blocks per side
 * @param maxFloors floor limit the city is planned with
 */
public record CityGeometry(int regionX, int regionZ, int originX, int originZ, int cells, int maxFloors, int genVersion) {
    public static final int PITCH = 48;
    public static final int STREET = 11;
    /** Side length of the area between two streets. */
    public static final int CELL = PITCH - STREET;
    public static final int TILE_CELLS = 3;
    public static final int TILE_BLOCKS = TILE_CELLS * PITCH;
    public static final int TILE_CHUNKS = TILE_BLOCKS / 16;
    /** Width of the band outside the city where the ground is blended into the natural terrain. */
    public static final int BLEND = 16;
    public static final int MIN_CELLS = 5;

    private static final long CHANCE_SALT = 0x5DEECE66DL;
    private static final long OFFSET_SALT = 0x2545F4914F6CDD1DL;

    /**
     * The city of a region, or {@code null} if the region has none (disabled, unlucky, too close to spawn).
     * Terrain is checked later by the planner.
     */
    @Nullable
    public static CityGeometry forRegion(long seed, int regionX, int regionZ, CityGenSettings settings) {
        CityGenSettings.Known known = settings.knownAt(regionX, regionZ);
        int size;
        int floors;
        int version = CityRegistration.GEN_VERSION;
        if (known != null) {
            size = known.size();
            floors = known.maxFloors();
            version = known.genVersion();
        } else {
            if (!settings.enabled() || settings.chance() <= 0.0D) {
                return null;
            }
            if (unit(mix(seed, regionX, regionZ, CHANCE_SALT)) >= settings.chance()) {
                return null;
            }
            size = settings.size();
            floors = settings.maxFloors();
        }
        int regionBlocks = settings.regionChunks() * 16;
        int maxCells = (regionBlocks - 2 * CityGenSettings.REGION_MARGIN - STREET) / PITCH;
        int cells = Mth.clamp((size - STREET) / PITCH, MIN_CELLS, Math.max(MIN_CELLS, maxCells));
        int span = cells * PITCH + STREET;
        int freeChunks = Math.max(0, (regionBlocks - 2 * CityGenSettings.REGION_MARGIN - span) / 16);
        long offsets = mix(seed, regionX, regionZ, OFFSET_SALT);
        int offsetX = (int) Math.floorMod(offsets, freeChunks + 1L);
        int offsetZ = (int) Math.floorMod(offsets >>> 32, freeChunks + 1L);
        int originX = regionX * regionBlocks + CityGenSettings.REGION_MARGIN + offsetX * 16;
        int originZ = regionZ * regionBlocks + CityGenSettings.REGION_MARGIN + offsetZ * 16;
        CityGeometry geometry = new CityGeometry(regionX, regionZ, originX, originZ, cells, floors, version);
        if (known == null) {
            double dx = geometry.centerX();
            double dz = geometry.centerZ();
            if (dx * dx + dz * dz < (double) settings.minDistance() * settings.minDistance()) {
                return null;
            }
        }
        return geometry;
    }

    /** The city of the region containing the chunk, or {@code null}. */
    @Nullable
    public static CityGeometry forChunk(long seed, int chunkX, int chunkZ, CityGenSettings settings) {
        return forRegion(seed, Math.floorDiv(chunkX, settings.regionChunks()), Math.floorDiv(chunkZ, settings.regionChunks()), settings);
    }

    /** Whether the city uses the modern architecture of generator version 2 (Stage 12). */
    public boolean modern() {
        return genVersion >= 2;
    }

    /** Whether rooms get the richer furnishing of generator version 3 (Stage 13). */
    public boolean richInteriors() {
        return genVersion >= 3;
    }

    public long regionKey() {
        return ChunkPos.asLong(regionX, regionZ);
    }

    /** Side length of the street grid in blocks. */
    public int span() {
        return cells * PITCH + STREET;
    }

    public int maxX() {
        return originX + span() - 1;
    }

    public int maxZ() {
        return originZ + span() - 1;
    }

    public int centerX() {
        return originX + span() / 2;
    }

    public int centerZ() {
        return originZ + span() / 2;
    }

    public boolean contains(int x, int z) {
        return x >= originX && x <= maxX() && z >= originZ && z <= maxZ();
    }

    /** Tiles per side. */
    public int tiles() {
        return (cells + TILE_CELLS - 1) / TILE_CELLS;
    }

    /** Chunk holding the structure start of a tile. */
    public ChunkPos tileStartChunk(int tileX, int tileZ) {
        return new ChunkPos((originX >> 4) + tileX * TILE_CHUNKS + TILE_CHUNKS / 2,
                (originZ >> 4) + tileZ * TILE_CHUNKS + TILE_CHUNKS / 2);
    }

    /** The tile whose structure start is in the chunk, as {@code {tileX, tileZ}}, or {@code null}. */
    @Nullable
    public int[] tileAtStartChunk(int chunkX, int chunkZ) {
        int dx = chunkX - (originX >> 4) - TILE_CHUNKS / 2;
        int dz = chunkZ - (originZ >> 4) - TILE_CHUNKS / 2;
        if (dx < 0 || dz < 0 || dx % TILE_CHUNKS != 0 || dz % TILE_CHUNKS != 0) {
            return null;
        }
        int tileX = dx / TILE_CHUNKS;
        int tileZ = dz / TILE_CHUNKS;
        return tileX < tiles() && tileZ < tiles() ? new int[]{tileX, tileZ} : null;
    }

    /** West edge of a tile (the first street line of the tile). */
    public int tileMinX(int tileX) {
        return originX + tileX * TILE_BLOCKS;
    }

    public int tileMinZ(int tileZ) {
        return originZ + tileZ * TILE_BLOCKS;
    }

    /** East edge of a tile; the last tile also holds the city's closing street. */
    public int tileMaxX(int tileX) {
        return tileX == tiles() - 1 ? maxX() : tileMinX(tileX) + TILE_BLOCKS - 1;
    }

    public int tileMaxZ(int tileZ) {
        return tileZ == tiles() - 1 ? maxZ() : tileMinZ(tileZ) + TILE_BLOCKS - 1;
    }

    /** West edge of the area of city block column {@code cellX} (just inside the sidewalk). */
    public int cellMinX(int cellX) {
        return originX + cellX * PITCH + STREET;
    }

    public int cellMinZ(int cellZ) {
        return originZ + cellZ * PITCH + STREET;
    }

    /** Offset of the position across the nearest street line along x (0..PITCH-1); below {@link #STREET} is street. */
    public int streetOffsetX(int x) {
        return Math.floorMod(x - originX, PITCH);
    }

    public int streetOffsetZ(int z) {
        return Math.floorMod(z - originZ, PITCH);
    }

    /** Index of the street line west of (or at) x. */
    public int lineX(int x) {
        return Math.floorDiv(x - originX, PITCH);
    }

    public int lineZ(int z) {
        return Math.floorDiv(z - originZ, PITCH);
    }

    /** Seed for everything random about this city. */
    public long citySeed(long worldSeed) {
        return mix(worldSeed, regionX, regionZ, 0x9E3779B97F4A7C15L);
    }

    static long mix(long seed, int x, int z, long salt) {
        long h = seed ^ salt;
        h ^= (long) x * 0x9E3779B97F4A7C15L;
        h = Long.rotateLeft(h, 31) * 0xBF58476D1CE4E5B9L;
        h ^= (long) z * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 27) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        h *= 0xD6E8FEB86659FD93L;
        return h ^ (h >>> 32);
    }

    static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }
}
