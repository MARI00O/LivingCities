package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.content.street.StreetFurnitureBlock;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.property.MailboxBlock;
import dev.livingcities.shop.ShopCounterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Watches a citizen that should be walking and frees it when it is stuck, whatever goal moves it.
 * <ul>
 *     <li>Standing on (or inside) a bench, a piece of furniture, a counter or street furniture: steps down to the
 *     nearest free floor next to it.</li>
 *     <li>Not moving although the navigation has a path (snagged on a corner, blocked by another citizen or a
 *     player): first the path is computed again, then the citizen sidesteps onto the next path node or a free
 *     neighbouring block, and finally the navigation is stopped so the goal plans anew.</li>
 * </ul>
 * Checks run twice a second on the server and cost a few block reads.
 */
public final class CitizenUnstuck {
    private static final int INTERVAL = 10;
    private static final double MOVED = 0.15D;
    private static final int REPATH_AT = 4;
    private static final int SIDESTEP_AT = 8;
    private static final int GIVE_UP_AT = 14;

    private final CitizenEntity citizen;
    @Nullable
    private Vec3 last;
    private int stillChecks;

    public CitizenUnstuck(CitizenEntity citizen) {
        this.citizen = citizen;
    }

    public void tick(ServerLevel level) {
        if ((citizen.tickCount + citizen.getId()) % INTERVAL != 0) {
            return;
        }
        if (citizen.isPassenger() || citizen.isSleeping() || !citizen.isAlive() || citizen.isVehicle()) {
            reset();
            return;
        }
        if (onObstacle(level) && stepOff(level)) {
            reset();
            return;
        }
        PathNavigation navigation = citizen.getNavigation();
        if (navigation.isDone()) {
            reset();
            return;
        }
        Vec3 position = citizen.position();
        if (last != null && horizontal(position, last) < MOVED) {
            stillChecks++;
        } else {
            stillChecks = 0;
            last = position;
        }
        if (stillChecks == REPATH_AT) {
            navigation.recomputePath();
        } else if (stillChecks == SIDESTEP_AT) {
            sidestep(level, navigation);
        } else if (stillChecks >= GIVE_UP_AT) {
            navigation.stop();
            reset();
        }
    }

    private void reset() {
        stillChecks = 0;
        last = null;
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ------------------------------------------------------------------------------------------------ on top of things

    /** Blocks nobody should stand on or in: they are not floors. */
    public static boolean isObstacle(BlockState state) {
        if (state.getBlock() instanceof FurnitureBlock furniture) {
            return !furniture.type().isPassable();
        }
        return state.getBlock() instanceof ParkBenchBlock || state.getBlock() instanceof StreetFurnitureBlock
                || state.getBlock() instanceof MailboxBlock || state.getBlock() instanceof ShopCounterBlock;
    }

    private boolean onObstacle(ServerLevel level) {
        BlockPos feet = citizen.blockPosition();
        return isObstacle(level.getBlockState(feet)) || citizen.onGround() && isObstacle(level.getBlockState(citizen.getOnPos()));
    }

    /** Moves to the nearest free floor around, preferring spots without other citizens. */
    private boolean stepOff(ServerLevel level) {
        BlockPos from = citizen.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    cursor.set(from.getX() + dx, from.getY() + dy, from.getZ() + dz);
                    if (!usable(level, cursor)) {
                        continue;
                    }
                    double distance = dx * dx + dz * dz + Math.abs(dy) * 1.5D;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = cursor.immutable();
                    }
                }
            }
        }
        if (best == null) {
            return false;
        }
        moveTo(best);
        return true;
    }

    private boolean usable(ServerLevel level, BlockPos pos) {
        return CitizenPlaces.isStandable(level, pos) && !isObstacle(level.getBlockState(pos.below()))
                && !isObstacle(level.getBlockState(pos)) && free(level, pos);
    }

    private boolean free(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(CitizenEntity.class, new AABB(pos), other -> other != citizen).isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ snagged

    /** Hops onto the next node of the path, or onto a free neighbouring block that is closer to the destination. */
    private void sidestep(ServerLevel level, PathNavigation navigation) {
        Path path = navigation.getPath();
        BlockPos here = citizen.blockPosition();
        if (path != null && !path.isDone()) {
            for (int i = path.getNextNodeIndex(); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 2); i++) {
                BlockPos node = path.getNodePos(i);
                if (node.distManhattan(here) <= 2 && !node.equals(here) && usable(level, node)) {
                    moveTo(node);
                    navigation.recomputePath();
                    return;
                }
            }
        }
        BlockPos destination = navigation.getTargetPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int dy = 0; dy >= -1; dy--) {
                BlockPos side = here.relative(direction).above(dy);
                if (!usable(level, side)) {
                    continue;
                }
                double distance = destination != null ? side.distSqr(destination) : 0.0D;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = side;
                }
                break;
            }
        }
        if (best != null) {
            moveTo(best);
            navigation.recomputePath();
        }
    }

    private void moveTo(BlockPos pos) {
        citizen.teleportTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }
}
