package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.city.JobRole;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCPoiTypes;
import dev.livingcities.shop.ShopBlockEntity;
import dev.livingcities.shop.ShopCounterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.registry.LCItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The citizen's daily routine: a small state machine driven by {@link CitizenSchedule}.
 * <p>
 * Every {@code aiUpdateIntervalTicks} (three times less often when no player is near) the goal decides what the
 * citizen should be doing, picks a destination and lets the navigation walk there. Long trips are split into hops so
 * the path finder never searches huge areas. A citizen that cannot reach its destination either gives up (errands),
 * waits and retries (home and work) or, when no player can see it, moves there directly.
 * <p>
 * Activities: sleeping in the home bed, morning/evening at home, working, lunch in a nearby café, and free-time
 * errands: shopping at a Shop Counter, using an ATM, walks to parks and squares, and resting on benches or stairs.
 * <p>
 * Work happens at a <em>post</em>: shopkeepers stand exactly behind their counter facing the customers, desk workers sit
 * on the office chair of their desk and type, counter staff (bank, agency, reception) stand behind their counter; all of
 * them keep still, cannot be pushed away and now and then busy their hands. Officers and factory or warehouse workers
 * walk around their post. Long trips that no player can notice at either end are skipped (the citizen simply is there),
 * so workers are at their posts on time instead of crossing the whole city.
 */
public final class CitizenRoutineGoal extends Goal {
    private static final double WALK_SPEED = 0.5D;
    private static final double HOP_DISTANCE = 40.0D;
    private static final int HOP_LENGTH = 28;
    private static final int STUCK_LIMIT = 400;
    private static final int MAX_REPLANS = 6;
    private static final int RETRY_DELAY = 600;
    private static final int IDLE_RETRY = 200;
    private static final double OBSERVE_DISTANCE = 48.0D;
    private static final int MAX_CATCH_UP_DISTANCE = 256;
    private static final double WORK_DRIFT = 2.5D;
    /** Officers walk around their post within this distance. */
    private static final double PATROL_DRIFT = 8.0D;
    private static final double COUNTER_DUTY_DISTANCE = 3.5D;
    /** How long a shopper at the counter waits for the seller, in ticks. */
    private static final int WAIT_FOR_SELLER = 400;
    /** A worker pushed or drifted farther than this from the post walks back. */
    private static final double POST_DRIFT = 1.6D;
    /** Close enough to the exact post to stop adjusting. */
    private static final double POST_EXACT = 0.45D;
    /** Trips longer than this are skipped when no player can notice the citizen leave or arrive. */
    private static final double SKIP_TRIP_DISTANCE = 20.0D;
    private static final double NOTICE_NEAR = 20.0D;
    private static final double NOTICE_FAR = 96.0D;
    /** Players this close to a worker get looked at. */
    private static final double CUSTOMER_DISTANCE = 5.0D;

    /** How the citizen spends the working day at the workplace. */
    private enum Post {
        /** Behind a Shop Counter, facing the customers. */
        COUNTER,
        /** On the office chair at a desk. */
        SEAT,
        /** Standing at the marked spot (behind a reception counter, at a lectern). */
        STAND,
        /** Walking around the post (officers, factory and warehouse workers). */
        ROAM
    }

    private final CitizenEntity citizen;
    private final RandomSource random;

    private CitizenActivity activity = CitizenActivity.IDLE;
    @Nullable
    private BlockPos target;
    private double arriveDistance = 1.5D;
    private boolean arrived;
    private boolean errandDone;
    private boolean forceReplan = true;
    @Nullable
    private BlockPos place;
    @Nullable
    private Vec3 lookTarget;
    private int performTicks;
    private int walkLegs;
    private boolean sleptInBed;
    private boolean complainedNoBed;

    private int thinkCooldown;
    private double bestDistance = Double.MAX_VALUE;
    private int stuckTicks;
    private int replans;
    private long retryAt;
    private long idleUntil;

    private int pauseTicks;
    @Nullable
    private Player talkPartner;
    private int heldTicks;

    private Post post = Post.STAND;
    @Nullable
    private BlockPos workSeat;
    @Nullable
    private Direction workFacing;
    private int settleTries;
    @Nullable
    private JobRole role;
    private boolean roleResolved;
    @Nullable
    private Player customer;
    private int customerCheck;

    public CitizenRoutineGoal(CitizenEntity citizen) {
        this.citizen = citizen;
        this.random = citizen.getRandom();
        setFlags(EnumSet.of(Flag.MOVE));
    }

    // ------------------------------------------------------------------------------------------------ Goal

    @Override
    public boolean canUse() {
        CitizenRecord record = citizen.record();
        return LCGameplayConfig.CITIZENS.dailyRoutines.get() && record != null && !record.passerby();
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
        forceReplan = true;
        thinkCooldown = 0;
    }

