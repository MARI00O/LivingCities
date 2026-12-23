package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import org.jetbrains.annotations.Nullable;

/**
 * Two walkers briefly pause their existing goals. Both point to the same short-lived exchange on the server
 * thread, so either can cancel it without leaving a stranded listener. No world-wide list or saved references.
 */
public final class StreetChat {
    public static final int TURN = 60;
    private static final double RANGE = 3.25D;
    private static final double OBSERVER_RANGE = 24.0D;
    private final CitizenEntity owner;
    @Nullable private Conversation current;
    @Nullable private StreetExchange last;
    private long readyAt;

    public StreetChat(CitizenEntity owner) {
        this.owner = owner;
    }

    public void tick(ServerLevel level) {
        if (current != null) {
            current.update(level, owner);
            return;
        }
        // Spread the checks across ticks. Only roll for nearby walkers, and only search a few blocks.
        if ((owner.tickCount + owner.getId()) % 20 != 0 || owner.tickCount < 20 || owner.isReducedAi()
                || level.getGameTime() < readyAt || !available(owner)) {
            return;
        }
        double chance = LCGameplayConfig.CITIZENS.streetChatChance.get();
        if (chance == 0 || !CitizenPlaces.isObserved(level, owner.position(), OBSERVER_RANGE)) {
            return;
        }
        CitizenRecord record = owner.record();
        if (record == null || owner.getRandom().nextDouble() >= chance * inclination(record)) {
            return;
        }
        CitizenEntity nearest = null;
        double best = RANGE * RANGE;
        for (CitizenEntity other : level.getEntitiesOfClass(CitizenEntity.class, owner.getBoundingBox().inflate(RANGE, 1, RANGE))) {
            if (owner == other || other.inStreetChat() || level.getGameTime() < other.streetChat().readyAt
                    || !canWalkTogether(owner, other) || !canWalkTogether(other, owner)) {
                continue;
            }
            double distance = owner.distanceToSqr(other);
            if (distance < best && distance >= 1.0D && available(other) && visible(owner, other)) {
                best = distance;
                nearest = other;
            }
        }
        if (nearest != null && freeNow(level, owner) && freeNow(level, nearest)) {
            start(level, owner, nearest);
        }
    }

    private static double inclination(CitizenRecord record) {
        double base = record.has(PersonalityTrait.FRIENDLY) ? 1.7D : record.has(PersonalityTrait.SHY) ? 0.35D : 1.0D;
        return record.mood() < 30 || record.has(PersonalityTrait.GRUMPY) ? base * 0.55D : base;
    }

    private static boolean canWalkTogether(CitizenEntity a, CitizenEntity b) {
        return a.companion() == null || a.companion().equals(b.getUUID());
    }

    private static boolean available(CitizenEntity citizen) {
        if (!unoccupied(citizen) || !citizen.onGround() || citizen.isReducedAi()
                || citizen.level().getBlockState(citizen.blockPosition()).is(BlockTags.DOORS)) {
            return false;
        }
        if (citizen.isPasserby()) {
            return citizen.passerbyWalk() != null && citizen.passerbyWalk().availableForChat();
        }
        return citizen.routine() != null && citizen.routine().availableForChat();
    }

    private static boolean unoccupied(CitizenEntity c) {
        return c.isAlive() && !c.isRemoved() && !c.isNoAi() && !c.isSleeping() && !c.isPassenger() && !c.isVehicle()
                && !c.isInWaterOrBubble() && !c.isOnFire() && c.hurtTime == 0 && c.visit() == null
                && c.following() == null && c.fleeingFrom() == null && c.chaseTarget() == null && c.talkingWith().isEmpty();
    }

    private static boolean freeNow(ServerLevel level, CitizenEntity c) {
        CitizenRecord record = c.record();
        return record != null && (c.isPasserby() || CitizenSchedule.at(record, level.getDayTime(),
                CitizenSchedule.roleOf(level.getServer(), record)) == ScheduleBlock.FREE);
    }

    private static boolean visible(CitizenEntity a, CitizenEntity b) {
        return Math.abs(a.getY() - b.getY()) <= 0.65D && a.hasLineOfSight(b) && b.hasLineOfSight(a);
    }

    /** Two fresh passers-by from the preview command can talk before their first AI tick. */
    public static boolean startDemo(CitizenEntity a, CitizenEntity b) {
        if (!(a.level() instanceof ServerLevel level) || a.level() != b.level() || !a.isPasserby() || !b.isPasserby()
                || a.inStreetChat() || b.inStreetChat() || !unoccupied(a) || !unoccupied(b)
                || a.distanceToSqr(b) < 1.0D || a.distanceToSqr(b) > RANGE * RANGE || !visible(a, b)) {
            return false;
        }
        start(level, a, b);
        return true;
    }

    private static void start(ServerLevel level, CitizenEntity a, CitizenEntity b) {
        StreetChat first = a.streetChat();
        StreetChat second = b.streetChat();
        StreetExchange topic = StreetExchange.pick(level, a, b, first.last, second.last);
        Conversation pair = new Conversation(a, b, level.getGameTime(), topic);
        first.current = second.current = pair;
        first.last = second.last = topic;
        a.getNavigation().stop();
        b.getNavigation().stop();
        a.setStreetLine(topic.questionId());
        b.setStreetLine(-1);
    }

    public void end() {
        if (current != null) {
            long until = owner.level().getGameTime() + 20L * LCGameplayConfig.CITIZENS.streetChatCooldown.get();
            Conversation pair = current;
            pair.first.streetChat().release(until);
            pair.second.streetChat().release(until);
        }
    }

    private void release(long until) {
        current = null;
        readyAt = until;
        owner.setStreetLine(0);
    }

    private record Conversation(CitizenEntity first, CitizenEntity second, long start, StreetExchange topic) {
        void update(ServerLevel level, CitizenEntity self) {
            long age = level.getGameTime() - start;
            CitizenEntity partner = self == first ? second : first;
            if (age >= TURN * 2 || partner.level() != level || !unoccupied(self) || !partner.isAlive()
                    || self.distanceToSqr(partner) > 16.0D || !level.isPositionEntityTicking(partner.blockPosition())
                    || (self == first && age % 10 == 0 && (!visible(first, second)
                    || !freeNow(level, first) || !freeNow(level, second)))) {
                self.leaveStreetChat();
                return;
            }
            if (age >= TURN && first.streetLine() != null) {
                first.setStreetLine(-1);
                second.setStreetLine(topic.answerId());
            }
            self.getLookControl().setLookAt(partner, 35.0F, 30.0F);
        }
    }
}
