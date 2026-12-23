package dev.livingcities.city;

import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.city.data.CityRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The sidewalk network of a generated city, computed from its street grid (see {@code CityGeometry}): every city
 * block is ringed by a sidewalk, and the corners of neighbouring rings face each other across a street. Passers-by
 * walk from corner to corner, along a ring or across the street.
 * <p>
 * A node is the corner of a city block: cell ({@code i}, {@code j}) and corner {@code c} (0 = north-west,
 * 1 = north-east, 2 = south-east, 3 = south-west).
 */
public final class Sidewalks {
    /** Distance between waypoints along a sidewalk, so citizens follow it instead of cutting across yards. */
    private static final int WAYPOINT_SPACING = 12;

    private Sidewalks() {
    }

    public record Node(int i, int j, int corner) {
        boolean west() {
            return corner == 0 || corner == 3;
        }

        boolean north() {
            return corner == 0 || corner == 1;
        }
    }

    public static int x(CityRecord city, Node node) {
        int cellWest = city.gridOriginX() + node.i() * city.pitch();
        return node.west() ? cellWest + city.streetWidth() - 1 : cellWest + city.pitch();
    }

    public static int z(CityRecord city, Node node) {
        int cellNorth = city.gridOriginZ() + node.j() * city.pitch();
        return node.north() ? cellNorth + city.streetWidth() - 1 : cellNorth + city.pitch();
    }

    /** The corner nearest to a position. */
    public static Node nearest(CityRecord city, int x, int z) {
        int n = Math.max(1, city.cells());
        int i = Mth.clamp(Math.floorDiv(x - city.gridOriginX() - city.streetWidth() / 2, city.pitch()), 0, n - 1);
        int j = Mth.clamp(Math.floorDiv(z - city.gridOriginZ() - city.streetWidth() / 2, city.pitch()), 0, n - 1);
        Node best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int c = 0; c < 4; c++) {
            Node node = new Node(i, j, c);
            double dx = x(city, node) - x;
            double dz = z(city, node) - z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = node;
            }
        }
        return best;
    }

    /** Corners reachable in one walk: the two neighbours on the same ring and the facing corners across the streets. */
    public static List<Node> neighbours(CityRecord city, Node node) {
        int n = city.cells();
        List<Node> result = new ArrayList<>(4);
        result.add(new Node(node.i(), node.j(), (node.corner() + 1) & 3));
        result.add(new Node(node.i(), node.j(), (node.corner() + 3) & 3));
        // Across the street running north-south: the mirrored corner of the cell to the west or east.
        int across = node.west() ? node.i() - 1 : node.i() + 1;
        if (across >= 0 && across < n) {
            result.add(new Node(across, node.j(), mirrorX(node.corner())));
        }
        int acrossZ = node.north() ? node.j() - 1 : node.j() + 1;
        if (acrossZ >= 0 && acrossZ < n) {
            result.add(new Node(node.i(), acrossZ, mirrorZ(node.corner())));
        }
        return result;
    }

    private static int mirrorX(int corner) {
        return switch (corner) {
            case 0 -> 1;
            case 1 -> 0;
            case 2 -> 3;
            default -> 2;
        };
    }

    private static int mirrorZ(int corner) {
        return switch (corner) {
            case 0 -> 3;
            case 3 -> 0;
            case 1 -> 2;
            default -> 1;
        };
    }

    /** A random next corner, avoiding going straight back unless it is the only way. */
    public static Node next(CityRecord city, Node node, @Nullable Node previous, RandomSource random) {
        List<Node> options = new ArrayList<>(neighbours(city, node));
        if (options.size() > 1 && previous != null) {
            options.remove(previous);
        }
        return options.get(random.nextInt(options.size()));
    }

    /** Waypoints (block x/z on the sidewalk) from one corner to the next, excluding the start, including the end. */
    public static List<int[]> waypoints(CityRecord city, Node from, Node to) {
        int x0 = x(city, from);
        int z0 = z(city, from);
        int x1 = x(city, to);
        int z1 = z(city, to);
        int length = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        int steps = Math.max(1, length / WAYPOINT_SPACING);
        List<int[]> points = new ArrayList<>(steps);
        for (int s = 1; s <= steps; s++) {
            points.add(new int[]{x0 + (x1 - x0) * s / steps, z0 + (z1 - z0) * s / steps});
        }
        return points;
    }

    /** A standable block on the sidewalk at (x, z), trying the neighbouring columns if that one is blocked. */
    @Nullable
    public static BlockPos stand(ServerLevel level, CityRecord city, int x, int z) {
        int y = city.baseY() + 1;
        BlockPos spot = CitizenPlaces.groundNear(level, x, z, y);
        if (spot != null) {
            return spot;
        }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            spot = CitizenPlaces.groundNear(level, x + d[0], z + d[1], y);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** A random point on a sidewalk edge near (x, z): somewhere along the ring of the city block there. */
    public static int[] randomPointNear(CityRecord city, int x, int z, RandomSource random) {
        Node node = nearest(city, x, z);
        Node other = neighbours(city, node).get(random.nextInt(2));
        int x0 = x(city, node);
        int z0 = z(city, node);
        int x1 = x(city, other);
        int z1 = z(city, other);
        double t = random.nextDouble();
        return new int[]{(int) Math.round(x0 + (x1 - x0) * t), (int) Math.round(z0 + (z1 - z0) * t)};
    }
}
