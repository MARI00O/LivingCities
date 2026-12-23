package dev.livingcities.citizen.ai;

import com.mojang.datafixers.util.Pair;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCPoiTypes;
import dev.livingcities.registry.LCTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** World queries used by citizens: points of interest, seats, standing spots and player visibility. */
public final class CitizenPlaces {
    private static final int SEAT_VERTICAL_RANGE = 3;
    private static final int MAX_SEAT_CANDIDATES = 12;

    private CitizenPlaces() {
    }

    // ------------------------------------------------------------------------------------------------ points of interest

    /** Up to {@code max} positions of a POI type, nearest first. */
    public static List<BlockPos> nearby(ServerLevel level, ResourceKey<PoiType> type, BlockPos center, int radius, int max) {
        return level.getPoiManager()
                .findAllClosestFirstWithType((Holder<PoiType> holder) -> holder.is(type), pos -> true, center, radius, PoiManager.Occupancy.ANY)
                .limit(max)
                .map(Pair::getSecond)
                .toList();
    }

    /** A random one of the few nearest POIs, so citizens do not all crowd the same shop. */
    @Nullable
    public static BlockPos pickNearby(ServerLevel level, ResourceKey<PoiType> type, BlockPos center, int radius,
                                      RandomSource random, @Nullable BlockPos exclude) {
        List<BlockPos> found = new ArrayList<>(nearby(level, type, center, radius, 4));
        if (exclude != null) {
            found.remove(exclude);
        }
        if (found.isEmpty()) {
            return null;
        }
        // Nearer places are more likely: index 0 has weight 4, index 3 weight 1.
        int total = 0;
        for (int i = 0; i < found.size(); i++) {
            total += 4 - i;
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < found.size(); i++) {
            roll -= 4 - i;
            if (roll < 0) {
                return found.get(i);
            }
        }
        return found.getFirst();
    }

    public static boolean hasNearby(ServerLevel level, ResourceKey<PoiType> type, BlockPos center, int radius) {
        return !nearby(level, type, center, radius, 1).isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ seats

    /** Whether the block can be sat on at all (ignoring occupancy and head room). */
    public static boolean isSeat(BlockState state) {
        if (!state.is(LCTags.Blocks.CITIZEN_SEATS)) {
            return false;
        }
        if (state.getBlock() instanceof StairBlock) {
            return state.getValue(StairBlock.HALF) == Half.BOTTOM;
        }
        if (state.getBlock() instanceof SlabBlock) {
            return state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
        }
        return true;
    }

    /** SeatEntity checks occupancy, but only the caller knows where the rider came from. */
    static boolean canReachSeat(ServerLevel level, CitizenEntity citizen, BlockPos seat) {
        if (!level.isLoaded(seat) || citizen.distanceToSqr(Vec3.atBottomCenterOf(seat)) > 4.0D) {
            return false;
        }
        Vec3 aboveSeat = Vec3.atBottomCenterOf(seat).add(0.0D, 1.1D, 0.0D);
        // The seat itself may have a raised collision box for mobs (MobBlocking).
        var hit = level.clip(new ClipContext(citizen.getEyePosition(), aboveSeat, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, citizen));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(seat);
    }

    /** Whether someone could sit down on the block right now. */
    public static boolean isFreeSeat(Level level, BlockPos pos) {
        BlockState seat = level.getBlockState(pos);
        if (!isSeat(seat)) {
            return false;
        }
        BlockPos above = pos.above();
        BlockState overhead = level.getBlockState(above);
        // The aligned rear pane occupies only the last two pixels behind the backrest.
        boolean rearPane = seat.getBlock() instanceof ParkBenchBlock && overhead.is(LCBlocks.SHELTER_WINDOW.get())
                && seatFacing(seat) == seatFacing(overhead);
        return (rearPane || overhead.getCollisionShape(level, above).isEmpty()) && !SeatEntity.isOccupied(level, pos);
    }

    /** The direction someone sitting on the block looks to. */
    public static Direction seatFacing(BlockState state) {
        if (state.getBlock() instanceof StairBlock) {
            return state.getValue(StairBlock.FACING).getOpposite();
        }
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            return state.getValue(HorizontalDirectionalBlock.FACING);
        }
        return Direction.NORTH;
    }

    /**
     * A free seat near {@code center}: benches (POI, up to the place radius) and stairs or other tagged blocks
     * (scanned, up to the seat radius). One of the three nearest is chosen at random.
     */
    @Nullable
    public static BlockPos findSeat(ServerLevel level, BlockPos center, int benchRadius, int scanRadius, RandomSource random) {
        return findSeat(level, center, benchRadius, scanRadius, random, false);
    }

    /** Like {@link #findSeat} but only seats under the open sky: passers-by do not walk into buildings to sit. */
    @Nullable
    public static BlockPos findOutdoorSeat(ServerLevel level, BlockPos center, int benchRadius, int scanRadius, RandomSource random) {
        return findSeat(level, center, benchRadius, scanRadius, random, true);
    }

