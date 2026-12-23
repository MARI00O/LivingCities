package dev.livingcities.city.gen;

import com.mojang.logging.LogUtils;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.ShopKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plans cities: checks the terrain, picks the style from the biomes, lays out districts and plots. Plans are
 * deterministic and cached per region, so all world generation threads share one plan per city.
 */
public final class CityPlanner {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SAMPLES = 7;
    private static final double MAX_WATER = 0.3D;
    private static final Map<Long, Optional<CityPlan>> CACHE = new ConcurrentHashMap<>();

    private CityPlanner() {
    }

    static void clearCache() {
        CACHE.clear();
    }

    /** The plan for a city, or empty if the terrain is unsuitable. Safe to call from any thread. */
    public static Optional<CityPlan> plan(CityGeometry geometry, long worldSeed, ChunkGenerator generator,
                                          RandomState randomState, LevelHeightAccessor heightAccessor) {
        Optional<CityPlan> cached = CACHE.get(geometry.regionKey());
        if (cached != null && (cached.isEmpty() || cached.get().geometry().equals(geometry))) {
            return cached;
        }
        long start = System.nanoTime();
        Optional<CityPlan> plan = Optional.ofNullable(compute(geometry, worldSeed, generator, randomState, heightAccessor));
        Optional<CityPlan> previous = CACHE.putIfAbsent(geometry.regionKey(), plan);
        if (previous == null && plan.isPresent()) {
            LOGGER.debug("Planned city in region {},{} with {} plots in {} ms", geometry.regionX(), geometry.regionZ(),
                    plan.get().plots().size(), (System.nanoTime() - start) / 1_000_000L);
        }
        return previous != null ? previous : plan;
    }

    /** The plan of the city in a region of a loaded level (server thread, for commands). */
    public static Optional<CityPlan> plan(ServerLevel level, int regionX, int regionZ) {
        CityGeometry geometry = CityGeometry.forRegion(level.getSeed(), regionX, regionZ, CityGenSettings.get());
        if (geometry == null) {
            return Optional.empty();
        }
        return plan(geometry, level.getSeed(), level.getChunkSource().getGenerator(),
                level.getChunkSource().randomState(), level);
    }

    // ------------------------------------------------------------------------------------------------ terrain

