package dev.livingcities.citizen.ai;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * An order for a citizen to walk somewhere and stay there for a while, given by code outside the daily routine:
 * a customer walking up to a player's cash register, a patient waiting at the doctor's desk, a parcel recipient at
 * the door. While a visit is set, {@link CitizenVisitGoal} overrides the routine (or the passer-by walk); when it
 * ends, the citizen carries on with what it was doing. Server only, not saved.
 */
public final class CitizenVisit {
    /** Stay until the visit is changed or cleared by its owner. */
    public static final long FOREVER = Long.MAX_VALUE;

    private BlockPos target;
    private double reach = 1.3D;
    @Nullable
    private UUID lookAt;
    private boolean sit;
    private long stayUntil = FOREVER;
    private int version;
    // Progress, maintained by the goal.
    boolean arrived;
    boolean failed;

    public CitizenVisit(BlockPos target) {
        this.target = target.immutable();
    }

    /** Where to go. Changing it makes the citizen walk again. */
    public BlockPos target() {
        return target;
    }

    public CitizenVisit setTarget(BlockPos target) {
        if (!target.equals(this.target)) {
            this.target = target.immutable();
            arrived = false;
            failed = false;
            version++;
        }
        return this;
    }

    public double reach() {
        return reach;
    }

    public CitizenVisit setReach(double reach) {
        this.reach = reach;
        return this;
    }

    /** The player (or other entity, e.g. a shopkeeper) to face after arriving, if any. */
    @Nullable
    public UUID lookAt() {
        return lookAt;
    }

    public CitizenVisit setLookAt(@Nullable UUID player) {
        this.lookAt = player;
        return this;
    }

    /** Whether to sit down on the target block (a seat) on arrival. */
    public boolean sit() {
        return sit;
    }

    public CitizenVisit setSit(boolean sit) {
        this.sit = sit;
        return this;
    }

    /** Game time after which the visit ends on its own once the citizen has arrived (0 = right on arrival). */
    public long stayUntil() {
        return stayUntil;
    }

    public CitizenVisit setStayUntil(long gameTime) {
        this.stayUntil = gameTime;
        return this;
    }

    /** Increases whenever the target changes. */
    int version() {
        return version;
    }

    /** Whether the citizen stands (or sits) at the target. */
    public boolean arrived() {
        return arrived;
    }

    /** Whether the citizen could not reach the target for a long time while being watched. */
    public boolean failed() {
        return failed;
    }
}
