package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.crime.CrimeService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.UUID;

/** A police officer runs after the player it was sent for and fines them when it catches up. */
public final class PoliceChaseGoal extends Goal {
    private static final double BASE_SPEED = 0.7D;
    private static final double ARREST_DISTANCE = 1.9D;

    private final CitizenEntity officer;
    private int repathCooldown;

    public PoliceChaseGoal(CitizenEntity officer) {
        this.officer = officer;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private ServerPlayer target() {
        UUID id = officer.chaseTarget();
        if (id == null || !(officer.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() ? player : null;
    }

    @Override
    public boolean canUse() {
        return target() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        repathCooldown = 0;
        if (officer.isPassenger()) {
            officer.stopRiding();
        }
        if (officer.isSleeping()) {
            officer.stopSleeping();
        }
    }

    @Override
    public void stop() {
        officer.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ServerPlayer player = target();
        if (player == null) {
            return;
        }
        officer.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (officer.distanceTo(player) <= ARREST_DISTANCE) {
            CrimeService.arrest(player, officer);
            return;
        }
        if (--repathCooldown <= 0) {
            repathCooldown = 8;
            officer.getNavigation().moveTo(player, BASE_SPEED * LCGameplayConfig.CRIME.policeSpeed.get());
        }
    }
}
