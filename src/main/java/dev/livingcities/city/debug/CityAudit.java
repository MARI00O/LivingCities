package dev.livingcities.city.debug;

import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.city.data.WorkSpot;
import dev.livingcities.city.gen.CityPlan;
import dev.livingcities.city.gen.CityPlanner;
import dev.livingcities.city.gen.PlotSpec;
import dev.livingcities.city.gen.build.Build;
import dev.livingcities.city.gen.build.Canvas;
import dev.livingcities.city.gen.build.PlotBuilders;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Development check of a generated city (command {@code /lc city audit}). Every plot is rebuilt on a virtual canvas
 * and checked: no block outside the plot or above the structure piece (which would be cut off), no block shared by
 * two plots, every recorded entrance, apartment door, bed and work spot reachable on foot from the street, the
 * building's storeys reachable, beds where the registry expects them. Finally the virtual blocks are compared with
 * the generated world, which checks that chunk-by-chunk generation is deterministic and continuous.
 */
public final class CityAudit {
    private static final int SAMPLE = 6;

    private CityAudit() {
    }

    public record Result(int plots, int problems, long mismatches, long compared, Path report) {
    }

    public static Result run(ServerLevel level, CityRecord city) throws IOException {
        CityPlan plan = CityPlanner.plan(level, city.regionX(), city.regionZ()).orElse(null);
        if (plan == null) {
            return null;
        }
        generateChunks(level, city);
        List<String> lines = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        Map<String, Integer> archetypes = new TreeMap<>();
        Map<BlockPos, Integer> owner = new HashMap<>();
        long compared = 0;
        long mismatches = 0;
        List<String> mismatchSamples = new ArrayList<>();
        Map<String, Integer> mismatchKinds = new TreeMap<>();
        lines.add("City " + city.nameEn() + " #" + city.number() + " genVersion=" + city.genVersion() + " style="
                + plan.style() + " baseY=" + plan.baseY() + " cells=" + plan.geometry().cells() + " waterEdges="
                + Integer.toBinaryString(plan.waterEdges()) + " plots=" + plan.plots().size());
        for (PlotSpec spec : plan.plots()) {
            Map<BlockPos, BlockState> blocks = new HashMap<>();
            BoundingBox all = new BoundingBox(spec.minX() - 32, level.getMinBuildHeight(), spec.minZ() - 32,
                    spec.maxX() + 32, level.getMaxBuildHeight() - 1, spec.maxZ() + 32);
            Build build = new Build(Canvas.virtual(all, blocks), plan, spec);
            PlotBuilders.build(build);
            String name = spec.type().name().toLowerCase(java.util.Locale.ROOT)
                    + (build.archetype().isEmpty() ? "" : "/" + build.archetype());
            archetypes.merge(name, 1, Integer::sum);
            String label = "plot " + spec.id() + " " + name + " (" + spec.width() + "x" + spec.depth() + ", floors "
                    + spec.floors() + ")";
            int top = CityPlanner.topOf(spec, plan.baseY());
            int outside = 0;
            int above = 0;
            int overlaps = 0;
            BlockPos firstOutside = null;
            int highest = plan.baseY();
            for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
                BlockPos pos = e.getKey();
                if (e.getValue().isAir()) {
                    continue;
                }
                highest = Math.max(highest, pos.getY());
                if (!spec.contains(pos.getX(), pos.getZ())) {
                    outside++;
                    if (firstOutside == null) {
                        firstOutside = pos;
                    }
                }
                if (pos.getY() > top || pos.getY() < plan.baseY() - 4 || pos.getY() >= level.getMaxBuildHeight()) {
                    above++;
                }
                Integer other = owner.put(pos.immutable(), spec.id());
                if (other != null && other != spec.id()) {
                    overlaps++;
                }
            }
            if (outside > 0) {
                problems.add(label + ": " + outside + " blocks outside the plot, e.g. " + firstOutside.toShortString());
            }
            if (above > 0) {
                problems.add(label + ": " + above + " blocks outside the piece height (top " + top + ")");
            }
            if (overlaps > 0) {
                problems.add(label + ": " + overlaps + " blocks overlap another plot");
            }
            Walker walker = new Walker(blocks, spec, plan.baseY(), top + 2);
            walker.flood();
            PlotRecord record = spec.id() < city.plots().size() ? city.plot(spec.id()) : null;
            if (record != null) {
                checkRecord(label, record, walker, blocks, problems);
            }
            int reach = walker.highest - plan.baseY();
            int height = highest - plan.baseY();
            lines.add(label + ": blocks=" + blocks.size() + " height=" + height + " reach=" + reach
                    + " reachable=" + walker.reached.size());
            boolean industrial = spec.type() == PlotType.FACTORY || spec.type() == PlotType.WAREHOUSE;
            if (spec.floors() > 1 && spec.type() != PlotType.PARK && !industrial && reach < (spec.floors() - 1) * 4) {
                problems.add(label + ": upper storeys unreachable (reach " + reach + ", floors " + spec.floors() + ")");
            }
            if (spec.type() == PlotType.PARK && spec.floors() > 0 && reach < height - 12) {
                problems.add(label + ": observation deck unreachable (reach " + reach + ", height " + height + ")");
            }
            // world comparison
            for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
                BlockPos pos = e.getKey();
                if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                    continue;
                }
                compared++;
                Block expected = e.getValue().getBlock();
                Block actual = level.getBlockState(pos).getBlock();
                if (expected != actual && !equivalent(expected, actual)) {
                    mismatches++;
                    mismatchKinds.merge(name + ": " + expected + " -> " + actual, 1, Integer::sum);
                    if (mismatchSamples.size() < 40) {
                        mismatchSamples.add(label + " " + pos.toShortString() + " expected " + expected + " got " + actual);
                    }
                }
            }
        }
        lines.add("");
        lines.add("Archetypes:");
        archetypes.forEach((k, v) -> lines.add("  " + k + ": " + v));
        lines.add("");
        lines.add("Problems: " + problems.size());
        problems.forEach(p -> lines.add("  " + p));
        lines.add("");
        lines.add("World comparison: " + mismatches + " of " + compared + " blocks differ");
        mismatchKinds.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(60)
                .forEach(e -> lines.add("  " + e.getValue() + "x " + e.getKey()));
        lines.add("Samples:");
        mismatchSamples.forEach(m -> lines.add("  " + m));
        Path dir = level.getServer().getServerDirectory().resolve("livingcities-debug");
        Files.createDirectories(dir);
        Path report = dir.resolve("audit-city-" + city.number() + ".txt");
        Files.write(report, lines, StandardCharsets.UTF_8);
        return new Result(plan.plots().size(), problems.size(), mismatches, compared, report);
    }

    /**
     * Writes horizontal slices of one plot rebuilt on a virtual canvas, with the places reachable on foot marked,
     * for debugging a reported problem.
     */
    public static Path dump(ServerLevel level, CityRecord city, int plotId) throws IOException {
        CityPlan plan = CityPlanner.plan(level, city.regionX(), city.regionZ()).orElse(null);
        if (plan == null || plotId < 0 || plotId >= plan.plots().size()) {
            return null;
        }
        PlotSpec spec = plan.plots().get(plotId);
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        BoundingBox all = new BoundingBox(spec.minX() - 32, level.getMinBuildHeight(), spec.minZ() - 32,
                spec.maxX() + 32, level.getMaxBuildHeight() - 1, spec.maxZ() + 32);
        Build build = new Build(Canvas.virtual(all, blocks), plan, spec);
        PlotBuilders.build(build);
        int top = CityPlanner.topOf(spec, plan.baseY());
        Walker walker = new Walker(blocks, spec, plan.baseY(), top + 2);
        walker.flood();
        Set<BlockPos> marks = new HashSet<>();
        PlotRecord record = city.plot(plotId);
        record.entrances().forEach(marks::add);
        record.workSpots().forEach(w -> marks.add(w.pos()));
        record.beds().forEach(marks::add);
        record.units().forEach(u -> {
            marks.add(u.entrance());
            marks.addAll(u.beds());
        });
        List<String> lines = new ArrayList<>();
        lines.add("plot " + plotId + " " + spec.type() + "/" + build.archetype() + " x " + spec.minX() + ".." + spec.maxX()
                + " z " + spec.minZ() + ".." + spec.maxZ() + " facing " + spec.facing() + "; rows = z, columns = x");
        lines.add("legend: # solid, s stairs, _ low block, D door, H ladder, | fence/pane/wall, B bed, ~ water, "
                + "* reachable feet, ! recorded place (uppercase R if reachable), . air");
        for (int y = top; y >= plan.baseY(); y--) {
            StringBuilder head = new StringBuilder("y=" + y + " (" + (y - plan.baseY()) + ")");
            boolean any = false;
            List<String> rows = new ArrayList<>();
            for (int z = spec.minZ() - 1; z <= spec.maxZ() + 1; z++) {
                StringBuilder row = new StringBuilder();
                for (int x = spec.minX() - 1; x <= spec.maxX() + 1; x++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = walker.at(x, y, z);
                    char c = symbol(state);
                    if (c != '.') {
                        any = true;
                    }
                    if (walker.reached.contains(pos)) {
                        c = '*';
                    }
                    if (marks.contains(pos)) {
                        c = walker.near(pos) ? 'R' : '!';
                    }
                    row.append(c);
                }
                rows.add(row.toString());
            }
            if (any) {
                lines.add(head.toString());
                lines.addAll(rows);
            }
        }
        lines.add("");
        lines.add("Recorded places that are not reachable, with the blocks around them (y, y+1):");
        for (BlockPos mark : marks) {
            if (walker.near(mark)) {
                continue;
            }
            lines.add("  " + mark.toShortString() + " (rows z " + (mark.getZ() - 4) + ".." + (mark.getZ() + 4) + ", columns x "
                    + (mark.getX() - 4) + ".." + (mark.getX() + 4) + ")");
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    StringBuilder row = new StringBuilder("    ");
                    for (int dx = -4; dx <= 4; dx++) {
                        BlockState state = walker.at(mark.getX() + dx, mark.getY() + dy, mark.getZ() + dz);
                        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        row.append(String.format("%-15s", id.length() > 14 ? id.substring(0, 14) : id));
                    }
                    lines.add(row.toString());
                }
                lines.add("");
            }
        }
        Path dir = level.getServer().getServerDirectory().resolve("livingcities-debug");
        Files.createDirectories(dir);
        Path file = dir.resolve("dump-city-" + city.number() + "-plot-" + plotId + ".txt");
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    private static char symbol(BlockState state) {
        if (state.isAir()) {
            return '.';
        }
        Block block = state.getBlock();
        if (block instanceof BedBlock) {
            return 'B';
        }
        if (block instanceof DoorBlock || block instanceof dev.livingcities.furniture.HotelDoorBlock) {
            return 'D';
        }
        if (block instanceof LadderBlock || block instanceof ScaffoldingBlock) {
            return 'H';
        }
        if (block instanceof net.minecraft.world.level.block.StairBlock) {
            return 's';
        }
        if (block instanceof FenceBlock || block instanceof WallBlock || block instanceof net.minecraft.world.level.block.IronBarsBlock) {
            return '|';
        }
        if (state.is(Blocks.WATER)) {
            return '~';
        }
        double top = Walker.top(state);
        if (top == 0.0) {
            return ',';
        }
        return top <= 0.5625 ? '_' : '#';
    }

    /** Blocks the game may legitimately change after generation (growth, snow, connected states are ignored anyway). */
    private static boolean equivalent(Block expected, Block actual) {
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(actual).getPath().startsWith("painting_")) {
            return true;
        }
        return expected == Blocks.GRASS_BLOCK && (actual == Blocks.DIRT || actual == Blocks.SNOW)
                || expected == Blocks.DIRT && actual == Blocks.GRASS_BLOCK
                || expected == Blocks.WATER || expected == Blocks.FARMLAND;
    }

    private static void checkRecord(String label, PlotRecord record, Walker walker, Map<BlockPos, BlockState> blocks,
                                    List<String> problems) {
        List<String> missed = new ArrayList<>();
        int checked = 0;
        for (BlockPos entrance : record.entrances()) {
            checked++;
            if (!walker.near(entrance)) {
                missed.add("entrance " + entrance.toShortString());
            }
        }
        List<BlockPos> beds = new ArrayList<>(record.beds());
        List<BlockPos> doors = new ArrayList<>();
        for (UnitRecord unit : record.units()) {
            doors.add(unit.entrance());
            beds.addAll(unit.beds());
        }
        for (BlockPos door : doors) {
            checked++;
            if (!walker.near(door)) {
                missed.add("unit door " + door.toShortString());
            }
        }
        int badBeds = 0;
        for (BlockPos bed : beds) {
            checked++;
            BlockState state = blocks.get(bed);
            if (state == null || !(state.getBlock() instanceof BedBlock)) {
                badBeds++;
            }
            if (!walker.near(bed)) {
                missed.add("bed " + bed.toShortString());
            }
        }
        for (WorkSpot spot : record.workSpots()) {
            checked++;
            if (!walker.near(spot.pos())) {
                missed.add("work " + spot.role() + " " + spot.pos().toShortString());
            }
        }
        if (!missed.isEmpty()) {
            StringBuilder sb = new StringBuilder(label + ": " + missed.size() + " of " + checked + " recorded places unreachable:");
            for (int i = 0; i < Math.min(SAMPLE, missed.size()); i++) {
                sb.append(" [").append(missed.get(i)).append(']');
            }
            problems.add(sb.toString());
        }
        if (badBeds > 0) {
            problems.add(label + ": " + badBeds + " recorded beds without a bed block");
        }
    }

    private static void generateChunks(ServerLevel level, CityRecord city) {
        BoundingBox b = city.bounds();
        for (int cx = (b.minX() - 16) >> 4; cx <= (b.maxX() + 16) >> 4; cx++) {
            for (int cz = (b.minZ() - 16) >> 4; cz <= (b.maxZ() + 16) >> 4; cz++) {
                level.getChunk(cx, cz, ChunkStatus.FULL, true);
            }
        }
    }

    /** Flood fill of the places a player can stand on, starting from the street around the plot. */
    private static final class Walker {
        private final Map<BlockPos, BlockState> blocks;
        private final PlotSpec plot;
        private final int baseY;
        private final int maxY;
        final Set<BlockPos> reached = new HashSet<>();
        int highest;

        Walker(Map<BlockPos, BlockState> blocks, PlotSpec plot, int baseY, int maxY) {
            this.blocks = blocks;
            this.plot = plot;
            this.baseY = baseY;
            this.maxY = maxY;
            this.highest = baseY;
        }

        private boolean inPlot(int x, int z) {
            return plot.contains(x, z);
        }

        private boolean inArea(int x, int z) {
            return x >= plot.minX() - 1 && x <= plot.maxX() + 1 && z >= plot.minZ() - 1 && z <= plot.maxZ() + 1;
        }

        BlockState at(int x, int y, int z) {
            BlockState state = blocks.get(new BlockPos(x, y, z));
            if (state != null) {
                return state;
            }
            if (!inPlot(x, z)) {
                return y <= baseY ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            }
            return y <= baseY ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }

        static double top(BlockState state) {
            // the real (player) shape: mod furniture reports a raised shape to mobs and context-free queries
            VoxelShape shape = "livingcities".equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getKey(state.getBlock()).getNamespace())
                    ? state.getBlockSupportShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                    : state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return shape.isEmpty() ? 0.0 : shape.max(net.minecraft.core.Direction.Axis.Y);
        }

        private static boolean opening(BlockState state) {
            Block block = state.getBlock();
            return block instanceof DoorBlock || block instanceof dev.livingcities.furniture.HotelDoorBlock || block instanceof FenceGateBlock || block instanceof TrapDoorBlock;
        }

        private static boolean climbable(BlockState state) {
            Block block = state.getBlock();
            return block instanceof LadderBlock || block instanceof ScaffoldingBlock || state.is(Blocks.VINE);
        }

        private boolean feet(BlockState state) {
            return opening(state) || climbable(state) || top(state) <= 0.5625;
        }

        private boolean head(BlockState state) {
            return opening(state) || climbable(state) || top(state) == 0.0;
        }

        boolean stand(int x, int y, int z) {
            BlockState feet = at(x, y, z);
            if (!feet(feet) || !head(at(x, y + 1, z))) {
                return false;
            }
            if (climbable(feet) || top(feet) > 0.0) {
                return true;
            }
            BlockState below = at(x, y - 1, z);
            Block block = below.getBlock();
            if (block instanceof FenceBlock || block instanceof WallBlock) {
                return false;
            }
            return top(below) >= 0.75 || climbable(below);
        }

        void flood() {
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            int y0 = baseY + 1;
            for (int x = plot.minX() - 1; x <= plot.maxX() + 1; x++) {
                for (int z = plot.minZ() - 1; z <= plot.maxZ() + 1; z++) {
                    if (!inPlot(x, z) && stand(x, y0, z)) {
                        BlockPos p = new BlockPos(x, y0, z);
                        if (reached.add(p)) {
                            queue.add(p);
                        }
                    }
                }
            }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                int x = p.getX();
                int y = p.getY();
                int z = p.getZ();
                if (inPlot(x, z)) {
                    highest = Math.max(highest, y - 1);
                }
                boolean climb = climbable(at(x, y, z));
                if (climb) {
                    visit(queue, x, y + 1, z);
                    visit(queue, x, y - 1, z);
                }
                boolean jump = head(at(x, y + 2, z));
                for (int[] d : dirs) {
                    int nx = x + d[0];
                    int nz = z + d[1];
                    if (!inArea(nx, nz)) {
                        continue;
                    }
                    BlockState step = at(nx, y, nz);
                    boolean stairs = step.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                            && step.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM;
                    if (jump || stairs || top(step) <= 0.5625 && top(at(x, y, z)) > 0.0) {
                        visit(queue, nx, y + 1, nz);
                    }
                    for (int dy = 0; dy >= -3; dy--) {
                        if (dy < 0 && !head(at(nx, y + dy + 1, nz))) {
                            break;
                        }
                        if (visit(queue, nx, y + dy, nz)) {
                            break;
                        }
                        if (!feet(at(nx, y + dy, nz))) {
                            break;
                        }
                    }
                }
            }
        }

        private boolean visit(ArrayDeque<BlockPos> queue, int x, int y, int z) {
            if (y < baseY - 6 || y > maxY + 2 || !stand(x, y, z)) {
                return false;
            }
            BlockPos p = new BlockPos(x, y, z);
            if (reached.add(p)) {
                queue.add(p);
            }
            return true;
        }

        /** Whether a standing place within one block (horizontally, and one up or down) of the position was reached. */
        boolean near(BlockPos pos) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (reached.contains(new BlockPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz))) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
    }
}
