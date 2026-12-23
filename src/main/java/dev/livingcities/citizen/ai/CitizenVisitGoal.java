package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Carries out a {@link CitizenVisit}: walks to the target (in hops on long trips), then stands there facing the
 * given player, or sits down. A citizen that makes no progress is moved to the target when no player can see it;
 * if it is watched and stuck for long, the visit is marked as failed so its owner can react.
 */
public final class CitizenVisitGoal extends Goal {
    private static final double HOP_DISTANCE = 36.0D;
    private static final int HOP_LENGTH = 24;
    private static final int THINK_INTERVAL = 10;
    private static final int TELEPORT_AFTER = 200;
    private static final int FAIL_AFTER = 600;
    private static final double OBSERVE_DISTANCE = 24.0D;
    private static final double LOOK_RANGE = 16.0D;

    private final CitizenEntity citizen;
    @Nullable
    private CitizenVisit current;
    private int seenVersion = -1;
    private int thinkCooldown;
    private double bestDistance = Double.MAX_VALUE;
    private int stuckTicks;

    public CitizenVisitGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return citizen.visit() != null && !citizen.isSleeping() && citizen.chaseTarget() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        current = null;
        thinkCooldown = 0;
        if (citizen.getVehicle() instanceof SeatEntity) {
            citizen.stopRiding();
        }
    }

    @Override
    public void stop() {
        citizen.getNavigation().stop();
        if (citizen.getVehicle() instanceof SeatEntity) {
            citizen.stopRiding();
        }
        current = null;
    }

    @Override
    public void tick() {
        CitizenVisit visit = citizen.visit();
        if (visit == null || !(citizen.level() instanceof ServerLevel level)) {
            return;
        }
        if (visit != current || visit.version() != seenVersion) {
            current = visit;
            seenVersion = visit.version();
            bestDistance = Double.MAX_VALUE;
            stuckTicks = 0;
            thinkCooldown = 0;
            if (citizen.getVehicle() instanceof SeatEntity) {
                citizen.stopRiding();
            }
        }
        if (visit.arrived) {
            face(level, visit);
        }
        if (--thinkCooldown > 0) {
            return;
        }
        thinkCooldown = THINK_INTERVAL;
        think(level, visit);
    }

    private void think(ServerLevel level, CitizenVisit visit) {
        BlockPos target = visit.target();
        double distance = Math.sqrt(citizen.distanceToSqr(Vec3.atBottomCenterOf(target)));
        if (visit.arrived) {
            if (!visit.sit() && distance > visit.reach() + 1.5D) {
                visit.arrived = false;
            } else {
                if (level.getGameTime() >= visit.stayUntil()) {
                    citizen.endVisit(visit);
                }
                return;
            }
        }
        if (distance <= visit.reach() || visit.sit() && distance <= 1.8D) {
            arrive(level, visit);
            return;
        }
        if (distance < bestDistance - 0.5D) {
            bestDistance = distance;
            stuckTicks = 0;
        } else {
            stuckTicks += THINK_INTERVAL;
        }
        if (stuckTicks >= TELEPORT_AFTER && level.isLoaded(target)
                && !CitizenPlaces.isObserved(level, Vec3.atCenterOf(target), OBSERVE_DISTANCE)
                && !CitizenPlaces.isObserved(level, citizen.position(), OBSERVE_DISTANCE)) {
            citizen.getNavigation().stop();
            citizen.teleportTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
            arrive(level, visit);
            return;
        }
        if (stuckTicks >= FAIL_AFTER) {
            if (distance <= visit.reach() + 2.5D) {
                arrive(level, visit);
            } else {
                visit.failed = true;
                if (visit.stayUntil() == 0L) {
                    // A citizen on the way out just gives up and carries on.
                    citizen.endVisit(visit);
                }
            }
            return;
        }
        if (citizen.getNavigation().isDone() || stuckTicks > 0 && stuckTicks % 60 == 0) {
            move(level, target, distance);
        }
    }

    private void arrive(ServerLevel level, CitizenVisit visit) {
        citizen.getNavigation().stop();
        visit.arrived = true;
        visit.failed = false;
        stuckTicks = 0;
        if (visit.sit() && !SeatEntity.sit(level, visit.target(), citizen)) {
            visit.setSit(false);
        }
        if (level.getGameTime() >= visit.stayUntil()) {
            citizen.endVisit(visit);
        }
    }

    private void move(ServerLevel level, BlockPos target, double distance) {
        BlockPos goal = target;
        if (distance > HOP_DISTANCE) {
            Vec3 from = citizen.position();
            Vec3 flat = new Vec3(target.getX() + 0.5D - from.x, 0.0D, target.getZ() + 0.5D - from.z);
            if (flat.lengthSqr() > 1.0E-4D) {
                Vec3 step = flat.normalize().scale(HOP_LENGTH);
                BlockPos ground = CitizenPlaces.groundNear(level, (int) Math.floor(from.x + step.x), (int) Math.floor(from.z + step.z),
                        citizen.getBlockY());
                if (ground == null) {
                    Vec3 random = LandRandomPos.getPosTowards(citizen, HOP_LENGTH, 8, Vec3.atBottomCenterOf(target));
                    ground = random == null ? null : BlockPos.containing(random);
                }
                if (ground != null) {
                    goal = ground;
                }
            }
        }
        citizen.getNavigation().moveTo(goal.getX() + 0.5D, goal.getY(), goal.getZ() + 0.5D, citizen.walkSpeed());
    }

    private void face(ServerLevel level, CitizenVisit visit) {
        if (visit.lookAt() == null) {
            return;
        }
        // Usually a player; a shop customer looks at the citizen behind the counter.
        net.minecraft.world.entity.Entity other = level.getPlayerByUUID(visit.lookAt());
        if (other == null) {
            other = level.getEntity(visit.lookAt());
        }
        if (other != null && other.distanceToSqr(citizen) < LOOK_RANGE * LOOK_RANGE) {
            citizen.getLookControl().setLookAt(other, 30.0F, 30.0F);
        }
    }
}