    @Override
    public void stop() {
        citizen.leaveStreetChat();
        if (citizen.level() instanceof ServerLevel level) {
            releaseCounter(level);
        }
        leaveSeat();
        if (citizen.isSleeping()) {
            citizen.stopSleeping();
        }
        clearHeld();
        citizen.getNavigation().stop();
        activity = CitizenActivity.IDLE;
        arrived = false;
        target = null;
        place = null;
        talkPartner = null;
        pauseTicks = 0;
        forceReplan = true;
        publish();
    }

    @Override
    public void tick() {
        if (heldTicks > 0 && --heldTicks == 0) {
            clearHeld();
        }
        if (citizen.inStreetChat()) {
            return;
        }
        if (pauseTicks > 0) {
            pauseTicks--;
            if (talkPartner != null && !citizen.isSleeping()) {
                citizen.getLookControl().setLookAt(talkPartner, 30.0F, 30.0F);
            }
            return;
        }
        if (arrived && lookTarget != null && !citizen.isSleeping()) {
            Player near = activity == CitizenActivity.WORKING ? customer() : null;
            if (near != null) {
                citizen.getLookControl().setLookAt(near, 30.0F, 30.0F);
            } else {
                citizen.getLookControl().setLookAt(lookTarget.x, lookTarget.y, lookTarget.z);
            }
        }
        if (--thinkCooldown > 0) {
            return;
        }
        int interval = LCGameplayConfig.CITIZENS.aiUpdateIntervalTicks.get() * (citizen.isReducedAi() ? 3 : 1);
        thinkCooldown = interval;
        think(interval);
    }

    // ------------------------------------------------------------------------------------------------ public hooks

    /** The displayed activity, e.g. "going home" while walking to bed. */
    public CitizenActivity displayActivity() {
        if (!arrived && target != null) {
            if (activity == CitizenActivity.SLEEPING || activity == CitizenActivity.AT_HOME) {
                return CitizenActivity.GOING_HOME;
            }
            if (activity == CitizenActivity.WORKING) {
                return CitizenActivity.COMMUTING;
            }
        }
        return activity;
    }

    /** Whether the citizen is working and standing at the given block (e.g. its shop counter). */
    public boolean isWorkingAt(BlockPos pos) {
        return activity == CitizenActivity.WORKING && arrived
                && citizen.distanceToSqr(Vec3.atCenterOf(pos)) <= COUNTER_DUTY_DISTANCE * COUNTER_DUTY_DISTANCE;
    }

    /**
     * Whether the citizen keeps its place at work right now (behind a counter, on the office chair, at a desk): such a
     * citizen is not pushed around by players or other citizens.
     */
    public boolean holdsPosition() {
        return activity == CitizenActivity.WORKING && arrived && post != Post.ROAM;
    }

    /** A stroll can pause for a chat. Never abandon a post, a claimed counter or a trip to a seat. */
    public boolean availableForChat() {
        return !forceReplan && pauseTicks == 0 && !citizen.isPassenger() && !citizen.isSleeping()
                && (activity == CitizenActivity.WALKING || activity == CitizenActivity.IDLE && arrived
                || activity == CitizenActivity.RESTING && errandDone);
    }

    /** Stops for a short chat with a player. */
    public void pauseFor(Player player, int ticks) {
        pauseTicks = ticks;
        talkPartner = player;
        if (!citizen.isPassenger()) {
            citizen.getNavigation().stop();
        }
    }

    /** Home or work changed: plan again on the next tick. */
    public void replan() {
        forceReplan = true;
        thinkCooldown = 0;
        roleResolved = false;
    }

    public void onHurt() {
        pauseTicks = 0;
        leaveSeat();
    }

    /**
     * Called once after the entity was loaded following a long absence: places the citizen where the routine says
     * (home or work), provided no player can see either spot.
     */
    public void catchUp() {
        CitizenRecord record = citizen.record();
        if (record == null || !(citizen.level() instanceof ServerLevel level) || !LCGameplayConfig.CITIZENS.catchUpOnLoad.get()) {
            return;
        }
        BlockPos spot = switch (CitizenSchedule.at(record, level.getDayTime(), role(record, level))) {
            case SLEEP, MORNING, EVENING -> homeSpot(record, level);
            case WORK, LUNCH -> workSpot(record, level);
            case FREE -> null;
        };
        if (spot != null && level.isLoaded(spot)
                && citizen.blockPosition().distSqr(spot) < (double) MAX_CATCH_UP_DISTANCE * MAX_CATCH_UP_DISTANCE
                && !CitizenPlaces.isObserved(level, Vec3.atCenterOf(spot), OBSERVE_DISTANCE)
                && !CitizenPlaces.isObserved(level, citizen.position(), OBSERVE_DISTANCE)) {
            teleport(spot);
        }
        replan();
    }

    // ------------------------------------------------------------------------------------------------ planning

