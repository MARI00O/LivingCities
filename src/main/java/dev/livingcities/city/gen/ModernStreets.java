package dev.livingcities.city.gen;

import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.content.street.CurbBlock;
import dev.livingcities.content.street.RoadMarkingBlock;
import dev.livingcities.content.street.TrafficLightBlock;
import dev.livingcities.content.street.TrashBinBlock;
import dev.livingcities.economy.atm.AtmBlock;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Streets of cities generated with the modern style ({@link CityGeometry#modern()}).
 * <p>
 * Cross-section ({@code s} = offset across the street, 0..10): a continuous walking lane at 0 and 10 (the sidewalk
 * network citizens use), a furniture strip at 1 and 9 with street trees, flower beds, lamps, benches, bins, hydrants,
 * ATMs and bus shelters, the curb at 2 and 8 and a five-wide road 3..7 with a dashed centre line. Where a city edge
 * borders water a promenade with a quay wall, railing, lamps, benches and trees runs outside the edge street.
 * <p>
 * Like the classic streets, everything is a pure function of the column and the city seed: a tree canopy that
 * spans a chunk border is written by each chunk for its own columns.
 */
final class ModernStreets {
    private static final int W = CityGeometry.STREET;
    private static final int P = CityGeometry.PITCH;
    /** Length of a street segment between two intersections. */
    private static final int SEGMENT = P - W;
    /** Width of the waterfront promenade outside the city edge. */
    static final int PROMENADE = 7;
    private static final int TREE_PERIOD = 16;
    private static final int TREE_HEIGHT = 4;

    private ModernStreets() {
    }

    // ------------------------------------------------------------------------------------------ streets

    static void surface(StreetGen.Writer w, CityPlan plan, int x, int z) {
        CityGeometry g = plan.geometry();
        int y = plan.baseY();
        int ox = g.streetOffsetX(x);
        int oz = g.streetOffsetZ(z);
        boolean alongZ = ox < W;
        boolean alongX = oz < W;
        if (!alongZ && !alongX) {
            plotGap(w, plan, x, y, z, ox - W, oz - W);
            return;
        }
        w.set(x, y - 1, z, Blocks.STONE.defaultBlockState());
        BlockState asphalt = LCBlocks.ASPHALT.get().defaultBlockState();
        if (alongZ && alongX) {
            if (road(ox) || road(oz)) {
                w.set(x, y, z, asphalt);
            } else {
                w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
                trafficLight(w, plan, x, y, z, ox, oz);
            }
            return;
        }
        int s = alongZ ? ox : oz;
        int a = (alongZ ? oz : ox) - W;
        Direction.Axis axis = alongZ ? Direction.Axis.Z : Direction.Axis.X;
        Direction towardsHigh = alongZ ? Direction.EAST : Direction.SOUTH;
        boolean crossing = a <= 2 || a >= SEGMENT - 3;
        if (road(s)) {
            if (crossing) {
                w.set(x, y, z, LCBlocks.CROSSWALK.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, axis));
            } else if (s == W / 2 && Math.floorMod(a, 4) < 2) {
                w.set(x, y, z, LCBlocks.ROAD_LINE_YELLOW.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, axis));
            } else {
                w.set(x, y, z, asphalt);
            }
            return;
        }
        if (s == 2 || s == W - 3) {
            Direction road = s == 2 ? towardsHigh : towardsHigh.getOpposite();
            w.set(x, y, z, crossing ? LCBlocks.SIDEWALK.get().defaultBlockState()
                    : LCBlocks.CURB.get().defaultBlockState().setValue(CurbBlock.FACING, road));
        } else {
            w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
        }
        // the strip: furniture at s 1 / 9 and tree canopies reaching over s 0..2 / 8..10
        boolean low = s <= 2;
        int strip = low ? 1 : W - 2;
        Direction road = low ? towardsHigh : towardsHigh.getOpposite();
        int m = low ? a : SEGMENT - 1 - a;
        long seed = StreetGen.segment(plan, x, z, alongZ);
        Kind kind = kind(plan, x, z);
        canopy(w, plan, x, y, z, m, s - strip, alongZ, low, seed, kind);
        if (s == strip) {
            strip(w, plan, x, y, z, m, road, seed, kind, low);
        } else if ((s == 2 || s == W - 3) && m >= 16 && m <= 20 && busStop(seed, low)) {
            // Generate the overhang in its own column, even across a tile or chunk boundary.
            shelterCanopy(w, x, y, z, road);
        }
    }

    private static boolean road(int s) {
        return s >= 3 && s <= W - 4;
    }

    private enum Kind {
        /** Downtown and commercial: paved strip with tree pits and planters. */
        BUSY,
        /** Residential: a continuous lawn strip. */
        GREEN,
        /** Industrial: sparse, mostly paved. */
        PLAIN
    }

    private static Kind kind(CityPlan plan, int x, int z) {
        District district = plan.districtNear(x, z);
        return switch (district) {
            case DOWNTOWN, COMMERCIAL -> Kind.BUSY;
            case INDUSTRIAL -> Kind.PLAIN;
            default -> Kind.GREEN;
        };
    }

    /** Whether a street tree trunk stands at strip position {@code m} of a segment. */
    private static boolean trunk(int m, long seed, Kind kind) {
        if (m < 5 || m > SEGMENT - 6) {
            return false;
        }
        int phase = Math.floorMod(m - 6, 8);
        if (phase != 0) {
            return false;
        }
        if (kind == Kind.PLAIN) {
            return Math.floorMod(m - 6, TREE_PERIOD) == 0;
        }
        return true;
    }

    private static boolean busStop(long seed, boolean low) {
        return (seed & 3L) == 0L && (((seed >>> 2) & 1L) == 0L) == low;
    }

    /** Leaves (and the trunk) of the street trees whose crowns cover this column. */
    private static void canopy(StreetGen.Writer w, CityPlan plan, int x, int y, int z, int m, int ds, boolean alongZ,
                               boolean low, long seed, Kind kind) {
        if (Math.abs(ds) > 1) {
            return;
        }
        BlockState leaves = leaves(plan.style());
        for (int dm = -1; dm <= 1; dm++) {
            int tm = m + dm;
            if (!trunk(tm, seed, kind) || (busStop(seed, low) && tm >= 15 && tm <= 21)) {
                continue;
            }
            int du = Math.abs(dm);
            int dv = Math.abs(ds);
            if (du == 0 && dv == 0) {
                BlockState log = log(plan.style());
                for (int h = 1; h <= TREE_HEIGHT; h++) {
                    w.set(x, y + h, z, log);
                }
                w.set(x, y + TREE_HEIGHT + 1, z, leaves);
                w.set(x, y + TREE_HEIGHT + 2, z, leaves);
            } else {
                w.set(x, y + TREE_HEIGHT, z, leaves);
                if (du == 0 || dv == 0) {
                    w.set(x, y + TREE_HEIGHT + 1, z, leaves);
                }
            }
        }
    }

    private static void strip(StreetGen.Writer w, CityPlan plan, int x, int y, int z, int m, Direction road,
                              long seed, Kind kind, boolean low) {
        if (m <= 3 || m >= SEGMENT - 4) {
            return;
        }
        Direction sidewalk = road.getOpposite();
        boolean shelter = busStop(seed, low) && m >= 16 && m <= 20;
        if (trunk(m, seed, kind) && !shelter && !(busStop(seed, low) && m >= 15 && m <= 21)) {
            w.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
            return;
        }
        if (kind == Kind.GREEN) {
            w.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        if (shelter) {
            shelter(w, x, y, z, m, road);
            return;
        }
        if (busStop(seed, low) && m == 15) {
            w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
            w.set(x, y + 1, z, StreetGen.furniture(LCBlocks.BUS_STOP_SIGN.get(), sidewalk));
            return;
        }
        if (m == 10 || m == 26) {
            lamp(w, x, y, z);
            return;
        }
        if (m == 4 || m == 32) {
            District district = StreetGen.binDistrict(plan, x, z, sidewalk);
            // One paved pad per residential side. Parks have their own bins at the paths.
            if (district != District.PUBLIC && (district != District.RESIDENTIAL || m == 4)) {
                w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
                w.set(x, y + 1, z, StreetGen.binState(district, plan.citySeed(), x, y + 1, z, sidewalk));
                return;
            }
        }
        if (m == 12 && ((seed >>> 3) & 1L) == 0L) {
            w.set(x, y + 1, z, StreetGen.furniture(LCBlocks.FIRE_HYDRANT.get(), sidewalk));
            return;
        }
        if (m == 24 && kind == Kind.BUSY && ((seed >>> 4) % 3L) == 0L && !low) {
            BlockState atm = LCBlocks.ATM.get().defaultBlockState().setValue(AtmBlock.FACING, sidewalk);
            w.set(x, y + 1, z, atm);
            w.set(x, y + 2, z, atm.setValue(AtmBlock.HALF, DoubleBlockHalf.UPPER));
            return;
        }
        if ((m == 8 || m == 28) && kind != Kind.PLAIN) {
            ParkBenchBlock bench = kind == Kind.BUSY ? LCBlocks.CITY_BENCH.get() : LCBlocks.PARK_BENCH.get();
            w.set(x, y + 1, z, bench.defaultBlockState().setValue(ParkBenchBlock.FACING, sidewalk));
            return;
        }
        boolean bed = (m >= 17 && m <= 19) || m == 20 && kind == Kind.GREEN;
        // Only use the existing bed strip. Shelter columns returned earlier, including the stop sign.
        if (bed && plan.richInteriors() && kind != Kind.PLAIN && m <= 19) {
            String id = bedPlant(plan.style(), kind == Kind.BUSY, m, seed);
            w.set(x, y + 1, z, FurnitureCatalog.of(id, "").getBlock().defaultBlockState()
                    .setValue(FurnitureBlock.FACING, sidewalk));
            return;
        }
        if (bed && kind != Kind.PLAIN) {
            if (kind == Kind.BUSY) {
                w.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
            }
            w.set(x, y + 1, z, flower(plan.style(), CityGeometry.mix(seed, x, z, 0x2F1L)));
            return;
        }
        if (kind == Kind.GREEN && Math.floorMod(CityGeometry.mix(seed, x, z, 0x77L), 9L) == 0L) {
            w.set(x, y + 1, z, flower(plan.style(), CityGeometry.mix(seed, z, x, 0x91L)));
        }
    }

    private static String bedPlant(CityStyle style, boolean busy, int m, long seed) {
        if (style == CityStyle.DESERT || style == CityStyle.SAVANNA) return m == 18 ? "agave_urn" : "sun_border";
        if (style == CityStyle.SNOWY) return m == 18 ? "sage_trough" : "box_hedge";
        if (!busy) return m == 18 ? "hydrangea" : "box_hedge";
        return ((seed >>> 9) & 1) == 0 ? "sage_trough" : "sun_border";
    }

    /** Rear glazing stays behind the seats. The full sidewalk behind this strip stays clear. */
    static void shelter(StreetGen.Writer w, int x, int y, int z, int m, Direction road) {
        w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
        boolean end = m == 16 || m == 20;
        BlockState seat = LCBlocks.CITY_BENCH.get().defaultBlockState().setValue(ParkBenchBlock.FACING, road);
        BlockState panel = StreetGen.furniture(LCBlocks.SHELTER_END.get(), road);
        w.set(x, y + 1, z, end ? panel : seat);
        Block upper = m == 16 ? LCBlocks.SHELTER_TIMETABLE.get()
                : end ? LCBlocks.SHELTER_END.get() : LCBlocks.SHELTER_WINDOW.get();
        w.set(x, y + 2, z, StreetGen.furniture(upper, road));
        w.set(x, y + 3, z, StreetGen.furniture(LCBlocks.SHELTER_ROOF.get(), road.getOpposite()));
    }

    static void shelterCanopy(StreetGen.Writer w, int x, int y, int z, Direction road) {
        w.set(x, y + 3, z, StreetGen.furniture(LCBlocks.SHELTER_ROOF.get(), road));
    }

    private static void lamp(StreetGen.Writer w, int x, int y, int z) {
        BlockState post = LCBlocks.LAMP_POST.get().defaultBlockState();
        w.set(x, y + 1, z, post);
        w.set(x, y + 2, z, post);
        w.set(x, y + 3, z, post);
        w.set(x, y + 4, z, LCBlocks.STREET_LAMP.get().defaultBlockState());
    }

    /** Traffic lights on the four inner corners of intersections in busy districts. */
    private static void trafficLight(StreetGen.Writer w, CityPlan plan, int x, int y, int z, int ox, int oz) {
        int lo = 2;
        int hi = W - 3;
        Direction facing;
        if (ox == lo && oz == lo) {
            facing = Direction.NORTH;
        } else if (ox == hi && oz == lo) {
            facing = Direction.EAST;
        } else if (ox == hi && oz == hi) {
            facing = Direction.SOUTH;
        } else if (ox == lo && oz == hi) {
            facing = Direction.WEST;
        } else {
            return;
        }
        if (!StreetGen.busy(plan, x, z)) {
            return;
        }
        BlockState post = LCBlocks.LAMP_POST.get().defaultBlockState();
        w.set(x, y + 1, z, post);
        w.set(x, y + 2, z, post);
        w.set(x, y + 3, z, LCBlocks.TRAFFIC_LIGHT.get().defaultBlockState().setValue(TrafficLightBlock.FACING, facing));
        w.scheduleTick(new BlockPos(x, y + 3, z), LCBlocks.TRAFFIC_LIGHT.get(), 1);
    }

    /** Paves the one-block gaps between plots of busy blocks so walkways run through. */
    private static void plotGap(StreetGen.Writer w, CityPlan plan, int x, int y, int z, int u, int v) {
        int half = CityGeometry.CELL / 2;
        if (u != half && v != half) {
            return;
        }
        if (!StreetGen.busy(plan, x, z)) {
            return;
        }
        for (PlotSpec plot : plan.plots()) {
            if (plot.contains(x, z)) {
                return;
            }
        }
        w.set(x, y, z, LCBlocks.SIDEWALK.get().defaultBlockState());
    }

    // --------------------------------------------------------------------------------------- promenade

    /**
     * Lays the waterfront promenade if the column lies within {@link #PROMENADE} blocks outside a city edge that
     * borders water. Returns false when the column is not part of a promenade.
     */
    static boolean promenade(StreetGen.Writer w, CityPlan plan, int x, int z, int solidTop, int surfaceTop) {
        if (plan.waterEdges() == 0) {
            return false;
        }
        CityGeometry g = plan.geometry();
        int dn = g.originZ() - z;
        int ds = z - g.maxZ();
        int dw = g.originX() - x;
        int de = x - g.maxX();
        int r = Math.max(Math.max(dn, ds), Math.max(dw, de));
        if (r < 1 || r > PROMENADE) {
            return false;
        }
        boolean flaggedAll = (dn <= 0 || plan.waterfront(Direction.NORTH)) && (ds <= 0 || plan.waterfront(Direction.SOUTH))
                && (dw <= 0 || plan.waterfront(Direction.WEST)) && (de <= 0 || plan.waterfront(Direction.EAST));
        if (!flaggedAll) {
            return false;
        }
        int outsideAxes = (dn > 0 || ds > 0 ? 1 : 0) + (dw > 0 || de > 0 ? 1 : 0);
        boolean corner = outsideAxes == 2;
        Direction out = dn > 0 ? Direction.NORTH : ds > 0 ? Direction.SOUTH : dw > 0 ? Direction.WEST : Direction.EAST;
        if (corner) {
            out = Math.max(dn, ds) >= Math.max(dw, de) ? (dn > 0 ? Direction.NORTH : Direction.SOUTH)
                    : (dw > 0 ? Direction.WEST : Direction.EAST);
        }
        // along-edge coordinate and the edge ends (only straight parts get furniture)
        boolean ns = out.getAxis() == Direction.Axis.Z;
        int t = ns ? x : z;
        int t0 = ns ? g.originX() : g.originZ();
        int t1 = ns ? g.maxX() : g.maxZ();
        int y = plan.baseY();
        BlockState ground = StreetGen.groundOf(plan.style());
        StreetGen.level(w, x, z, y, solidTop, surfaceTop, ground);
        for (int h = y + 1; h <= Math.max(y, Math.max(solidTop, surfaceTop)) + 48; h++) {
            BlockState state = w.get(x, h, z);
            if (StreetGen.isStray(state)) {
                w.clear(x, h, z);
            }
        }
        boolean desert = plan.style() == CityStyle.DESERT;
        if (r == PROMENADE) {
            // quay wall and railing
            for (int h = Math.min(solidTop, y - 1) + 1; h < y; h++) {
                w.set(x, h, z, Blocks.STONE_BRICKS.defaultBlockState());
            }
            w.set(x, y, z, desert ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
            if (!corner && Math.floorMod(t - t0, TREE_PERIOD) == 0 && t > t0 + 1 && t < t1 - 1) {
                lamp(w, x, y, z);
            } else {
                w.set(x, y + 1, z, railing(ns, corner, r, x, z, g));
            }
            return true;
        }
        BlockState deck;
        if (r <= 2) {
            deck = LCBlocks.SIDEWALK.get().defaultBlockState();
        } else if (r == 3) {
            deck = Blocks.POLISHED_ANDESITE.defaultBlockState();
        } else {
            deck = desert ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
        }
        w.set(x, y, z, deck);
        boolean endCap = !corner && (t == t0 || t == t1) && !capFlagged(plan, out, t == t0);
        if (endCap) {
            w.set(x, y + 1, z, railing(!ns, false, r, x, z, g));
            return true;
        }
        if (corner) {
            return true;
        }
        int phase = Math.floorMod(t - t0, TREE_PERIOD);
        boolean inside = t > t0 + 2 && t < t1 - 2;
        // trees in grass pits on row 3, crowns over rows 2..4
        if (inside && r >= 2 && r <= 4) {
            BlockState leaves = leaves(plan.style());
            for (int dt = -1; dt <= 1; dt++) {
                if (Math.floorMod(t + dt - t0, TREE_PERIOD) != 8) {
                    continue;
                }
                int du = Math.abs(dt);
                int dv = Math.abs(r - 3);
                if (du == 0 && dv == 0) {
                    w.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    for (int h = 1; h <= TREE_HEIGHT; h++) {
                        w.set(x, y + h, z, log(plan.style()));
                    }
                    w.set(x, y + TREE_HEIGHT + 1, z, leaves);
                    w.set(x, y + TREE_HEIGHT + 2, z, leaves);
                } else {
                    w.set(x, y + TREE_HEIGHT, z, leaves);
                    if (du == 0 || dv == 0) {
                        w.set(x, y + TREE_HEIGHT + 1, z, leaves);
                    }
                }
            }
        }
        if (!inside) {
            return true;
        }
        if (r == 3 && (phase == 15 || phase == 0 || phase == 1)) {
            w.set(x, y, z, Blocks.GRASS_BLOCK.defaultBlockState());
            w.set(x, y + 1, z, flower(plan.style(), CityGeometry.mix(plan.citySeed(), x, z, 0x5EAL)));
        } else if (r == PROMENADE - 1 && (phase == 4 || phase == 5 || phase == 11 || phase == 12)) {
            w.set(x, y + 1, z, LCBlocks.PARK_BENCH.get().defaultBlockState().setValue(ParkBenchBlock.FACING, out));
        } else if (r == 1 && phase == 8) {
            w.set(x, y + 1, z, TrashBinBlock.generated(StreetGen.furniture(LCBlocks.TRASH_BIN.get(), out), x, y + 1, z));
        }
        return true;
    }

    /** Whether the column lies outside a city edge that borders water (blend band beyond the promenade). */
    static boolean waterSide(CityPlan plan, int x, int z) {
        if (plan.waterEdges() == 0) {
            return false;
        }
        CityGeometry g = plan.geometry();
        return g.originZ() - z > 0 && plan.waterfront(Direction.NORTH) || z - g.maxZ() > 0 && plan.waterfront(Direction.SOUTH)
                || g.originX() - x > 0 && plan.waterfront(Direction.WEST) || x - g.maxX() > 0 && plan.waterfront(Direction.EAST);
    }

    /** Whether the promenade continues around the corner at the given end of the edge. */
    private static boolean capFlagged(CityPlan plan, Direction out, boolean low) {
        Direction side = out.getAxis() == Direction.Axis.Z ? (low ? Direction.WEST : Direction.EAST)
                : (low ? Direction.NORTH : Direction.SOUTH);
        return plan.waterfront(side);
    }

    private static BlockState railing(boolean alongX, boolean corner, int r, int x, int z, CityGeometry g) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        if (corner) {
            // ring: connect along whichever axes stay on the ring
            boolean xRing = Math.max(g.originX() - x, x - g.maxX()) == r;
            boolean zRing = Math.max(g.originZ() - z, z - g.maxZ()) == r;
            return bars.setValue(IronBarsBlock.EAST, zRing).setValue(IronBarsBlock.WEST, zRing)
                    .setValue(IronBarsBlock.NORTH, xRing).setValue(IronBarsBlock.SOUTH, xRing);
        }
        return alongX
                ? bars.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true)
                : bars.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
    }

    // ----------------------------------------------------------------------------------------- planting

    private static BlockState log(CityStyle style) {
        Block block = switch (style) {
            case DESERT, SAVANNA -> Blocks.ACACIA_LOG;
            case SNOWY -> Blocks.SPRUCE_LOG;
            case TROPICAL -> Blocks.JUNGLE_LOG;
            default -> Blocks.BIRCH_LOG;
        };
        return block.defaultBlockState();
    }

    private static BlockState leaves(CityStyle style) {
        Block block = switch (style) {
            case DESERT, SAVANNA -> Blocks.ACACIA_LEAVES;
            case SNOWY -> Blocks.SPRUCE_LEAVES;
            case TROPICAL -> Blocks.JUNGLE_LEAVES;
            default -> Blocks.BIRCH_LEAVES;
        };
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.ALLIUM,
            Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.RED_TULIP, Blocks.ORANGE_TULIP};

    private static BlockState flower(CityStyle style, long hash) {
        if (style == CityStyle.SNOWY) {
            return (hash & 1L) == 0L ? Blocks.FERN.defaultBlockState() : Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        }
        if (style == CityStyle.DESERT) {
            return (hash & 1L) == 0L ? Blocks.DEAD_BUSH.defaultBlockState() : Blocks.ORANGE_TULIP.defaultBlockState();
        }
        return FLOWERS[(int) Math.floorMod(hash >>> 7, (long) FLOWERS.length)].defaultBlockState();
    }
}