    private static CityPlan compute(CityGeometry geometry, long worldSeed, ChunkGenerator generator,
                                    RandomState randomState, LevelHeightAccessor heightAccessor) {
        int span = geometry.span();
        int[] land = new int[SAMPLES * SAMPLES];
        int landCount = 0;
        int water = 0;
        int[] styleVotes = new int[CityStyle.values().length];
        int seaLevel = generator.getSeaLevel();
        for (int i = 0; i < SAMPLES; i++) {
            for (int j = 0; j < SAMPLES; j++) {
                int x = geometry.originX() + i * (span - 1) / (SAMPLES - 1);
                int z = geometry.originZ() + j * (span - 1) / (SAMPLES - 1);
                int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState);
                int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState);
                Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x),
                        QuartPos.fromBlock(Math.max(floor, seaLevel)), QuartPos.fromBlock(z), randomState.sampler());
                boolean wet = surface > floor + 1 || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER);
                if (wet) {
                    water++;
                } else {
                    land[landCount++] = floor;
                }
                styleVotes[styleOf(biome).ordinal()]++;
            }
        }
        if (water > MAX_WATER * SAMPLES * SAMPLES || landCount < 4) {
            return null;
        }
        int[] heights = Arrays.copyOf(land, landCount);
        Arrays.sort(heights);
        int low = heights[landCount / 10];
        int high = heights[landCount - 1 - landCount / 10];
        if (high - low > CityGenSettings.get().maxVariation()) {
            return null;
        }
        int baseY = Math.max(heights[landCount / 2] - 1, seaLevel);
        int maxTop = heightAccessor.getMaxBuildHeight() - 12;
        if (baseY + 40 > maxTop) {
            return null;
        }
        CityStyle style = CityStyle.TEMPERATE;
        for (CityStyle candidate : CityStyle.values()) {
            if (styleVotes[candidate.ordinal()] > styleVotes[style.ordinal()]) {
                style = candidate;
            }
        }
        int floorCap = Math.min(geometry.maxFloors(), (maxTop - baseY - 8) / 4);
        if (geometry.modern()) {
            int waterEdges = waterEdges(geometry, generator, randomState, heightAccessor);
            return layoutModern(geometry, geometry.citySeed(worldSeed), baseY, style, floorCap, waterEdges);
        }
        return layout(geometry, geometry.citySeed(worldSeed), baseY, style, floorCap);
    }

    /** Samples per city side when looking for open water next to it. */
    private static final int EDGE_SAMPLES = 9;

    /**
     * Sides of a version 2 city with open water just outside: water columns a little beyond the street grid on at
     * least a third of the side. Those sides get a waterfront promenade.
     */
    private static int waterEdges(CityGeometry geometry, ChunkGenerator generator, RandomState randomState,
                                  LevelHeightAccessor heightAccessor) {
        int mask = 0;
        int span = geometry.span();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int wet = 0;
            for (int k = 0; k < EDGE_SAMPLES; k++) {
                int along = (k + 1) * span / (EDGE_SAMPLES + 1);
                boolean water = false;
                for (int out : new int[]{6, 12, 20}) {
                    int x = switch (side) {
                        case EAST -> geometry.maxX() + out;
                        case WEST -> geometry.originX() - out;
                        default -> geometry.originX() + along;
                    };
                    int z = switch (side) {
                        case SOUTH -> geometry.maxZ() + out;
                        case NORTH -> geometry.originZ() - out;
                        default -> geometry.originZ() + along;
                    };
                    int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, randomState);
                    int surface = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, randomState);
                    water |= surface > floor + 1 && floor < generator.getSeaLevel() - 1;
                }
                if (water) {
                    wet++;
                }
            }
            if (wet * 3 >= EDGE_SAMPLES) {
                mask |= 1 << side.get2DDataValue();
            }
        }
        return mask;
    }

    static CityStyle styleOf(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return CityStyle.TROPICAL;
        }
        if (biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_BADLANDS)) {
            return CityStyle.SAVANNA;
        }
        float temperature = biome.value().getBaseTemperature();
        if (temperature >= 1.5F && !biome.value().hasPrecipitation()) {
            return CityStyle.DESERT;
        }
        if (temperature < 0.2F || biome.is(BiomeTags.IS_TAIGA)) {
            return CityStyle.SNOWY;
        }
        return CityStyle.TEMPERATE;
    }

    // ------------------------------------------------------------------------------------------------ layout

    private record Cell(int x, int z, double distance, double tieBreak) {
    }

    private static CityPlan layout(CityGeometry geometry, long citySeed, int baseY, CityStyle style, int floorCap) {
        RandomSource random = new XoroshiroRandomSource(citySeed);
        int n = geometry.cells();
        double middle = (n - 1) / 2.0D;
        double half = n / 2.0D;
        byte[] districts = new byte[n * n];
        boolean[] used = new boolean[n * n];
        List<Cell> order = new ArrayList<>();
        int industrialSide = random.nextInt(4);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                double d = Math.max(Math.abs(x - middle), Math.abs(z - middle)) / half;
                District district = d <= 0.4D ? District.DOWNTOWN : d <= 0.65D ? District.COMMERCIAL : District.RESIDENTIAL;
                if (district == District.RESIDENTIAL && n >= 6 && isIndustrial(x, z, n, industrialSide)) {
                    district = District.INDUSTRIAL;
                }
                districts[z * n + x] = (byte) district.ordinal();
                order.add(new Cell(x, z, d, random.nextDouble()));
            }
        }
        order.sort(Comparator.comparingDouble(Cell::distance).thenComparingDouble(Cell::tieBreak));

        Planner planner = new Planner(geometry, random, districts, used, floorCap);
        Cell square = order.get(0);
        planner.full(square, PlotType.SQUARE, District.DOWNTOWN, Direction.Plane.HORIZONTAL.getRandomDirection(random), 0);
        planner.full(planner.next(order), PlotType.CITY_HALL, District.DOWNTOWN, null, 3);
        planner.halves(planner.next(order), District.DOWNTOWN, PlotType.BANK, PlotType.HOTEL);
        planner.full(planner.nextOutside(order), PlotType.SCHOOL, District.PUBLIC, null, 2 + random.nextInt(2));
        planner.full(planner.nextOutside(order), PlotType.HOSPITAL, District.PUBLIC, null, 3 + random.nextInt(3));
        planner.halves(planner.nextOutside(order), District.PUBLIC, PlotType.POLICE_STATION, PlotType.FIRE_STATION);

        List<ShopKind> shops = new ArrayList<>(List.of(ShopKind.STREET_SHOPS));
        Collections.shuffle(shops, new java.util.Random(random.nextLong()));
        Cell services = planner.next(order);
        planner.quarters(services, District.COMMERCIAL, new PlotType[]{PlotType.JOB_CENTER, PlotType.REAL_ESTATE_AGENCY,
                PlotType.CAFE, PlotType.SHOP}, new ShopKind[]{null, null, ShopKind.CAFE, shops.remove(0)});
        while (!shops.isEmpty()) {
            Cell cell = planner.next(order);
            PlotType[] types = new PlotType[4];
            ShopKind[] kinds = new ShopKind[4];
            for (int i = 0; i < 4; i++) {
                ShopKind kind = !shops.isEmpty() ? shops.remove(0) : randomShop(random);
                types[i] = kind == ShopKind.CAFE ? PlotType.CAFE : PlotType.SHOP;
                kinds[i] = kind;
            }
            planner.quarters(cell, District.COMMERCIAL, types, kinds);
        }
        Cell gas = planner.nextWithDistrict(order, District.RESIDENTIAL, District.INDUSTRIAL, District.COMMERCIAL);
        // Stage 8: this shop is always the city's furniture store. The random pick is still drawn so plans of cities
        // generated by earlier versions stay the same everywhere else.
        randomShop(random);
        planner.quarters(gas, null, new PlotType[]{PlotType.GAS_STATION, PlotType.HOUSE_LARGE, PlotType.SHOP, PlotType.HOUSE_LARGE},
                new ShopKind[]{ShopKind.GAS_STATION, null, ShopKind.FURNITURE, null});

        boolean park = false;
        for (Cell cell : order) {
            if (used[cell.z * n + cell.x]) {
                continue;
            }
            District district = District.values()[districts[cell.z * n + cell.x]];
            float roll = random.nextFloat();
            switch (district) {
                case DOWNTOWN -> {
                    if (roll < 0.5F) {
                        planner.full(cell, PlotType.SKYSCRAPER, district, null, planner.skyscraperFloors());
                    } else if (roll < 0.8F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else {
                        planner.shopQuarters(cell, district);
                    }
                }
                case COMMERCIAL, PUBLIC -> {
                    if (roll < 0.4F) {
                        planner.shopQuarters(cell, district);
                    } else if (roll < 0.7F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else if (roll < 0.85F) {
                        planner.halves(cell, district, PlotType.PARKING_LOT, PlotType.APARTMENT_BUILDING);
                    } else {
                        planner.full(cell, PlotType.PARK, district, null, 0);
                        park = true;
                    }
                }
                case RESIDENTIAL -> {
                    if (roll < 0.55F || (park && roll < 0.67F)) {
                        planner.rows(cell, district);
                    } else if (roll < 0.70F) {
                        planner.quarters(cell, district, new PlotType[]{PlotType.HOUSE_LARGE, PlotType.HOUSE_LARGE,
                                PlotType.HOUSE_LARGE, PlotType.HOUSE_LARGE}, new ShopKind[4]);
                    } else if (roll < 0.88F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else {
                        planner.full(cell, PlotType.PARK, district, null, 0);
                        park = true;
                    }
                }
                case INDUSTRIAL -> {
                    if (roll < 0.4F) {
                        planner.halves(cell, district, PlotType.WAREHOUSE, PlotType.WAREHOUSE);
                    } else if (roll < 0.75F) {
                        planner.full(cell, PlotType.FACTORY, district, null, 3);
                    } else {
                        planner.halves(cell, district, PlotType.WAREHOUSE, PlotType.PARKING_LOT);
                    }
                }
            }
        }
        if (!park) {
            planner.replaceWithPark(order);
        }

        PlotSpec squarePlot = planner.plots.get(0);
        BlockPos center = new BlockPos(squarePlot.centerX(), baseY + 1, squarePlot.centerZ() + 9);
        int topY = baseY + 16;
        for (PlotSpec plot : planner.plots) {
            topY = Math.max(topY, topOf(plot, baseY));
        }
        return new CityPlan(geometry, citySeed, baseY, style, districts, List.copyOf(planner.plots), center, topY, 0);
    }

    /**
     * Highest block a plot's building can reach. Open spaces with storeys (version 2) carry a landmark tower whose
     * height is given in storeys too.
     */
    public static int topOf(PlotSpec plot, int baseY) {
        return plot.type().isBuilding() || plot.floors() > 0 ? baseY + plot.floors() * 4 + 14 : baseY + 12;
    }

    // ------------------------------------------------------------------------------------------------ layout (v2)

    /**
     * Version 2 layout (Stage 12): the same districts and public buildings as version 1, with a height gradient from
     * the centre to the edge, more mixed downtown blocks (towers on half blocks, pocket parks), fewer parking lots
     * and sometimes a landmark observation tower in a park near downtown.
     */
    private static CityPlan layoutModern(CityGeometry geometry, long citySeed, int baseY, CityStyle style, int floorCap,
                                         int waterEdges) {
        RandomSource random = new XoroshiroRandomSource(citySeed ^ 0x3C6EF372FE94F82BL);
        int n = geometry.cells();
        double middle = (n - 1) / 2.0D;
        double half = n / 2.0D;
        byte[] districts = new byte[n * n];
        boolean[] used = new boolean[n * n];
        List<Cell> order = new ArrayList<>();
        int industrialSide = random.nextInt(4);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                double d = Math.max(Math.abs(x - middle), Math.abs(z - middle)) / half;
                District district = d <= 0.4D ? District.DOWNTOWN : d <= 0.65D ? District.COMMERCIAL : District.RESIDENTIAL;
                if (district == District.RESIDENTIAL && n >= 6 && isIndustrial(x, z, n, industrialSide)) {
                    district = District.INDUSTRIAL;
                }
                districts[z * n + x] = (byte) district.ordinal();
                order.add(new Cell(x, z, d, random.nextDouble()));
            }
        }
        order.sort(Comparator.comparingDouble(Cell::distance).thenComparingDouble(Cell::tieBreak));

        Planner planner = new Planner(geometry, random, districts, used, floorCap);
        planner.modern = true;
        Cell square = order.get(0);
        planner.full(square, PlotType.SQUARE, District.DOWNTOWN, Direction.Plane.HORIZONTAL.getRandomDirection(random), 0);
        planner.full(planner.next(order), PlotType.CITY_HALL, District.DOWNTOWN, null, 3 + random.nextInt(2));
        planner.halves(planner.next(order), District.DOWNTOWN, PlotType.BANK, PlotType.HOTEL);
        planner.full(planner.nextOutside(order), PlotType.SCHOOL, District.PUBLIC, null, 2 + random.nextInt(2));
        planner.full(planner.nextOutside(order), PlotType.HOSPITAL, District.PUBLIC, null, 4 + random.nextInt(3));
        planner.halves(planner.nextOutside(order), District.PUBLIC, PlotType.POLICE_STATION, PlotType.FIRE_STATION);

        List<ShopKind> shops = new ArrayList<>(List.of(ShopKind.STREET_SHOPS));
        Collections.shuffle(shops, new java.util.Random(random.nextLong()));
        Cell services = planner.next(order);
        planner.quarters(services, District.COMMERCIAL, new PlotType[]{PlotType.JOB_CENTER, PlotType.REAL_ESTATE_AGENCY,
                PlotType.CAFE, PlotType.SHOP}, new ShopKind[]{null, null, ShopKind.CAFE, shops.remove(0)});
        while (!shops.isEmpty()) {
            Cell cell = planner.next(order);
            PlotType[] types = new PlotType[4];
            ShopKind[] kinds = new ShopKind[4];
            for (int i = 0; i < 4; i++) {
                ShopKind kind = !shops.isEmpty() ? shops.remove(0) : randomShop(random);
                types[i] = kind == ShopKind.CAFE ? PlotType.CAFE : PlotType.SHOP;
                kinds[i] = kind;
            }
            planner.quarters(cell, District.COMMERCIAL, types, kinds);
        }
        Cell gas = planner.nextWithDistrict(order, District.RESIDENTIAL, District.INDUSTRIAL, District.COMMERCIAL);
        planner.quarters(gas, null, new PlotType[]{PlotType.GAS_STATION, PlotType.HOUSE_LARGE, PlotType.SHOP, PlotType.HOUSE_LARGE},
                new ShopKind[]{ShopKind.GAS_STATION, null, ShopKind.FURNITURE, null});

        // the landmark: an observation tower in a park on the edge of downtown
        if (random.nextFloat() < 0.45F) {
            for (Cell cell : order) {
                if (!used[cell.z * n + cell.x] && cell.distance > 0.3D) {
                    int levels = Mth.clamp(floorCap * 4 / 5, 8, 22);
                    planner.landmark(cell, levels);
                    break;
                }
            }
        }

        boolean park = false;
        for (Cell cell : order) {
            if (used[cell.z * n + cell.x]) {
                continue;
            }
            District district = District.values()[districts[cell.z * n + cell.x]];
            float roll = random.nextFloat();
            switch (district) {
                case DOWNTOWN -> {
                    if (roll < 0.38F) {
                        planner.full(cell, PlotType.SKYSCRAPER, district, null, 0);
                    } else if (roll < 0.58F) {
                        planner.halves(cell, district, PlotType.SKYSCRAPER, PlotType.APARTMENT_BUILDING);
                    } else if (roll < 0.78F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else if (roll < 0.9F) {
                        planner.shopQuarters(cell, district);
                    } else {
                        planner.halves(cell, district, PlotType.PARK, PlotType.SKYSCRAPER);
                        park = true;
                    }
                }
                case COMMERCIAL, PUBLIC -> {
                    if (roll < 0.36F) {
                        planner.shopQuarters(cell, district);
                    } else if (roll < 0.68F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else if (roll < 0.78F) {
                        planner.halves(cell, district, PlotType.PARKING_LOT, PlotType.APARTMENT_BUILDING);
                    } else if (roll < 0.88F) {
                        planner.halves(cell, district, PlotType.PARK, PlotType.APARTMENT_BUILDING);
                        park = true;
                    } else {
                        planner.full(cell, PlotType.PARK, district, null, 0);
                        park = true;
                    }
                }
                case RESIDENTIAL -> {
                    if (roll < 0.5F || (park && roll < 0.6F)) {
                        planner.rows(cell, district);
                    } else if (roll < 0.66F) {
                        planner.quarters(cell, district, new PlotType[]{PlotType.HOUSE_LARGE, PlotType.HOUSE_LARGE,
                                PlotType.HOUSE_LARGE, PlotType.HOUSE_LARGE}, new ShopKind[4]);
                    } else if (roll < 0.86F) {
                        planner.halves(cell, district, PlotType.APARTMENT_BUILDING, PlotType.APARTMENT_BUILDING);
                    } else {
                        planner.full(cell, PlotType.PARK, district, null, 0);
                        park = true;
                    }
                }
                case INDUSTRIAL -> {
                    if (roll < 0.4F) {
                        planner.halves(cell, district, PlotType.WAREHOUSE, PlotType.WAREHOUSE);
                    } else if (roll < 0.75F) {
                        planner.full(cell, PlotType.FACTORY, district, null, 3);
                    } else {
                        planner.halves(cell, district, PlotType.WAREHOUSE, PlotType.PARKING_LOT);
                    }
                }
            }
        }
        if (!park) {
            planner.replaceWithPark(order);
        }

        PlotSpec squarePlot = planner.plots.get(0);
        BlockPos center = new BlockPos(squarePlot.centerX(), baseY + 1, squarePlot.centerZ() + 9);
        int topY = baseY + 16;
        for (PlotSpec plot : planner.plots) {
            topY = Math.max(topY, topOf(plot, baseY));
        }
        return new CityPlan(geometry, citySeed, baseY, style, districts, List.copyOf(planner.plots), center, topY, waterEdges);
    }

    private static boolean isIndustrial(int x, int z, int n, int side) {
        double middle = (n - 1) / 2.0D;
        int band = n >= 10 ? 2 : 1;
        return switch (side) {
            case 0 -> z < band && Math.abs(x - middle) <= n / 3.0D;
            case 1 -> x >= n - band && Math.abs(z - middle) <= n / 3.0D;
            case 2 -> z >= n - band && Math.abs(x - middle) <= n / 3.0D;
            default -> x < band && Math.abs(z - middle) <= n / 3.0D;
        };
    }

    private static ShopKind randomShop(RandomSource random) {
        return random.nextInt(5) == 0 ? ShopKind.CAFE : ShopKind.STREET_SHOPS[random.nextInt(ShopKind.STREET_SHOPS.length)];
    }

    /** Mutable helper that turns city blocks into plots. */
    private static final class Planner {
        private final CityGeometry geometry;
        private final RandomSource random;
        private final byte[] districts;
        private final boolean[] used;
        private final int floorCap;
        private final List<PlotSpec> plots = new ArrayList<>();
        private Cell lastFull;
        /** Version 2 rules (height gradient). */
        boolean modern;
        /** Distance of the block being planned from the centre (0 centre, 1 edge). */
        private double distance;

        Planner(CityGeometry geometry, RandomSource random, byte[] districts, boolean[] used, int floorCap) {
            this.geometry = geometry;
            this.random = random;
            this.districts = districts;
            this.used = used;
            this.floorCap = floorCap;
        }

        private int index(Cell cell) {
            return cell.z * geometry.cells() + cell.x;
        }

        Cell next(List<Cell> order) {
            for (Cell cell : order) {
                if (!used[index(cell)]) {
                    return cell;
                }
            }
            throw new IllegalStateException("City has too few blocks");
        }

        /** The nearest free block outside downtown (falls back to any free block). */
        Cell nextOutside(List<Cell> order) {
            for (Cell cell : order) {
                if (!used[index(cell)] && districts[index(cell)] != District.DOWNTOWN.ordinal()) {
                    return cell;
                }
            }
            return next(order);
        }

        Cell nextWithDistrict(List<Cell> order, District... wanted) {
            for (District district : wanted) {
                for (Cell cell : order) {
                    if (!used[index(cell)] && districts[index(cell)] == district.ordinal()) {
                        return cell;
                    }
                }
            }
            return next(order);
        }

        void replaceWithPark(List<Cell> order) {
            for (int i = order.size() - 1; i >= 0; i--) {
                Cell cell = order.get(i);
                if (districts[index(cell)] == District.RESIDENTIAL.ordinal()) {
                    int cellMinX = geometry.cellMinX(cell.x);
                    int cellMinZ = geometry.cellMinZ(cell.z);
                    List<PlotSpec> kept = new ArrayList<>();
                    for (PlotSpec plot : plots) {
                        if (plot.minX() < cellMinX || plot.minX() > cellMinX + CityGeometry.CELL
                                || plot.minZ() < cellMinZ || plot.minZ() > cellMinZ + CityGeometry.CELL) {
                            kept.add(plot);
                        }
                    }
                    plots.clear();
                    for (PlotSpec plot : kept) {
                        add(plot.type(), plot.district(), plot.minX(), plot.minZ(), plot.maxX(), plot.maxZ(),
                                plot.facing(), plot.floors(), plot.variant(), plot.shop());
                    }
                    full(cell, PlotType.PARK, District.RESIDENTIAL, null, 0);
                    return;
                }
            }
        }

        private void claim(Cell cell, District district) {
            used[index(cell)] = true;
            if (district != null) {
                districts[index(cell)] = (byte) district.ordinal();
            }
        }

        private District districtOf(Cell cell) {
            return District.values()[districts[index(cell)]];
        }

        private void add(PlotType type, District district, int minX, int minZ, int maxX, int maxZ, Direction facing,
                         int floors, long variant, ShopKind shop) {
            plots.add(new PlotSpec(plots.size(), type, district, minX, minZ, maxX, maxZ, facing, floors, variant, shop));
        }

        /** Adds a plot given in cell-local coordinates of a north/south oriented layout; {@code ew} turns it. */
        private void local(Cell cell, boolean ew, int a0, int b0, int a1, int b1, Direction facing, PlotType type,
                           District district, int floors, ShopKind shop) {
            distance = cell.distance;
            int x0 = geometry.cellMinX(cell.x);
            int z0 = geometry.cellMinZ(cell.z);
            Direction face = facing;
            if (ew) {
                int t0 = a0;
                int t1 = a1;
                a0 = b0;
                a1 = b1;
                b0 = t0;
                b1 = t1;
                face = facing == Direction.NORTH ? Direction.WEST : facing == Direction.SOUTH ? Direction.EAST : facing;
            }
            add(type, district, x0 + a0, z0 + b0, x0 + a1, z0 + b1, face, floors(type, district, floors), random.nextLong(), shop);
        }

        void full(Cell cell, PlotType type, District district, Direction facing, int floors) {
            claim(cell, district);
            Direction face = facing != null ? facing : Direction.Plane.HORIZONTAL.getRandomDirection(random);
            if (type == PlotType.CITY_HALL && lastFull != null) {
                face = facingTowards(cell, lastFull);
            }
            local(cell, false, 0, 0, CityGeometry.CELL - 1, CityGeometry.CELL - 1, face, type, districtOf(cell), floors, null);
            if (type == PlotType.SQUARE) {
                lastFull = cell;
            }
        }

        private Direction facingTowards(Cell from, Cell to) {
            int dx = to.x - from.x;
            int dz = to.z - from.z;
            if (Math.abs(dx) >= Math.abs(dz) && dx != 0) {
                return dx > 0 ? Direction.EAST : Direction.WEST;
            }
            return dz > 0 ? Direction.SOUTH : Direction.NORTH;
        }

        void halves(Cell cell, District district, PlotType first, PlotType second) {
            claim(cell, district);
            boolean ew = random.nextBoolean();
            int half = CityGeometry.CELL / 2;
            District d = districtOf(cell);
            local(cell, ew, 0, 0, CityGeometry.CELL - 1, half - 1, Direction.NORTH, first, d, 0, null);
            local(cell, ew, 0, half + 1, CityGeometry.CELL - 1, CityGeometry.CELL - 1, Direction.SOUTH, second, d, 0, null);
        }

        void quarters(Cell cell, District district, PlotType[] types, ShopKind[] shops) {
            claim(cell, district);
            boolean ew = random.nextBoolean();
            int half = CityGeometry.CELL / 2;
            int last = CityGeometry.CELL - 1;
            District d = districtOf(cell);
            local(cell, ew, 0, 0, half - 1, half - 1, Direction.NORTH, types[0], d, 0, shops[0]);
            local(cell, ew, half + 1, 0, last, half - 1, Direction.NORTH, types[1], d, 0, shops[1]);
            local(cell, ew, 0, half + 1, half - 1, last, Direction.SOUTH, types[2], d, 0, shops[2]);
            local(cell, ew, half + 1, half + 1, last, last, Direction.SOUTH, types[3], d, 0, shops[3]);
        }

        void shopQuarters(Cell cell, District district) {
            PlotType[] types = new PlotType[4];
            ShopKind[] kinds = new ShopKind[4];
            for (int i = 0; i < 4; i++) {
                ShopKind kind = randomShop(random);
                types[i] = kind == ShopKind.CAFE ? PlotType.CAFE : PlotType.SHOP;
                kinds[i] = kind;
            }
            quarters(cell, district, types, kinds);
        }

        void rows(Cell cell, District district) {
            claim(cell, district);
            boolean ew = random.nextBoolean();
            int half = CityGeometry.CELL / 2;
            int last = CityGeometry.CELL - 1;
            District d = districtOf(cell);
            int[] starts = {0, 12, 24};
            int[] ends = {11, 23, last};
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < 3; i++) {
                    PlotType type = random.nextInt(3) == 0 ? PlotType.HOUSE_SMALL : PlotType.HOUSE_MEDIUM;
                    if (side == 0) {
                        local(cell, ew, starts[i], 0, ends[i], half - 1, Direction.NORTH, type, d, 0, null);
                    } else {
                        local(cell, ew, starts[i], half + 1, ends[i], last, Direction.SOUTH, type, d, 0, null);
                    }
                }
            }
        }

        int skyscraperFloors() {
            int min = Math.max(12, floorCap * 2 / 3);
            return Math.min(floorCap, min + random.nextInt(Math.max(1, floorCap - min + 1)));
        }

        /** A park block with the landmark tower; {@code levels} is the tower height in storeys. */
        void landmark(Cell cell, int levels) {
            claim(cell, null);
            distance = cell.distance;
            Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int x0 = geometry.cellMinX(cell.x);
            int z0 = geometry.cellMinZ(cell.z);
            add(PlotType.PARK, districtOf(cell), x0, z0, x0 + CityGeometry.CELL - 1, z0 + CityGeometry.CELL - 1, face,
                    levels, random.nextLong(), null);
        }

        /**
         * Version 2 storeys: tall in the centre, lower towards the edge (with some spread), so the skyline rises
         * towards downtown.
         */
        private int modernFloors(PlotType type, District district, int requested) {
            double centre = 1.0D - Mth.clamp(distance, 0.0D, 1.0D);
            int floors = switch (type) {
                case HOUSE_SMALL -> 1;
                case HOUSE_MEDIUM, HOUSE_LARGE, POLICE_STATION, FIRE_STATION, JOB_CENTER -> 2;
                case REAL_ESTATE_AGENCY -> 1 + random.nextInt(2);
                case BANK -> 3 + random.nextInt(2);
                case SHOP, CAFE, GAS_STATION -> 1;
                case WAREHOUSE -> 2;
                case HOTEL -> 6 + (int) Math.round(centre * 6) + random.nextInt(3);
                case SKYSCRAPER -> {
                    int top = Math.max(12, floorCap);
                    int low = Math.max(10, floorCap / 2);
                    yield (int) Math.round(low + (top - low) * Mth.clamp((centre - 0.55D) / 0.45D, 0.0D, 1.0D))
                            - random.nextInt(4);
                }
                case APARTMENT_BUILDING -> switch (district) {
                    case DOWNTOWN -> 9 + (int) Math.round(centre * 8) + random.nextInt(4);
                    case COMMERCIAL, PUBLIC -> 5 + (int) Math.round(centre * 4) + random.nextInt(3);
                    default -> 4 + random.nextInt(3);
                };
                case PARK, SQUARE, PARKING_LOT -> 0;
                default -> Math.max(1, requested);
            };
            if (requested > 0) {
                floors = requested;
            }
            if (type == PlotType.APARTMENT_BUILDING) {
                floors = Mth.clamp(floors, 4, 20);
            }
            if (type == PlotType.SKYSCRAPER) {
                floors = Math.max(8, floors);
            }
            return type.isBuilding() ? Math.max(1, Math.min(floors, floorCap)) : 0;
        }

        /** Storeys for a plot; {@code requested} > 0 is used as is (capped). */
        private int floors(PlotType type, District district, int requested) {
            if (modern) {
                return modernFloors(type, district, requested);
            }
            int floors = switch (type) {
                case HOUSE_SMALL -> 1;
                case HOUSE_MEDIUM, HOUSE_LARGE, POLICE_STATION, FIRE_STATION, JOB_CENTER -> 2;
                case REAL_ESTATE_AGENCY, BANK -> 1 + random.nextInt(2) + (type == PlotType.BANK ? 1 : 0);
                case SHOP, CAFE, GAS_STATION -> 1;
                case WAREHOUSE -> 2;
                case HOTEL -> 4 + random.nextInt(5);
                case APARTMENT_BUILDING -> switch (district) {
                    case DOWNTOWN -> 10 + random.nextInt(11);
                    case COMMERCIAL, PUBLIC -> 6 + random.nextInt(7);
                    default -> 5 + random.nextInt(4);
                };
                case PARK, SQUARE, PARKING_LOT -> 0;
                default -> Math.max(1, requested);
            };
            if (requested > 0) {
                floors = requested;
            }
            if (type == PlotType.APARTMENT_BUILDING) {
                floors = Mth.clamp(floors, 5, 20);
            }
            return type.isBuilding() ? Math.max(1, Math.min(floors, floorCap)) : 0;
        }
    }
}