    private void think(int elapsed) {
        CitizenRecord record = citizen.record();
        if (record == null || !(citizen.level() instanceof ServerLevel level)) {
            return;
        }
        ScheduleBlock block = CitizenSchedule.at(record, level.getDayTime(), role(record, level));
        CitizenActivity desired = desiredFor(block, record, level);
        if (forceReplan || desired != activity) {
            forceReplan = false;
            begin(desired, record, level);
        } else if (activity.isErrand() && errandDone) {
            begin(pickErrand(record, level), record, level);
        }
        run(record, level, elapsed);
        publish();
    }

    private CitizenActivity desiredFor(ScheduleBlock block, CitizenRecord record, ServerLevel level) {
        if (record.isFamilyMember() && record.age() < LCGameplayConfig.FAMILY.schoolAge.get()) {
            // Babies and small children of a family stay at home.
            return block == ScheduleBlock.SLEEP ? CitizenActivity.SLEEPING : CitizenActivity.AT_HOME;
        }
        return switch (block) {
            case SLEEP -> CitizenActivity.SLEEPING;
            case MORNING, EVENING -> CitizenActivity.AT_HOME;
            case WORK -> workSpot(record, level) != null ? CitizenActivity.WORKING : freeTime(record, level);
            case LUNCH -> CitizenActivity.LUNCH;
            case FREE -> freeTime(record, level);
        };
    }

    private CitizenActivity freeTime(CitizenRecord record, ServerLevel level) {
        if (activity.isErrand()) {
            return activity;
        }
        if (activity == CitizenActivity.IDLE && level.getGameTime() < idleUntil) {
            return CitizenActivity.IDLE;
        }
        return pickErrand(record, level);
    }

    /** Weighted choice of a free-time activity, based on age, personality, mood and what is nearby. */
    private CitizenActivity pickErrand(CitizenRecord record, ServerLevel level) {
        int radius = LCGameplayConfig.CITIZENS.placeSearchRadius.get();
        BlockPos center = citizen.blockPosition();
        boolean child = record.ageGroup() == AgeGroup.CHILD;
        boolean elder = record.ageGroup() == AgeGroup.ELDER;

        double shopping = child ? 1.0D : 3.0D;
        if (record.has(PersonalityTrait.SPENDTHRIFT)) {
            shopping *= 2.0D;
        }
        if (record.has(PersonalityTrait.THRIFTY)) {
            shopping *= 0.5D;
        }
        double banking = child ? 0.0D : (record.has(PersonalityTrait.THRIFTY) ? 2.0D : 1.2D);
        double walking = child ? 7.0D : 4.0D;
        if (record.has(PersonalityTrait.SPORTY)) {
            walking *= 2.0D;
        }
        if (record.has(PersonalityTrait.LAZY)) {
            walking *= 0.5D;
        }
        if (record.has(PersonalityTrait.CURIOUS)) {
            walking += 2.0D;
        }
        double resting = (child ? 1.0D : 3.0D) + (elder ? 3.0D : 0.0D) + (record.has(PersonalityTrait.LAZY) ? 3.0D : 0.0D);
        if (record.mood() < 35) {
            resting += 2.0D;
            shopping += 2.0D;
        }

        if (shopping > 0 && !CitizenPlaces.hasNearby(level, LCPoiTypes.SHOP_COUNTER.getKey(), center, radius)) {
            shopping = 0.0D;
        }
        if (banking > 0 && !CitizenPlaces.hasNearby(level, LCPoiTypes.ATM.getKey(), center, radius)) {
            banking = 0.0D;
        }

        double roll = random.nextDouble() * (shopping + banking + walking + resting);
        if ((roll -= shopping) < 0) {
            return CitizenActivity.SHOPPING;
        }
        if ((roll -= banking) < 0) {
            return CitizenActivity.BANKING;
        }
        if ((roll -= walking) < 0) {
            return CitizenActivity.WALKING;
        }
        return CitizenActivity.RESTING;
    }

