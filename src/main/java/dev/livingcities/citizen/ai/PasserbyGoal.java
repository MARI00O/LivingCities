package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.Sidewalks;
import dev.livingcities.city.data.CityRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Optional;

/**
 * The walk of a passer-by: from corner to corner along the sidewalks of a city ({@link Sidewalks}), now and then
 * stopping to look around or to rest on a bench. A passer-by with a companion (a child with its parent, two friends)
 * walks next to the companion instead. Outside cities it just strolls around.
 */
public final class PasserbyGoal extends Goal {
    private static final int THINK_INTERVAL = 10;
    private static final double REACH = 1.6D;
    private static final int SKIP_AFTER = 160;
    private static final double OBSERVE_DISTANCE = 32.0D;
    private static final double COMPANION_GAP = 2.2D;
    private static final double COMPANION_RANGE = 24.0D;

    private final CitizenEntity citizen;
    private final RandomSource random;
    private final Deque<BlockPos> waypoints = new ArrayDeque<>();
    @Nullable
    private Sidewalks.Node node;
    @Nullable
    private Sidewalks.Node previous;
    private boolean walking;
    private boolean replan = true;
    private int thinkCooldown;
    private double bestDistance = Double.MAX_VALUE;
    private int stuckTicks;
    private int skips;
    /** Standing still (looking around, resting on a bench, talking) until this many ticks have passed. */
    private int pauseTicks;
    @Nullable
    private Player talkPartner;
    @Nullable
    private BlockPos bench;

