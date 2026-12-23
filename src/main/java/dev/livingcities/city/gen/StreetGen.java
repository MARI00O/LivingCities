package dev.livingcities.city.gen;

import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.content.street.CurbBlock;
import dev.livingcities.content.street.RoadMarkingBlock;
import dev.livingcities.content.street.StreetFurnitureBlock;
import dev.livingcities.content.street.TrafficLightBlock;
import dev.livingcities.content.street.TrashBinBlock;
import dev.livingcities.economy.atm.AtmBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Ground work of one city tile in one chunk: levels the terrain to the city's ground height (blending the edge into
 * the landscape), fills the city blocks with ground and lays the streets with sidewalks, curbs, lane lines,
 * crosswalks, street lamps, traffic lights, bus stops, bins, hydrants and street ATMs.
 * <p>
 * Street cross-section ({@code s} = offset across the street, 0..10): sidewalk 0 and 10, curb 1 and 9, road 2..8
 * with a dashed yellow centre line at 5. Everything is decided per column from the city seed, so neighbouring chunks
 * agree without sharing state.
 */
public final class StreetGen {
    private static final int W = CityGeometry.STREET;
    private static final int P = CityGeometry.PITCH;

    private StreetGen() {
    }

    public static void generate(WorldGenLevel level, CityPlan plan, BoundingBox chunkBox, BoundingBox tileBox) {
        int minX = Math.max(chunkBox.minX(), tileBox.minX());
        int maxX = Math.min(chunkBox.maxX(), tileBox.maxX());
        int minZ = Math.max(chunkBox.minZ(), tileBox.minZ());
        int maxZ = Math.min(chunkBox.maxZ(), tileBox.maxZ());
        if (minX > maxX || minZ > maxZ) {
            return;
        }
        ChunkAccess chunk = level.getChunk(minX >> 4, minZ >> 4);
        Writer writer = new Writer(level, chunkBox);
        BlockState ground = groundOf(plan.style());
        CityGeometry g = plan.geometry();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int solidTop = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                int surfaceTop = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
                if (g.contains(x, z)) {
                    level(writer, x, z, plan.baseY(), solidTop, surfaceTop, ground);
                    clearStray(writer, x, z, plan.baseY(), Math.max(solidTop, surfaceTop));
                    if (plan.modern()) {
                        ModernStreets.surface(writer, plan, x, z);
                    } else {
                        surface(writer, plan, x, z);
                    }
                } else {
                    int outside = Math.max(Math.max(g.originX() - x, x - g.maxX()), Math.max(g.originZ() - z, z - g.maxZ()));
                    float t = Mth.clamp(outside / (float) (CityGeometry.BLEND + 1), 0.0F, 1.0F);
                    float smooth = t * t * (3.0F - 2.0F * t);
                    int natural = Math.max(solidTop, level.getSeaLevel() - 1);
                    int target = Math.round(Mth.lerp(smooth, plan.baseY(), natural));
                    if (plan.modern() && ModernStreets.promenade(writer, plan, x, z, solidTop, surfaceTop)) {
                        continue;
                    }
                    if (plan.modern() && solidTop < level.getSeaLevel() - 1 && ModernStreets.waterSide(plan, x, z)) {
                        // beyond a promenade the water stays open, so the quay faces it
                        continue;
                    }
                    if (solidTop < level.getSeaLevel() - 1 && target < level.getSeaLevel()) {
                        continue;
                    }
                    level(writer, x, z, target, solidTop, surfaceTop, ground);
                }
            }
        }
    }

    static BlockState groundOf(CityStyle style) {
        return style == CityStyle.DESERT ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
    }

    /** Makes {@code top} the highest solid block of the column: clears above, fills below. */
    static void level(Writer w, int x, int z, int top, int solidTop, int surfaceTop, BlockState ground) {
        for (int y = Math.max(solidTop, surfaceTop); y > top; y--) {
            w.clear(x, y, z);
        }
        for (int y = Math.min(solidTop, top - 1) + 1; y < top; y++) {
            w.set(x, y, z, y < top - 3 ? Blocks.STONE.defaultBlockState() : Blocks.DIRT.defaultBlockState());
        }
        if (top - 1 > solidTop || solidTop >= top) {
            w.set(x, top - 1, z, Blocks.DIRT.defaultBlockState());
        }
        w.set(x, top, z, ground);
    }

    /** How far above the old surface stray plants and leaves are searched for. */
    private static final int STRAY_SCAN = 48;

    /**
     * Removes natural plants, leaves and logs left floating above the city ground: features of neighbouring chunks
     * may have written them at the old (higher) terrain level before this chunk was flattened, and the world
     * generation heightmaps do not always include them. City blocks are placed after this, so nothing of the city
     * is touched (city leaves are persistent anyway).
     */
    private static void clearStray(Writer w, int x, int z, int top, int oldSurface) {
        int maxY = Math.max(top, oldSurface) + STRAY_SCAN;
        for (int y = top + 1; y <= maxY; y++) {
            w.clearIf(x, y, z, StreetGen::isStray);
        }
    }

    static boolean isStray(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
            return !state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT);
        }
        return state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.FLOWERS)
                || state.is(net.minecraft.tags.BlockTags.SAPLINGS) || state.is(net.minecraft.tags.BlockTags.CAVE_VINES)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.VINE)
                || state.is(Blocks.COCOA) || state.is(Blocks.BAMBOO) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.GLOW_LICHEN) || state.is(Blocks.HANGING_ROOTS) || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.SNOW) || state.is(Blocks.CACTUS) || state.is(Blocks.SUGAR_CANE)
                || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.PUMPKIN)
                || state.is(Blocks.MELON) || state.is(Blocks.BEE_NEST) || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    // ---------------------------------------------------------------------------------- street surface

    private static void surface(Writer w, CityPlan plan, int x, int z) {
        CityGeometry g = plan.geometry();
        int y = plan.baseY();
        int ox = g.streetOffsetX(x);
        int oz = g.streetOffsetZ(z);
        boolean alongZ = ox < W;
        boolean alongX = oz < W;
        if (!alongZ && !alongX) {
            return;
        }
        w.set(x, y - 1, z, Blocks.STONE.defaultBlockState());
        BlockState asphalt = LCBlocks.ASPHALT.get().defaultBlockState();
        if (alongZ && alongX) {
            boolean roadX = ox >= 2 && ox <= 8;
            boolean roadZ = oz >= 2 && oz <= 8;
            if (roadX || roadZ) {
                w.set(x, y, z, asphalt);
                return;
            }
            w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
            trafficLight(w, plan, x, y, z, ox, oz);
            return;
        }
        // a street segment: s across, a along
        int s = alongZ ? ox : oz;
        int a = alongZ ? oz : ox;
        Direction.Axis axis = alongZ ? Direction.Axis.Z : Direction.Axis.X;
        Direction towardsHigh = alongZ ? Direction.EAST : Direction.SOUTH;
        if (s == 0 || s == W - 1) {
            w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
            sidewalkFurniture(w, plan, x, y, z, s, a, towardsHigh);
            return;
        }
        if (s == 1 || s == W - 2) {
            Direction road = s == 1 ? towardsHigh : towardsHigh.getOpposite();
            w.set(x, y, z, LCBlocks.CURB.get().defaultBlockState().setValue(CurbBlock.FACING, road));
            curbFurniture(w, plan, x, y, z, s, a, road);
            return;
        }
        boolean crossing = (a >= W && a <= W + 2) || (a >= P - 3 && a <= P - 1);
        if (crossing) {
            w.set(x, y, z, LCBlocks.CROSSWALK.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, axis));
        } else if (s == W / 2 && Math.floorMod(a - W, 4) < 2) {
            w.set(x, y, z, LCBlocks.ROAD_LINE_YELLOW.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, axis));
        } else if ((s == 3 || s == W - 4) && (a == W + 4 || a == P - 5)) {
            w.set(x, y, z, LCBlocks.ROAD_LINE_WHITE.get().defaultBlockState()
                    .setValue(RoadMarkingBlock.AXIS, axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X));
        } else {
            w.set(x, y, z, asphalt);
        }
    }

    /** Seed of one street segment (between two intersections). */
    static long segment(CityPlan plan, int x, int z, boolean alongZ) {
        CityGeometry g = plan.geometry();
        return CityGeometry.mix(plan.citySeed(), g.lineX(x), g.lineZ(z), alongZ ? 0x51A3L : 0x7C2EL);
    }

    static boolean busy(CityPlan plan, int x, int z) {
        District district = plan.districtNear(x, z);
        return district == District.DOWNTOWN || district == District.COMMERCIAL;
    }

    /** Bus stop benches on the outer sidewalk. */
    private static void sidewalkFurniture(Writer w, CityPlan plan, int x, int y, int z, int s, int a, Direction towardsHigh) {
        boolean alongZ = towardsHigh == Direction.EAST;
        long seed = segment(plan, x, z, alongZ);
        boolean busStop = (seed & 3L) == 0L;
        int side = (int) ((seed >>> 2) & 1L);
        if (busStop && (side == 0 ? s == 0 : s == W - 1) && (a == W + 11 || a == W + 12)) {
            Direction faces = s == 0 ? towardsHigh : towardsHigh.getOpposite();
            w.set(x, y + 1, z, LCBlocks.PARK_BENCH.get().defaultBlockState().setValue(ParkBenchBlock.FACING, faces));
        }
    }

    /** Lamps, bins, hydrants, bus stop signs and ATMs stand on the curb so the sidewalk stays free. */
    private static void curbFurniture(Writer w, CityPlan plan, int x, int y, int z, int s, int a, Direction road) {
        boolean alongZ = road.getAxis() == Direction.Axis.X;
        long seed = segment(plan, x, z, alongZ);
        boolean low = s == 1;
        boolean busStop = (seed & 3L) == 0L;
        int side = (int) ((seed >>> 2) & 1L);
        Direction sidewalk = road.getOpposite();
        if ((low && (a == W + 5 || a == W + 29)) || (!low && a == W + 17)) {
            BlockState post = LCBlocks.LAMP_POST.get().defaultBlockState();
            w.set(x, y + 1, z, post);
            w.set(x, y + 2, z, post);
            w.set(x, y + 3, z, post);
            w.set(x, y + 4, z, LCBlocks.STREET_LAMP.get().defaultBlockState());
        } else if ((!low && a == W + 7) || (low && a == W + 23)) {
            w.set(x, y + 1, z, binState(binDistrict(plan, x, z, sidewalk), plan.citySeed(), x, y + 1, z, sidewalk));
        } else if (!low && a == W + 30 && ((seed >>> 3) & 1L) == 0L) {
            w.set(x, y + 1, z, furniture(LCBlocks.FIRE_HYDRANT.get(), sidewalk));
        } else if (busStop && (side == 0) == low && a == W + 10) {
            w.set(x, y + 1, z, furniture(LCBlocks.BUS_STOP_SIGN.get(), sidewalk));
        } else if (!low && a == W + 24 && busy(plan, x, z) && ((seed >>> 4) % 3L) == 0L) {
            BlockState atm = LCBlocks.ATM.get().defaultBlockState().setValue(AtmBlock.FACING, sidewalk);
            w.set(x, y + 1, z, atm);
            w.set(x, y + 2, z, atm.setValue(AtmBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    /** Sample the plot behind this curb, so opposite sides of a boundary street need not match. */
    static District binDistrict(CityPlan plan, int x, int z, Direction sidewalk) {
        return plan.districtNear(x + 3 * sidewalk.getStepX(), z + 3 * sidewalk.getStepZ());
    }

    /** Stable across chunk boundaries, independent of both the fill roll and the rendering colour. */
    static BlockState binState(District district, long seed, int x, int y, int z, Direction facing) {
        int wheelChance = switch (district) {
            case RESIDENTIAL -> 75;
            case DOWNTOWN, COMMERCIAL, INDUSTRIAL -> 5;
            case PUBLIC -> 0;
        };
        long roll = Math.floorMod(CityGeometry.mix(seed, x, z, 0xB1A65L), 100L);
        TrashBinBlock bin = roll < wheelChance ? LCBlocks.WHEELED_BIN.get() : LCBlocks.TRASH_BIN.get();
        return TrashBinBlock.generated(furniture(bin, facing), x, y, z);
    }

    static BlockState furniture(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StreetFurnitureBlock.FACING, facing);
    }

    /** Traffic lights on the inner corners of intersections in downtown and commercial districts. */
    private static void trafficLight(Writer w, CityPlan plan, int x, int y, int z, int ox, int oz) {
        Direction facing;
        if (ox == 1 && oz == 1) {
            facing = Direction.NORTH;
        } else if (ox == W - 2 && oz == 1) {
            facing = Direction.EAST;
        } else if (ox == W - 2 && oz == W - 2) {
            facing = Direction.SOUTH;
        } else if (ox == 1 && oz == W - 2) {
            facing = Direction.WEST;
        } else {
            return;
        }
        if (!busy(plan, x, z)) {
            return;
        }
        BlockState post = LCBlocks.LAMP_POST.get().defaultBlockState();
        w.set(x, y + 1, z, post);
        w.set(x, y + 2, z, post);
        BlockPos light = new BlockPos(x, y + 3, z);
        w.set(x, y + 3, z, LCBlocks.TRAFFIC_LIGHT.get().defaultBlockState().setValue(TrafficLightBlock.FACING, facing));
        w.scheduleTick(light, LCBlocks.TRAFFIC_LIGHT.get(), 1);
    }

    /** Writes inside the chunk being generated. */
    static final class Writer {
        private final WorldGenLevel level;
        private final BoundingBox clip;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        Writer(WorldGenLevel level, BoundingBox clip) {
            this.level = level;
            this.clip = clip;
        }

        void set(int x, int y, int z, BlockState state) {
            if (clip.isInside(x, y, z)) {
                level.setBlock(cursor.set(x, y, z), state, Block.UPDATE_CLIENTS);
            }
        }

        void clear(int x, int y, int z) {
            if (clip.isInside(x, y, z) && !level.getBlockState(cursor.set(x, y, z)).isAir()) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        void clearIf(int x, int y, int z, java.util.function.Predicate<BlockState> test) {
            if (clip.isInside(x, y, z) && test.test(level.getBlockState(cursor.set(x, y, z)))) {
                level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        int seaLevel() {
            return level.getSeaLevel();
        }

        BlockState get(int x, int y, int z) {
            return level.getBlockState(cursor.set(x, y, z));
        }

        void scheduleTick(BlockPos pos, Block block, int delay) {
            if (clip.isInside(pos)) {
                level.scheduleTick(pos, block, delay);
            }
        }
    }
}
