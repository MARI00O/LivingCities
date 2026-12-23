package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Runs away from a player the citizen is afraid of: right after witnessing a crime, or whenever a player it
 * remembers as dangerous comes close.
 */
public final class CitizenFleeGoal extends Goal {
    private static final double SPEED = 0.85D;
    private static final double NOTICE_DISTANCE = 7.0D;
    private static final double SAFE_DISTANCE = 16.0D;
    private static final int SCAN_INTERVAL = 20;

    private final CitizenEntity citizen;
    private ServerPlayer threat;
    private int scanCooldown;
    private int repathCooldown;

    public CitizenFleeGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (citizen.chaseTarget() != null || !(citizen.level() instanceof ServerLevel level)) {
            return false;
        }
        UUID fleeing = citizen.fleeingFrom();
        if (fleeing != null && level.getPlayerByUUID(fleeing) instanceof ServerPlayer player
                && player.isAlive() && citizen.distanceTo(player) < SAFE_DISTANCE) {
            threat = player;
            return true;
        }
        if (--scanCooldown > 0) {
            return false;
        }
        scanCooldown = SCAN_INTERVAL;
        CitizenRecord record = citizen.record();
        if (record == null) {
            return false;
        }
        long gameTime = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || citizen.distanceTo(player) > NOTICE_DISTANCE) {
                continue;
            }
            RelationshipData data = SocialService.data(level.getServer()).existing(player.getUUID(), record.id());
            if (data != null && data.isAfraid(gameTime)) {
                threat = player;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return threat != null && threat.isAlive() && citizen.distanceTo(threat) < SAFE_DISTANCE
                && citizen.chaseTarget() == null;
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
        threat = null;
        citizen.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (threat == null || --repathCooldown > 0) {
            return;
        }
        repathCooldown = 15;
        Vec3 away = DefaultRandomPos.getPosAway(citizen, 16, 7, threat.position());
        if (away != null) {
            citizen.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
        }
    }
}