    /** Switches to a new activity and chooses its destination. */
    private void begin(CitizenActivity next, CitizenRecord record, ServerLevel level) {
        releaseCounter(level);
        citizen.getNavigation().stop();
        leaveSeat();
        if (citizen.isSleeping() && next != CitizenActivity.SLEEPING) {
            citizen.stopSleeping();
        }
        if (activity == CitizenActivity.SLEEPING && next != CitizenActivity.SLEEPING && sleptInBed) {
            record.adjustMood(6);
        }
        if (activity == CitizenActivity.WORKING && next != CitizenActivity.WORKING && arrived) {
            record.adjustMood(record.has(PersonalityTrait.HARDWORKING) ? 1 : -2);
        }
        clearHeld();
        post = Post.STAND;
        workSeat = null;
        workFacing = null;
        settleTries = 0;
        customer = null;

        activity = next;
        arrived = false;
        errandDone = false;
        target = null;
        place = null;
        lookTarget = null;
        performTicks = 0;
        walkLegs = 0;
        sleptInBed = false;
        resetProgress();
        retryAt = 0L;
        int placeRadius = LCGameplayConfig.CITIZENS.placeSearchRadius.get();
        int seatRadius = LCGameplayConfig.CITIZENS.seatSearchRadius.get();

        switch (next) {
            case SLEEPING, AT_HOME -> {
                target = homeSpot(record, level);
                arriveDistance = 1.8D;
                if (next == CitizenActivity.SLEEPING) {
                    complainedNoBed = false;
                }
            }
            case WORKING -> beginWork(record, level);
            case LUNCH, RESTING -> {
                boolean lunch = next == CitizenActivity.LUNCH;
                CitizenOutings.Spot spot = CitizenOutings.find(level, citizen.blockPosition(), placeRadius, next, record, random, null);
                if (spot != null) {
                    place = spot.seat();
                    target = spot.approach();
                    arriveDistance = 0.9D;
                } else {
                    int benchRadius = lunch ? seatRadius * 2 : placeRadius / 2;
                    place = CitizenPlaces.findSeat(level, citizen.blockPosition(), benchRadius, seatRadius, random);
                    if (place != null && level.isRainingAt(place.above())) {
                        place = null;
                    }
                    target = place;
                    arriveDistance = 1.6D;
                }
                if (lunch) {
                    hold(new ItemStack(spot != null && spot.cafe() ? LCItems.CROISSANT.get()
                            : random.nextBoolean() ? Items.BREAD : Items.APPLE), 0);
                } else if (place == null) {
                    fail(level);
                } else {
                    performTicks = 600 + random.nextInt(900);
                }
            }
            case SHOPPING -> {
                BlockPos own = record.workplace().filter(work -> work.dimension() == level.dimension()).map(GlobalPos::pos).orElse(null);
                place = CitizenPlaces.pickNearby(level, LCPoiTypes.SHOP_COUNTER.getKey(), citizen.blockPosition(), placeRadius, random, own);
                // One customer per counter: if somebody is already shopping there, do something else.
                if (place == null || !dev.livingcities.shop.ShopCustomers.claim(level, place, citizen)) {
                    place = null;
                    fail(level);
                    return;
                }
                target = CitizenPlaces.frontOf(level.getBlockState(place), place);
                arriveDistance = 1.5D;
                lookTarget = Vec3.atCenterOf(place);
                performTicks = 80 + random.nextInt(80);
            }
            case BANKING -> {
                place = CitizenPlaces.pickNearby(level, LCPoiTypes.ATM.getKey(), citizen.blockPosition(), placeRadius, random, null);
                if (place == null) {
                    fail(level);
                    return;
                }
                target = CitizenPlaces.frontOf(level.getBlockState(place), place);
                arriveDistance = 1.5D;
                lookTarget = Vec3.atCenterOf(place);
                performTicks = 60 + random.nextInt(50);
            }
            case WALKING -> {
                walkLegs = 2 + random.nextInt(3);
                target = walkTarget(record, level, true);
                arriveDistance = 2.0D;
                if (target == null) {
                    fail(level);
                }
            }
            case IDLE, GOING_HOME, COMMUTING -> {
                arrived = true;
                idleUntil = level.getGameTime() + IDLE_RETRY;
            }
        }
    }

    /** Nothing suitable found: stand still for a while and try something else. */
    private void fail(ServerLevel level) {
        activity = CitizenActivity.IDLE;
        target = null;
        place = null;
        arrived = true;
        idleUntil = level.getGameTime() + IDLE_RETRY;
    }

    // ------------------------------------------------------------------------------------------------ execution

    private void run(CitizenRecord record, ServerLevel level, int elapsed) {
        if (arrived) {
            perform(record, level, elapsed);
            return;
        }
        if (target == null) {
            arrive(record, level);
            return;
        }
        if (level.getGameTime() < retryAt) {
            return;
        }
        double distance = Math.sqrt(citizen.distanceToSqr(Vec3.atBottomCenterOf(target)));
        if (distance <= arriveDistance) {
            citizen.getNavigation().stop();
            arrive(record, level);
            return;
        }
        if (distance > SKIP_TRIP_DISTANCE && activity != CitizenActivity.WALKING && canSkipTrip(level)) {
            teleport(target);
            arrive(record, level);
            return;
        }
        travel(level, distance, elapsed);
    }

    private void travel(ServerLevel level, double distance, int elapsed) {
        if (distance < bestDistance - 0.75D) {
            bestDistance = distance;
            stuckTicks = 0;
        } else {
            stuckTicks += elapsed;
        }
        boolean periodic = stuckTicks >= 60 && stuckTicks % 60 < elapsed;
        if (citizen.getNavigation().isDone() || periodic) {
            if (!moveTowards(level, target, distance)) {
                replans++;
            }
        }
        if (stuckTicks >= STUCK_LIMIT || replans >= MAX_REPLANS) {
            giveUp(level, distance);
        }
    }