    @Nullable
    private static BlockPos findSeat(ServerLevel level, BlockPos center, int benchRadius, int scanRadius, RandomSource random,
                                     boolean outdoors) {
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos bench : nearby(level, LCPoiTypes.PARK_BENCH.getKey(), center, benchRadius, 6)) {
            if (level.isLoaded(bench) && isFreeSeat(level, bench) && (!outdoors || level.canSeeSky(bench.above()))) {
                candidates.add(bench);
            }
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -SEAT_VERTICAL_RANGE; dy <= SEAT_VERTICAL_RANGE && candidates.size() < MAX_SEAT_CANDIDATES; dy++) {
            for (int dx = -scanRadius; dx <= scanRadius; dx++) {
                for (int dz = -scanRadius; dz <= scanRadius; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(cursor)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(cursor);
                    if (isSeat(state) && !(state.getBlock() instanceof ParkBenchBlock) && isFreeSeat(level, cursor)
                            && (!outdoors || level.canSeeSky(cursor.above()))) {
                        candidates.add(cursor.immutable());
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        return candidates.get(random.nextInt(Math.min(3, candidates.size())));
    }

    // ------------------------------------------------------------------------------------------------ positions

    /** The block in front of a block with a horizontal {@code facing} (where a customer stands). */
    public static BlockPos frontOf(BlockState state, BlockPos pos) {
        return state.hasProperty(HorizontalDirectionalBlock.FACING)
                ? pos.relative(state.getValue(HorizontalDirectionalBlock.FACING)) : pos.north();
    }

    /** The block behind a block with a horizontal {@code facing} (where a shopkeeper stands). */
    public static BlockPos behindOf(BlockState state, BlockPos pos) {
        return state.hasProperty(HorizontalDirectionalBlock.FACING)
                ? pos.relative(state.getValue(HorizontalDirectionalBlock.FACING).getOpposite()) : pos.south();
    }

    /**
     * The side of a work spot with the desk, counter or lectern to face: a neighbouring block with collision that is
     * not a wall (no full block above it), a door or another seat. {@code preferred} is tried first.
     */
    @Nullable
    public static Direction workSurface(BlockGetter level, BlockPos stand, @Nullable Direction preferred) {
        List<Direction> order = new ArrayList<>(4);
        if (preferred != null) {
            order.add(preferred);
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (direction != preferred) {
                order.add(direction);
            }
        }
        for (Direction direction : order) {
            BlockPos side = stand.relative(direction);
            BlockState state = level.getBlockState(side);
            if (state.getCollisionShape(level, side).isEmpty() || state.getBlock() instanceof DoorBlock || isSeat(state)) {
                continue;
            }
            BlockPos above = side.above();
            if (level.getBlockState(above).isCollisionShapeFullBlock(level, above)) {
                continue;
            }
            return direction;
        }
        return null;
    }

    /**
     * Where a citizen appears to work at the marked work block: behind a Shop Counter, next to the office chair of
     * a desk (the routine then sits down), otherwise the marked standing spot.
     */
    @Nullable
    public static BlockPos workArrival(Level level, BlockPos work) {
        if (!level.isLoaded(work)) {
            return null;
        }
        BlockState state = level.getBlockState(work);
        if (state.getBlock() instanceof dev.livingcities.shop.ShopCounterBlock) {
            return behindOf(state, work);
        }
        BlockPos stand = standSpot(level, work);
        if (isSeat(level.getBlockState(stand))) {
            BlockPos free = standableNear(level, stand, 2);
            return free != null ? free : stand;
        }
        return stand;
    }

    /** The nearest standable spot within {@code radius} blocks horizontally (and one up or down), or {@code null}. */
    @Nullable
    public static BlockPos standableNear(BlockGetter level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy : new int[]{0, -1, 1}) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && dy == 0) {
                        continue;
                    }
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!isStandable(level, cursor) || CitizenUnstuck.isObstacle(level.getBlockState(cursor.below()))) {
                        continue;
                    }
                    double distance = dx * dx + dz * dz + dy * dy * 2.0D;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = cursor.immutable();
                    }
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /** Where to stand for a marked block: the block itself if it has no collision, otherwise the one above. */
    public static BlockPos standSpot(BlockGetter level, BlockPos marked) {
        return level.getBlockState(marked).getCollisionShape(level, marked).isEmpty() ? marked : marked.above();
    }

    /** Solid ground below and two blocks of free space. */
    public static boolean isStandable(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    /** A standable spot in the column (x, z) near height {@code aroundY}, or {@code null}. */
    @Nullable
    public static BlockPos groundNear(ServerLevel level, int x, int z, int aroundY) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, aroundY, z);
        if (!level.isLoaded(cursor)) {
            return null;
        }
        for (int dy = 0; dy <= 8; dy++) {
            for (int sign : new int[]{1, -1}) {
                cursor.setY(aroundY + dy * sign);
                if (isStandable(level, cursor)) {
                    return cursor.immutable();
                }
                if (dy == 0) {
                    break;
                }
            }
        }
        return null;
    }

    /** Whether any player (not spectating) is within {@code distance} of the point. */
    public static boolean isObserved(ServerLevel level, Vec3 point, double distance) {
        double max = distance * distance;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(point) < max) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a player could notice something appearing or vanishing at the point: a player closer than
     * {@code near}, or one within {@code far} who faces it with a clear line of sight.
     */
    public static boolean isNoticeable(ServerLevel level, Vec3 point, double near, double far) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            double distance = player.distanceToSqr(point);
            if (distance < near * near) {
                return true;
            }
            if (distance > far * far) {
                continue;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);
            Vec3 to = point.subtract(eye);
            if (to.normalize().dot(look) < 0.25D) {
                continue;
            }
            HitResult hit = level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }
}