    public PasserbyGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        this.random = citizen.getRandom();
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (citizen.visit() != null) {
            return false;
        }
        CitizenRecord record = citizen.record();
        return record != null && record.passerby();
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
        walking = true;
        replan = true;
        thinkCooldown = 0;
    }

    @Override
    public void stop() {
        walking = false;
        citizen.leaveStreetChat();
        pauseTicks = 0;
        talkPartner = null;
        citizen.getNavigation().stop();
        leaveBench();
    }

    public boolean availableForChat() {
        return walking && talkPartner == null && bench == null;
    }

    /** Stops for a short chat with a player. */
    public void pauseFor(Player player, int ticks) {
        pauseTicks = Math.max(pauseTicks, ticks);
        talkPartner = player;
        citizen.getNavigation().stop();
    }

    /** Plan the walk again from the current position (after a visit). */
    public void replan() {
        replan = true;
        thinkCooldown = 0;
    }

    @Override
    public void tick() {
        if (citizen.inStreetChat()) {
            return;
        }
        if (bench != null && citizen.isPassenger() && talkPartner == null && citizen.tickCount % 20 == 0
                && citizen.level().isRainingAt(bench.above())) {
            leaveBench();
            pauseTicks = 0;
        }
        if (pauseTicks > 0) {
            pauseTicks--;
            if (talkPartner != null && talkPartner.isAlive() && citizen.distanceToSqr(talkPartner) < 64.0D) {
                citizen.getLookControl().setLookAt(talkPartner, 30.0F, 30.0F);
            }
            if (pauseTicks == 0) {
                talkPartner = null;
                leaveBench();
            }
            return;
        }
        if (--thinkCooldown > 0) {
            return;
        }
        thinkCooldown = THINK_INTERVAL;
        if (!(citizen.level() instanceof ServerLevel level)) {
            return;
        }
        Entity companion = companion(level);
        if (companion != null) {
            followCompanion(companion);
            return;
        }
        Optional<CityRecord> city = CityRegistry.cityAt(level, citizen.blockPosition());
        if (city.isEmpty()) {
            stroll();
            return;
        }
        walk(level, city.get());
    }

    // ------------------------------------------------------------------------------------------------ companion

    @Nullable
    private Entity companion(ServerLevel level) {
        if (citizen.companion() == null) {
            return null;
        }
        Entity entity = level.getEntity(citizen.companion());
        if (entity == null || !entity.isAlive() || entity.distanceToSqr(citizen) > COMPANION_RANGE * COMPANION_RANGE) {
            citizen.setCompanion(null);
            replan = true;
            return null;
        }
        return entity;
    }

    private void followCompanion(Entity companion) {
        if (citizen.distanceToSqr(companion) > COMPANION_GAP * COMPANION_GAP) {
            citizen.getNavigation().moveTo(companion, citizen.walkSpeed() * 1.1D);
        } else {
            citizen.getNavigation().stop();
            citizen.getLookControl().setLookAt(companion, 20.0F, 20.0F);
        }
    }

    // ------------------------------------------------------------------------------------------------ city walk

    private void walk(ServerLevel level, CityRecord city) {
        if (replan) {
            replan = false;
            waypoints.clear();
            bench = null;
            previous = null;
            node = Sidewalks.nearest(city, citizen.getBlockX(), citizen.getBlockZ());
            BlockPos start = Sidewalks.stand(level, city, Sidewalks.x(city, node), Sidewalks.z(city, node));
            if (start != null) {
                waypoints.add(start);
            }
            resetProgress();
        }
        if (waypoints.isEmpty()) {
            arriveAtCorner(level, city);
            if (pauseTicks > 0 || waypoints.isEmpty()) {
                return;
            }
        }
        BlockPos target = waypoints.peekFirst();
        double distance = Math.sqrt(citizen.distanceToSqr(Vec3.atBottomCenterOf(target)));
        if (distance <= REACH || target.equals(bench) && distance <= 2.0D) {
            waypoints.pollFirst();
            resetProgress();
            skips = 0;
            if (target.equals(bench)) {
                citizen.getNavigation().stop();
                if (CitizenPlaces.canReachSeat(level, citizen, target) && !level.isRainingAt(target.above())
                        && SeatEntity.sit(level, target, citizen)) {
                    pauseTicks = 300 + random.nextInt(500);
                } else {
                    bench = null;
                }
            }
            return;
        }
        if (distance < bestDistance - 0.5D) {
            bestDistance = distance;
            stuckTicks = 0;
        } else {
            stuckTicks += THINK_INTERVAL;
        }
        if (stuckTicks >= SKIP_AFTER) {
            resetProgress();
            if (target.equals(bench)) {
                // A failed detour should not teleport the walker onto furniture or keep it busy forever.
                bench = null;
                waypoints.pollFirst();
                citizen.getNavigation().stop();
                return;
            }
            if (!CitizenPlaces.isObserved(level, citizen.position(), OBSERVE_DISTANCE)
                    && !CitizenPlaces.isObserved(level, Vec3.atCenterOf(target), OBSERVE_DISTANCE)) {
                citizen.teleportTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
                waypoints.pollFirst();
                return;
            }
            waypoints.pollFirst();
            if (++skips >= 3) {
                skips = 0;
                replan = true;
            }
            return;
        }
        if (citizen.getNavigation().isDone() || stuckTicks > 0 && stuckTicks % 60 == 0) {
            citizen.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, citizen.walkSpeed());
        }
    }

    /** Reached a corner: maybe stop for a moment, then pick the next stretch of sidewalk. */
    private void arriveAtCorner(ServerLevel level, CityRecord city) {
        if (node == null) {
            replan = true;
            return;
        }
        float roll = random.nextFloat();
        if (roll < 0.10F) {
            pauseTicks = 40 + random.nextInt(100);
            citizen.getNavigation().stop();
        } else if (roll < 0.16F && !level.isRaining()) {
            BlockPos seat = CitizenPlaces.findOutdoorSeat(level, citizen.blockPosition(), 10, 4, random);
            if (seat != null && seat.distSqr(citizen.blockPosition()) < 144.0D) {
                bench = seat;
                if (CitizenPlaces.canReachSeat(level, citizen, seat) && SeatEntity.sit(level, seat, citizen)) {
                    citizen.getNavigation().stop();
                    pauseTicks = 300 + random.nextInt(500);
                    return;
                }
                waypoints.add(seat);
                waypoints.add(citizen.blockPosition());
            }
        }
        Sidewalks.Node next = Sidewalks.next(city, node, previous, random);
        for (int[] point : Sidewalks.waypoints(city, node, next)) {
            BlockPos spot = Sidewalks.stand(level, city, point[0], point[1]);
            if (spot != null) {
                waypoints.add(spot);
            }
        }
        previous = node;
        node = next;
        resetProgress();
    }

    // ------------------------------------------------------------------------------------------------ outside cities

    private void stroll() {
        if (citizen.getNavigation().isDone() && random.nextInt(4) == 0) {
            Vec3 spot = LandRandomPos.getPos(citizen, 12, 5);
            if (spot != null) {
                citizen.getNavigation().moveTo(spot.x, spot.y, spot.z, citizen.walkSpeed());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void leaveBench() {
        if (bench != null && citizen.getVehicle() instanceof SeatEntity) {
            citizen.stopRiding();
        }
        bench = null;
    }

    private void resetProgress() {
        bestDistance = Double.MAX_VALUE;
        stuckTicks = 0;
    }
}