    private boolean moveTowards(ServerLevel level, BlockPos destination, double distance) {
        if (citizen.isPassenger()) {
            leaveSeat();
        }
        BlockPos goal = destination;
        if (distance > HOP_DISTANCE) {
            BlockPos hop = hopTowards(level, destination);
            if (hop == null) {
                return false;
            }
            goal = hop;
        }
        return citizen.getNavigation().moveTo(goal.getX() + 0.5D, goal.getY(), goal.getZ() + 0.5D, WALK_SPEED);
    }

    @Nullable
    private BlockPos hopTowards(ServerLevel level, BlockPos destination) {
        Vec3 from = citizen.position();
        Vec3 direction = Vec3.atBottomCenterOf(destination).subtract(from);
        Vec3 flat = new Vec3(direction.x, 0.0D, direction.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            return destination;
        }
        Vec3 step = flat.normalize().scale(HOP_LENGTH);
        BlockPos ground = CitizenPlaces.groundNear(level, (int) Math.floor(from.x + step.x), (int) Math.floor(from.z + step.z),
                citizen.getBlockY());
        if (ground != null) {
            return ground;
        }
        Vec3 random = LandRandomPos.getPosTowards(citizen, HOP_LENGTH, 8, Vec3.atBottomCenterOf(destination));
        return random == null ? null : BlockPos.containing(random);
    }

    /** The destination is unreachable for now. */
    private void giveUp(ServerLevel level, double distance) {
        resetProgress();
        citizen.getNavigation().stop();
        if (activity == CitizenActivity.LUNCH || activity == CitizenActivity.RESTING) {
            // Do not jump onto an occupied seat or through a wall. Lunch can be eaten standing.
            if (activity == CitizenActivity.RESTING) {
                errandDone = true;
            } else {
                arrived = true;
            }
            return;
        }
        if (distance <= 4.0D) {
            arrive(citizen.record(), level);
            return;
        }
        if (target != null && level.isLoaded(target)
                && !CitizenPlaces.isObserved(level, Vec3.atCenterOf(target), OBSERVE_DISTANCE)
                && !CitizenPlaces.isObserved(level, citizen.position(), OBSERVE_DISTANCE)) {
            teleport(target);
            arrive(citizen.record(), level);
            return;
        }
        if (activity.isErrand()) {
            errandDone = true;
            releaseCounter(level);
        } else {
            retryAt = level.getGameTime() + RETRY_DELAY;
        }
    }

    private void arrive(@Nullable CitizenRecord record, ServerLevel level) {
        if (record == null) {
            return;
        }
        arrived = true;
        resetProgress();
        settleTries = 0;
        switch (activity) {
            case SLEEPING -> trySleep(record, level);
            case WORKING -> {
                if (post == Post.SEAT) {
                    sitAtWork(level);
                }
            }
            case AT_HOME -> {
                if (random.nextFloat() < 0.3F && target != null) {
                    BlockPos seat = CitizenPlaces.findSeat(level, target, 6, 5, random);
                    if (seat != null && seat.distSqr(target) < 49.0D) {
                        place = seat;
                    }
                }
            }
            case LUNCH, RESTING -> {
                boolean seated = place != null && CitizenPlaces.canReachSeat(level, citizen, place) && !level.isRainingAt(place.above())
                        && SeatEntity.sit(level, place, citizen);
                if (!seated && activity == CitizenActivity.RESTING) {
                    finishErrand(record, 0);
                }
            }
            case WALKING -> {
                if (performTicks <= 0) {
                    continueWalk(record, level);
                }
            }
            default -> {
            }
        }
    }

