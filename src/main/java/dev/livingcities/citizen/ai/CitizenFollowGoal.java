package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.entity.CitizenEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Walks with a player: an invited citizen on a walk or a citizen escorted by a quest. Stops while the citizen is
 * in a conversation and catches up by teleporting (out of the player's way) when left far behind.
 */
public final class CitizenFollowGoal extends Goal {
    private static final double SPEED = 0.62D;
    private static final double FAST_SPEED = 0.8D;
    private static final double STOP_DISTANCE = 2.5D;
    private static final double TELEPORT_DISTANCE = 24.0D;

    private final CitizenEntity citizen;
    private int repathCooldown;

    public CitizenFollowGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private Player target() {
        UUID id = citizen.following();
        if (id == null || !(citizen.level() instanceof ServerLevel level)) {
            return null;
        }
        Player player = level.getPlayerByUUID(id);
        return player != null && player.isAlive() && !player.isSpectator() ? player : null;
    }

    @Override
    public boolean canUse() {
        return target() != null && citizen.chaseTarget() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        repathCooldown = 0;
        if (citizen.isPassenger()) {
            citizen.stopRiding();
        }
        if (citizen.isSleeping()) {
            citizen.stopSleeping();
        }
    }

    @Override
    public void stop() {
        citizen.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Player player = target();
        if (player == null) {
            return;
        }
        citizen.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (citizen.talkingWith().isPresent()) {
            citizen.getNavigation().stop();
            return;
        }
        double distance = citizen.distanceTo(player);
        if (distance > TELEPORT_DISTANCE && player.onGround() && citizen.level() instanceof ServerLevel level) {
            teleportNear(level, player);
            return;
        }
        if (distance < STOP_DISTANCE) {
            citizen.getNavigation().stop();
            return;
        }
        if (--repathCooldown <= 0) {
            repathCooldown = 10;
            citizen.getNavigation().moveTo(player, distance > 8.0D ? FAST_SPEED : SPEED);
        }
    }

    private void teleportNear(ServerLevel level, Player player) {
        BlockPos base = player.blockPosition();
        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = citizen.getRandom().nextInt(7) - 3;
            int dz = citizen.getRandom().nextInt(7) - 3;
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                continue;
            }
            BlockPos spot = CitizenPlaces.groundNear(level, base.getX() + dx, base.getZ() + dz, base.getY());
            if (spot != null) {
                citizen.getNavigation().stop();
                citizen.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, citizen.getYRot(), citizen.getXRot());
                return;
            }
        }
    }
}