    private void perform(CitizenRecord record, ServerLevel level, int elapsed) {
        switch (activity) {
            case SLEEPING -> {
                if (!citizen.isSleeping() && random.nextInt(10) == 0) {
                    trySleep(record, level);
                }
            }
            case AT_HOME -> {
                if (place != null && !citizen.isPassenger()) {
                    sitDownAtHome(level);
                } else if (!citizen.isPassenger() && citizen.getNavigation().isDone() && random.nextInt(20) == 0 && target != null) {
                    Vec3 spot = LandRandomPos.getPos(citizen, 3, 2);
                    if (spot != null && spot.distanceToSqr(Vec3.atBottomCenterOf(target)) < 36.0D) {
                        citizen.getNavigation().moveTo(spot.x, spot.y, spot.z, WALK_SPEED * 0.8D);
                    }
                }
            }
            case WORKING -> performWork(record, level);
            case WALKING -> {
                performTicks -= elapsed;
                if (performTicks <= 0 || level.isRaining()) {
                    continueWalk(record, level);
                }
            }
            case SHOPPING -> {
                performTicks -= elapsed;
                if (performTicks <= 0 && !errandDone) {
                    if (place != null && !dev.livingcities.shop.ShopCustomers.attended(level, place)
                            && performTicks > -WAIT_FOR_SELLER) {
                        // Waits a little for the seller to come back to the counter.
                        return;
                    }
                    buy(record, level);
                    finishErrand(record, 5);
                    releaseCounter(level);
                }
            }
            case BANKING -> {
                performTicks -= elapsed;
                if (performTicks <= 0 && !errandDone) {
                    LCSounds.REGISTER_KEY.play(level, citizen.blockPosition(), 0.21F);
                    finishErrand(record, 2);
                }
            }
            case LUNCH -> {
                if (citizen.isPassenger() && level.isRainingAt(citizen.blockPosition().above())) {
                    leaveSeat();
                }
            }
            case RESTING -> {
                performTicks -= elapsed;
                if (!citizen.isPassenger() || performTicks <= 0 || level.isRainingAt(citizen.blockPosition().above())) {
                    leaveSeat();
                    finishErrand(record, 3);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ work

    /** The job role, resolved once per plan from the city plan (see {@link CitizenSchedule#roleOf}). */
    @Nullable
    private JobRole role(CitizenRecord record, ServerLevel level) {
        if (!roleResolved) {
            roleResolved = true;
            role = CitizenSchedule.roleOf(level.getServer(), record);
        }
        return role;
    }

    /** Picks the post for the working day: behind the counter, on the office chair or at the marked spot. */
    private void beginWork(CitizenRecord record, ServerLevel level) {
        target = workSpot(record, level);
        arriveDistance = 1.0D;
        GlobalPos work = record.workplace().filter(w -> w.dimension() == level.dimension()).orElse(null);
        if (target == null || work == null) {
            return;
        }
        BlockState state = level.getBlockState(work.pos());
        if (state.getBlock() instanceof ShopCounterBlock) {
            post = Post.COUNTER;
            workFacing = state.hasProperty(ShopCounterBlock.FACING) ? state.getValue(ShopCounterBlock.FACING) : null;
            lookTarget = Vec3.atCenterOf(work.pos()).add(0.0D, 0.6D, 0.0D);
            return;
        }
        JobRole jobRole = role(record, level);
        if (record.occupation() == Occupation.POLICE || jobRole != null && jobRole.movesAround()) {
            post = Post.ROAM;
            return;
        }
        BlockState standing = level.getBlockState(target);
        if (CitizenPlaces.isSeat(standing)) {
            post = Post.SEAT;
            workSeat = target;
            arriveDistance = 1.7D;
        } else {
            post = Post.STAND;
        }
        Direction surface = CitizenPlaces.workSurface(level, target,
                post == Post.SEAT ? CitizenPlaces.seatFacing(standing) : null);
        if (surface != null) {
            workFacing = surface;
            lookTarget = Vec3.atCenterOf(target.relative(surface)).add(0.0D, 0.7D, 0.0D);
        }
    }

    /** Sits down on the office chair facing the desk; stands next to it when somebody else sits there. */
    private void sitAtWork(ServerLevel level) {
        if (workSeat == null || citizen.isPassenger()) {
            return;
        }
        if (!CitizenPlaces.canReachSeat(level, citizen, workSeat) || !SeatEntity.sit(level, workSeat, citizen, workFacing)) {
            post = Post.STAND;
        }
    }

    /** At the post: keeps exactly to it, faces the customers or the desk and keeps the hands busy. */
    private void performWork(CitizenRecord record, ServerLevel level) {
        if (target == null) {
            return;
        }
        double distance = Math.sqrt(citizen.distanceToSqr(Vec3.atBottomCenterOf(target)));
        switch (post) {
            case SEAT -> {
                if (citizen.isPassenger()) {
                    if (random.nextInt(3) == 0) {
                        // Typing.
                        citizen.swing(InteractionHand.MAIN_HAND);
                    }
                } else if (distance > 3.0D) {
                    arrived = false;
                } else if (workSeat != null && CitizenPlaces.isFreeSeat(level, workSeat)) {
                    if (distance <= 2.0D) {
                        sitAtWork(level);
                    } else if (citizen.getNavigation().isDone()) {
                        citizen.getNavigation().moveTo(workSeat.getX() + 0.5D, workSeat.getY(), workSeat.getZ() + 0.5D, WALK_SPEED * 0.8D);
                    }
                } else {
                    post = Post.STAND;
                }
            }
            case COUNTER, STAND -> {
                if (distance > POST_DRIFT) {
                    arrived = false;
                    return;
                }
                if (distance > POST_EXACT && citizen.getNavigation().isDone() && settleTries < 4) {
                    settleTries++;
                    citizen.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, WALK_SPEED * 0.7D);
                } else if (distance <= POST_EXACT && workFacing != null && customer() == null) {
                    citizen.setYBodyRot(workFacing.toYRot());
                }
                if (random.nextInt(post == Post.COUNTER ? 7 : 5) == 0) {
                    // Arranging goods, counting change, paperwork.
                    citizen.swing(InteractionHand.MAIN_HAND);
                }
            }
            case ROAM -> {
                double drift = record.occupation() == Occupation.POLICE ? PATROL_DRIFT : WORK_DRIFT;
                if (distance > drift) {
                    arrived = false;
                } else if (record.occupation() == Occupation.POLICE && citizen.getNavigation().isDone() && random.nextInt(12) == 0) {
                    // Officers patrol around their post.
                    Vec3 spot = LandRandomPos.getPos(citizen, 5, 1);
                    if (spot != null && spot.distanceToSqr(Vec3.atBottomCenterOf(target)) < (PATROL_DRIFT - 1.0D) * (PATROL_DRIFT - 1.0D)) {
                        citizen.getNavigation().moveTo(spot.x, spot.y, spot.z, WALK_SPEED * 0.6D);
                    }
                } else if (citizen.getNavigation().isDone() && random.nextInt(30) == 0) {
                    Vec3 spot = LandRandomPos.getPos(citizen, 2, 1);
                    if (spot != null && spot.distanceToSqr(Vec3.atBottomCenterOf(target)) < 9.0D) {
                        citizen.getNavigation().moveTo(spot.x, spot.y, spot.z, WALK_SPEED * 0.7D);
                    }
                } else if (random.nextInt(6) == 0) {
                    citizen.swing(InteractionHand.MAIN_HAND);
                }
            }
        }
    }

    /** A player standing close to the working citizen (checked twice a second). */
    @Nullable
    private Player customer() {
        if (--customerCheck <= 0) {
            customerCheck = 10;
            Player nearest = citizen.level().getNearestPlayer(citizen, CUSTOMER_DISTANCE);
            customer = nearest != null && !nearest.isSpectator() && citizen.hasLineOfSight(nearest) ? nearest : null;
        }
        return customer != null && customer.isAlive() ? customer : null;
    }

    /** Whether no player could notice the citizen vanish here and appear at the target. */
    private boolean canSkipTrip(ServerLevel level) {
        if (target == null || !level.isLoaded(target)) {
            return false;
        }
        if (activity == CitizenActivity.LUNCH || activity == CitizenActivity.RESTING) {
            if (place == null || target.equals(place) || !CitizenOutings.usable(level, target)
                    || !level.isLoaded(place) || !CitizenPlaces.isFreeSeat(level, place) || level.isRainingAt(place.above())) {
                return false;
            }
        }
        return !CitizenPlaces.isNoticeable(level, citizen.getEyePosition(), NOTICE_NEAR, NOTICE_FAR)
                && !CitizenPlaces.isNoticeable(level, Vec3.atCenterOf(target), NOTICE_NEAR, NOTICE_FAR);
    }

    private void finishErrand(CitizenRecord record, int mood) {
        if (!errandDone) {
            errandDone = true;
            record.adjustMood(mood);
        }
    }

    /** Gives up the customer slot of the shop counter taken for a shopping errand. */
    private void releaseCounter(ServerLevel level) {
        if (activity == CitizenActivity.SHOPPING && place != null) {
            dev.livingcities.shop.ShopCustomers.release(level, place, citizen);
        }
    }

    private void buy(CitizenRecord record, ServerLevel level) {
        if (place == null || !(level.getBlockEntity(place) instanceof ShopBlockEntity shop)) {
            return;
        }
        // Only buys from a seller standing at the counter.
        if (!dev.livingcities.shop.ShopCustomers.attended(level, place)) {
            return;
        }
        double chance = LCGameplayConfig.CITIZENS.shopPurchaseChance.get()
                + (record.has(PersonalityTrait.SPENDTHRIFT) ? 0.25D : 0.0D)
                - (record.has(PersonalityTrait.THRIFTY) ? 0.25D : 0.0D);
        if (random.nextDouble() < chance) {
            ItemStack bought = shop.sellToCitizen(random, true);
            if (!bought.isEmpty()) {
                hold(bought.copyWithCount(1), 160);
            }
        }
    }

    private void trySleep(CitizenRecord record, ServerLevel level) {
        if (citizen.isSleeping()) {
            return;
        }
        GlobalPos home = record.home().orElse(null);
        if (home != null && home.dimension() == level.dimension()) {
            BlockState state = level.getBlockState(home.pos());
            if (state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED)
                    && citizen.distanceToSqr(Vec3.atCenterOf(home.pos())) < 9.0D) {
                leaveSeat();
                citizen.getNavigation().stop();
                citizen.startSleeping(home.pos());
                sleptInBed = true;
                return;
            }
        }
        if (!complainedNoBed) {
            complainedNoBed = true;
            record.adjustMood(-3);
        }
    }

    /** Walks to the chosen seat near home and sits down; forgets the seat if it cannot be used. */
    private void sitDownAtHome(ServerLevel level) {
        BlockPos seat = place;
        if (seat == null) {
            return;
        }
        if (citizen.distanceToSqr(Vec3.atCenterOf(seat)) < 4.8D) {
            if (!CitizenPlaces.canReachSeat(level, citizen, seat) || !SeatEntity.sit(level, seat, citizen)) {
                place = null;
            }
        } else if (citizen.getNavigation().isDone()
                && !citizen.getNavigation().moveTo(seat.getX() + 0.5D, seat.getY(), seat.getZ() + 0.5D, WALK_SPEED * 0.8D)) {
            place = null;
        }
    }

    // ------------------------------------------------------------------------------------------------ destinations

    /** Where to go home to: the bed block, the spot above the marked block, or the origin without a home. */
    @Nullable
    private BlockPos homeSpot(CitizenRecord record, ServerLevel level) {
        GlobalPos home = record.home().orElse(null);
        if (home != null) {
            if (home.dimension() != level.dimension()) {
                return null;
            }
            if (level.getBlockState(home.pos()).getBlock() instanceof BedBlock) {
                return home.pos();
            }
            return CitizenPlaces.standSpot(level, home.pos());
        }
        return record.origin().dimension() == level.dimension() ? record.origin().pos() : null;
    }

    /** Where to stand at work: behind a shop counter, otherwise at the marked block. */
    @Nullable
    private BlockPos workSpot(CitizenRecord record, ServerLevel level) {
        if (record.attendsSchool()) {
            // A family child's seat at school: sit on the chair, or stand next to it.
            GlobalPos seat = record.workplace().orElse(null);
            if (seat == null || seat.dimension() != level.dimension()) {
                return null;
            }
            if (CitizenPlaces.isSeat(level.getBlockState(seat.pos()))) {
                return seat.pos();
            }
            BlockPos near = CitizenPlaces.standableNear(level, seat.pos(), 2);
            return near != null ? near : CitizenPlaces.standSpot(level, seat.pos());
        }
        if (!record.hasJob()) {
            return null;
        }
        GlobalPos work = record.workplace().orElse(null);
        if (work == null || work.dimension() != level.dimension()) {
            return null;
        }
        BlockState state = level.getBlockState(work.pos());
        if (state.getBlock() instanceof ShopCounterBlock) {
            return CitizenPlaces.behindOf(state, work.pos());
        }
        return CitizenPlaces.standSpot(level, work.pos());
    }

    private void continueWalk(CitizenRecord record, ServerLevel level) {
        performTicks = 0;
        lookTarget = null;
        target = --walkLegs > 0 ? walkTarget(record, level, false) : null;
        if (target != null) {
            arrived = false;
        } else {
            finishErrand(record, 4);
        }
    }

    /** Sometimes stop by a park on the first leg. Otherwise prefer paths and head home when far away. */
    @Nullable
    private BlockPos walkTarget(CitizenRecord record, ServerLevel level, boolean firstLeg) {
        BlockPos anchor = homeSpot(record, level);
        int radius = LCGameplayConfig.CITIZENS.walkRadius.get();
        if (record.ageGroup() == AgeGroup.CHILD) {
            radius = Math.max(8, radius / 2);
        }
        Vec3 spot;
        if (anchor != null && citizen.blockPosition().distSqr(anchor) > (double) radius * radius) {
            spot = LandRandomPos.getPosTowards(citizen, 16, 7, Vec3.atBottomCenterOf(anchor));
        } else {
            if (firstLeg && (record.has(PersonalityTrait.CURIOUS) || record.has(PersonalityTrait.SPORTY) || random.nextBoolean())) {
                CitizenOutings.Spot stop = CitizenOutings.find(level, citizen.blockPosition(), radius,
                        CitizenActivity.WALKING, record, random, anchor);
                if (stop != null) {
                    performTicks = 100 + random.nextInt(120);
                    Vec3 path = Vec3.atBottomCenterOf(stop.approach());
                    lookTarget = path.add(path.subtract(Vec3.atBottomCenterOf(stop.seat())).scale(5.0D)).add(0.0D, 1.5D, 0.0D);
                    return stop.approach();
                }
            }
            spot = LandRandomPos.getPos(citizen, Math.min(16, radius), 7);
        }
        return spot == null ? null : BlockPos.containing(spot);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void teleport(BlockPos spot) {
        leaveSeat();
        citizen.getNavigation().stop();
        citizen.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
    }

    private void leaveSeat() {
        if (citizen.getVehicle() instanceof SeatEntity) {
            citizen.stopRiding();
        }
    }

    private void hold(ItemStack stack, int ticks) {
        citizen.setItemSlot(EquipmentSlot.MAINHAND, stack);
        heldTicks = ticks;
    }

    private void clearHeld() {
        if (!citizen.getMainHandItem().isEmpty()) {
            citizen.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        heldTicks = 0;
    }

    private void resetProgress() {
        bestDistance = Double.MAX_VALUE;
        stuckTicks = 0;
        replans = 0;
    }

    private void publish() {
        CitizenRecord record = citizen.record();
        if (record != null) {
            record.setActivity(displayActivity());
        }
    }
}
