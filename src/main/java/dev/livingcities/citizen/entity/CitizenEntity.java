package dev.livingcities.citizen.entity;

import dev.livingcities.citizen.ai.CitizenFleeGoal;
import dev.livingcities.citizen.ai.CitizenFollowGoal;
import dev.livingcities.citizen.ai.PoliceChaseGoal;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.dialogue.DialogueService;
import java.util.Optional;
import java.util.UUID;
import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.OutfitSamples;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.ai.CitizenNavigation;
import dev.livingcities.citizen.ai.CitizenRoutineGoal;
import dev.livingcities.citizen.ai.CitizenUnstuck;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.ai.CitizenVisitGoal;
import dev.livingcities.citizen.ai.PasserbyGoal;
import dev.livingcities.citizen.ai.StreetChat;
import dev.livingcities.citizen.ai.StreetExchange;
import dev.livingcities.job.JobVisitors;
import dev.livingcities.citizen.marker.CitizenMarkerItem;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A citizen. The entity is only the body: identity, personality, home, job and mood live in the
 * {@link CitizenRecord} (world saved data), linked by {@link CitizenId}. Appearance, name and profile are copied into
 * synced entity data so clients can render and name the citizen.
 * <p>
 * Citizens never despawn. A newly spawned entity without an id creates its record when it is added to the level
 * (respecting the total cap). An entity whose record was deleted (e.g. {@code /lc citizen remove} while its chunk was
 * unloaded) removes itself when loaded.
 */
public class CitizenEntity extends PathfinderMob {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EntityDataAccessor<Long> DATA_APPEARANCE = SynchedEntityData.defineId(CitizenEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_NAME = SynchedEntityData.defineId(CitizenEntity.class, EntityDataSerializers.INT);
    private static final int OUTFIT_PREVIEW = 8;
    public static final int PREVIEW_TICKS = 5 * 60 * 20;
    @Nullable
    private UUID previewOwner;
    /** Bit 0: female; bits 1–2: age group; bit 3: transient outfit preview. */
    private static final EntityDataAccessor<Byte> DATA_PROFILE = SynchedEntityData.defineId(CitizenEntity.class, EntityDataSerializers.BYTE);
    /** The player this citizen is talking with (shown to others as "busy talking"). */
    private static final EntityDataAccessor<Optional<UUID>> DATA_TALKING = SynchedEntityData.defineId(CitizenEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    /** Zero when idle, -1 when listening, a positive localized line id when speaking. */
    private static final EntityDataAccessor<Integer> DATA_STREET_LINE = SynchedEntityData.defineId(CitizenEntity.class, EntityDataSerializers.INT);

    private static final String TAG_ID = "CitizenId";
    private static final String TAG_APPEARANCE = "Appearance";
    private static final String TAG_NAME = "CitizenName";
    private static final String TAG_PROFILE = "Profile";

    private static final double BASE_SPEED = 0.5D;
    /** Absence (ticks) after which a loaded citizen catches up with its routine. */
    private static final long CATCH_UP_MIN_GAP = 2_400L;
    private static final int TALK_MOOD_COOLDOWN = 1_200;
    private static final int NAME_CACHE_TICKS = 600;

    @Nullable
    private CitizenId citizenId;
    @Nullable
    private AgeGroup requestedAge;
    /** Server only; created in {@link #registerGoals()} which runs inside the Mob constructor. */
    @Nullable
    private CitizenRoutineGoal routine;
    /** Frees the citizen when it is stuck on furniture or snagged while walking (server only). */
    private final CitizenUnstuck unstuck = new CitizenUnstuck(this);
    /** Server only; the street walk of passers-by. */
    @Nullable
    private PasserbyGoal passerbyWalk;
    private boolean pendingDiscard;
    /** City residents are not saved with the chunk; the city population re-creates them near players. */
    private boolean cityResident;
    /** Passers-by are not saved either; they are removed when no player is near. */
    private boolean passerby;
    /** Spouse or child of a player's family (Stage 10); not saved with the chunk, brought back by the family. */
    private boolean familyMember;
    private boolean pendingCatchUp;
    private boolean reducedAi;
    private int talkCooldown;
    private final StreetChat streetChat = new StreetChat(this);
    private int lineChangedAt;
    @Nullable
    private Component streetLine;

    @Nullable
    private String cachedLanguage;
    private int cachedNameKey = -1;
    private String cachedName = "";
    // Transient behaviour state set by the dialogue, quest and crime services (server only, not saved).
    @Nullable
    private UUID followPlayer;
    private long followUntil;
    @Nullable
    private UUID fleeFrom;
    private long fleeUntil;
    @Nullable
    private UUID chaseTarget;
    /** A walk ordered by a workplace (customer, patient…), see {@link CitizenVisit}. */
    @Nullable
    private CitizenVisit visit;
    /** The entity this passer-by walks along with (a parent, a friend), if any. */
    @Nullable
    private UUID companion;

    public CitizenEntity(EntityType<? extends CitizenEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    // ------------------------------------------------------------------------------------------------ setup

    @Override
    protected void registerGoals() {
        routine = new CitizenRoutineGoal(this);
        passerbyWalk = new PasserbyGoal(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PoliceChaseGoal(this));
        goalSelector.addGoal(1, new CitizenFleeGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.0D) {
            @Override
            public boolean canUse() {
                return chaseTarget == null && super.canUse();
            }
        });
        goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        goalSelector.addGoal(3, new CitizenFollowGoal(this));
        goalSelector.addGoal(3, new CitizenVisitGoal(this));
        goalSelector.addGoal(3, new dev.livingcities.family.FamilyChoresGoal(this));
        goalSelector.addGoal(4, routine);
        goalSelector.addGoal(4, passerbyWalk);
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5D) {
            @Override
            public boolean canUse() {
                return !LCGameplayConfig.CITIZENS.dailyRoutines.get() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F) {
            @Override
            public boolean canUse() {
                return !isSleeping() && !inStreetChat() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !inStreetChat() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !isSleeping() && super.canUse();
            }
        });
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new CitizenNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_APPEARANCE, 0L);
        builder.define(DATA_NAME, 0);
        builder.define(DATA_PROFILE, (byte) (AgeGroup.ADULT.ordinal() << 1));
        builder.define(DATA_TALKING, Optional.empty());
        builder.define(DATA_STREET_LINE, 0);
    }

    /** Asks a not-yet-registered entity to become a citizen of the given life stage. */
    public void requestAgeGroup(@Nullable AgeGroup group) {
        this.requestedAge = group;
    }

    /**
     * Links a not-yet-added entity to an existing, already registered record (used for officers created by code).
     * Must be called before the entity is added to the level.
     */
    public void assignRecord(CitizenId id) {
        this.citizenId = id;
    }

    /** Re-applies the record's look and profile, e.g. after the occupation (uniform) changed. Server only. */
    public void refreshFromRecord() {
        CitizenRecord record = record();
        if (record != null) {
            applyRecord(record);
        }
    }

    /** Copies the record's look and profile into synced data and applies size and speed. */
    private void applyRecord(CitizenRecord record) {
        CitizenFactory.updateLook(record);
        entityData.set(DATA_APPEARANCE, record.appearancePacked());
        entityData.set(DATA_NAME, record.name().pack());
        AgeGroup group = record.ageGroup();
        entityData.set(DATA_PROFILE, (byte) ((record.gender() == Gender.FEMALE ? 1 : 0) | (group.ordinal() << 1)));
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(scaleFor(record, group));
        }
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(BASE_SPEED * group.speed());
        }
    }

    /** Family children grow visibly every year: from baby size up to almost adult size at 17. */
    private static double scaleFor(CitizenRecord record, AgeGroup group) {
        if (group != AgeGroup.CHILD || !record.isFamilyMember()) {
            return group.scale();
        }
        return 0.35D + 0.6D * Math.min(record.age(), 17) / 17.0D;
    }

    /** The record joined or left a family or a city: re-reads the cached flags. Server only. */
    public void onFamilyChanged() {
        CitizenRecord record = record();
        if (record != null) {
            cityResident = record.isCityResident();
            passerby = record.passerby();
            familyMember = record.isFamilyMember();
            applyRecord(record);
        }
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    /** Only for a newly created, unregistered preview. No city or household record is created. */
    public void prepareOutfitPreview(UUID owner, Gender gender) {
        if (citizenId != null || isAddedToLevel()) throw new IllegalStateException("Already assigned");
        previewOwner = owner;
        entityData.set(DATA_PROFILE, (byte) (OUTFIT_PREVIEW | (AgeGroup.ADULT.ordinal() << 1)
                | (gender == Gender.FEMALE ? 1 : 0)));
        setNoAi(true);
        setSilent(true);
        setInvulnerable(true);
    }

    public void prepareOutfitPreview(UUID owner, OutfitSamples.Sample sample) {
        prepareOutfitPreview(owner, sample.gender());
        entityData.set(DATA_APPEARANCE, sample.appearance().pack());
        entityData.set(DATA_PROFILE, (byte) (OUTFIT_PREVIEW | (sample.group().ordinal() << 1)
                | (sample.gender() == Gender.FEMALE ? 1 : 0)));
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(sample.group().scale());
    }

    public int visualProfile() {
        return Math.min(5, entityData.get(DATA_PROFILE) & 7);
    }

    public boolean isOriginalPair() {
        return isOutfitPreview() && appearancePacked() == 0;
    }

    public boolean hasSlimModel() {
        long packed = appearancePacked();
        return ((packed >>> 52) & 1L) != 0 || (packed >>> 57) != 0;
    }

    public boolean isOutfitPreview() {
        return (entityData.get(DATA_PROFILE) & OUTFIT_PREVIEW) != 0;
    }

    public boolean previewOf(UUID owner) {
        return owner.equals(previewOwner);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (isOutfitPreview() || !(level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (citizenId == null) {
            if (!CitizenManager.canCreate(server)) {
                LOGGER.info("Citizen limit ({}) reached; removing the new citizen entity", CitizenManager.cap());
                pendingDiscard = true;
                return;
            }
            CitizenRecord record = CitizenFactory.create(server, getRandom(), requestedAge, GlobalPos.of(level.dimension(), blockPosition()));
            CitizenManager.register(server, record);
            citizenId = record.id();
            applyRecord(record);
            familyMember = false;
        } else {
            CitizenRecord record = CitizenManager.get(server, citizenId).orElse(null);
            if (record == null) {
                pendingDiscard = true;
                return;
            }
            applyRecord(record);
            cityResident = record.isCityResident();
            passerby = record.passerby();
            familyMember = record.isFamilyMember();
            pendingCatchUp = level.getGameTime() - record.lastSeen() > CATCH_UP_MIN_GAP;
        }
        CitizenManager.onEntityLoaded(server, citizenId, this);
    }

    @Override
    public void onRemovedFromLevel() {
        leaveStreetChat();
        super.onRemovedFromLevel();
        if (level() instanceof ServerLevel level && citizenId != null) {
            CitizenRecord record = CitizenManager.get(level.getServer(), citizenId).orElse(null);
            if (record != null && !pendingDiscard) {
                record.updateSeen(GlobalPos.of(level.dimension(), blockPosition()), level.getGameTime());
            }
            CitizenManager.onEntityUnloaded(level.getServer(), citizenId, this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy() && isSleeping()) {
            stopSleeping();
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        if (previewOwner != null && tickCount >= PREVIEW_TICKS) {
            discard();
            return;
        }
        if (pendingDiscard && !level().isClientSide()) {
            discard();
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel level) {
            serverTick(level);
        } else if (tickCount % NAME_CACHE_TICKS == 0) {
            cachedNameKey = -1;
        }
    }

    private void serverTick(ServerLevel level) {
        if (citizenId == null) {
            return;
        }
        if (talkCooldown > 0) {
            talkCooldown--;
        }
        if ((tickCount + getId()) % 20 == 0) {
            CitizenRecord record = record();
            if (record == null) {
                discard();
                return;
            }
            Player nearest = level.getNearestPlayer(this, -1.0D);
            double reduced = LCGameplayConfig.CITIZENS.reducedAiDistance.get();
            reducedAi = nearest == null || distanceToSqr(nearest) > reduced * reduced;
            if ((tickCount + getId()) % 100 == 0) {
                record.updateSeen(GlobalPos.of(level.dimension(), blockPosition()), level.getGameTime());
            }
        }
        if (pendingCatchUp && routine != null) {
            pendingCatchUp = false;
            routine.catchUp();
        }
        unstuck.tick(level);
        streetChat.tick(level);
    }

    /** Whether the citizen keeps its place at work (counter, office chair, desk) and must not be pushed away. */
    public boolean holdsPosition() {
        return routine != null && LCGameplayConfig.CITIZENS.dailyRoutines.get() && routine.holdsPosition();
    }

    /** A citizen at its post stays where it is: players and other citizens do not push it away. */
    @Override
    public boolean isPushable() {
        return !isOutfitPreview() && super.isPushable() && (level().isClientSide() || !holdsPosition());
    }

    /**
     * Two citizens walking into each other slip past instead of pushing each other back and forth and blocking the
     * sidewalk or a doorway; a walking citizen still nudges one who stands around.
     */
    @Override
    protected void doPush(Entity entity) {
        if (entity instanceof CitizenEntity other && !level().isClientSide()
                && (other.holdsPosition() || holdsPosition() || !getNavigation().isDone() && !other.getNavigation().isDone())) {
            return;
        }
        super.doPush(entity);
    }

    @Override
    public void checkDespawn() {
        // Citizens never despawn.
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return !isOutfitPreview() && !cityResident && !passerby && !familyMember && super.shouldBeSaved();
    }

    /** Whether this entity is a passer-by (see {@link CitizenRecord#passerby()}). */
    public boolean isPasserby() {
        return passerby;
    }

    /** Whether this entity is the spouse or a child of a player's family. */
    public boolean isFamilyMember() {
        return familyMember;
    }

    /** Whether this entity is a materialized resident of a generated city. */
    public boolean isCityResident() {
        return cityResident;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && citizenId != null) {
            if (source.getEntity() instanceof ServerPlayer killer) {
                CrimeService.onCitizenKilled(killer, this);
            }
            CitizenManager.forget(level.getServer(), citizenId);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isOutfitPreview()) return false;
        if (level().isClientSide()) {
            return super.hurt(source, amount);
        }
        boolean byPlayer = source.getEntity() instanceof Player;
        if (familyMember && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // Family members are never hurt (family-friendly): no harm from players, mobs or the environment.
            return false;
        }
        if (!byPlayer && LCGameplayConfig.CITIZENS.protectFromEnvironment.get() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            leaveStreetChat();
            if (isPassenger()) {
                stopRiding();
            }
            CitizenRecord record = record();
            if (record != null) {
                record.adjustMood(byPlayer ? -15 : -5);
            }
            if (routine != null) {
                routine.onHurt();
            }
            if (source.getEntity() instanceof ServerPlayer attacker && isAlive()) {
                CrimeService.onCitizenHurt(attacker, this);
            }
        }
        return hurt;
    }

    // ------------------------------------------------------------------------------------------------ interaction

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOutfitPreview()) return InteractionResult.PASS;
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof CitizenMarkerItem || stack.getItem() instanceof SpawnEggItem) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        leaveStreetChat();
        if (player instanceof ServerPlayer serverPlayer && !dev.livingcities.family.WeddingCeremony.onInteract(serverPlayer, this)
                && !JobVisitors.onInteract(serverPlayer, this)) {
            DialogueService.open(serverPlayer, this);
        }
        return InteractionResult.CONSUME;
    }

    /** Raises the mood a little after a chat, at most once per minute. */
    public void onTalkedTo(ServerPlayer player) {
        leaveStreetChat();
        if (routine != null) {
            routine.pauseFor(player, 60);
        }
        if (passerbyWalk != null) {
            passerbyWalk.pauseFor(player, 60);
        }
        CitizenRecord record = record();
        if (record != null && talkCooldown == 0) {
            record.adjustMood(2);
            talkCooldown = TALK_MOOD_COOLDOWN;
        }
    }

    // ------------------------------------------------------------------------------------------------ social state

    public StreetChat streetChat() {
        return streetChat;
    }

    public void leaveStreetChat() {
        streetChat.end();
    }

    public boolean inStreetChat() {
        return entityData.get(DATA_STREET_LINE) != 0;
    }

    public void setStreetLine(int line) {
        entityData.set(DATA_STREET_LINE, line);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STREET_LINE.equals(key)) {
            lineChangedAt = tickCount;
            streetLine = StreetExchange.line(entityData.get(DATA_STREET_LINE));
        }
    }

    @Nullable
    public Component streetLine() {
        return streetLine;
    }

    public int streetLineAge() {
        return tickCount - lineChangedAt;
    }

    /** The player in a conversation with this citizen, if any (synced to clients). */
    public Optional<UUID> talkingWith() {
        return entityData.get(DATA_TALKING);
    }

    public void setTalkingWith(@Nullable UUID player) {
        if (player != null) {
            leaveStreetChat();
        }
        entityData.set(DATA_TALKING, Optional.ofNullable(player));
    }

    /** Makes the citizen walk with a player until the given game time ({@code null} stops). Server only. */
    public void setFollowing(@Nullable UUID player, long untilGameTime) {
        if (player != null) {
            leaveStreetChat();
        }
        followPlayer = player;
        followUntil = player == null ? 0L : untilGameTime;
    }

    /** The player this citizen walks with, if the walk has not expired. */
    @Nullable
    public UUID following() {
        if (followPlayer != null && level().getGameTime() >= followUntil) {
            followPlayer = null;
        }
        return followPlayer;
    }

    /** Makes the citizen run away from a player for a while. Server only. */
    public void fleeFrom(UUID player, int ticks) {
        leaveStreetChat();
        fleeFrom = player;
        fleeUntil = level().getGameTime() + ticks;
    }

    @Nullable
    public UUID fleeingFrom() {
        if (fleeFrom != null && level().getGameTime() >= fleeUntil) {
            fleeFrom = null;
        }
        return fleeFrom;
    }

    /** The player a police officer is chasing ({@code null} = none). Managed by {@code CrimeService}. */
    @Nullable
    public UUID chaseTarget() {
        return chaseTarget;
    }

    public void setChaseTarget(@Nullable UUID player) {
        if (player != null) {
            leaveStreetChat();
        }
        chaseTarget = player;
    }

    /** The current visit order, if any. Server only. */
    @Nullable
    public CitizenVisit visit() {
        return visit;
    }

    /** Gives the citizen a visit order ({@code null} cancels it); the routine resumes afterwards. Server only. */
    public void setVisit(@Nullable CitizenVisit visit) {
        if (visit != null) {
            leaveStreetChat();
        }
        boolean had = this.visit != null;
        this.visit = visit;
        if (had && visit == null) {
            replanRoutine();
            if (passerbyWalk != null) {
                passerbyWalk.replan();
            }
        }
    }

    /** Ends the given visit if it is still the current one (called by the visit goal when the stay is over). */
    public void endVisit(CitizenVisit finished) {
        if (visit == finished) {
            setVisit(null);
        }
    }

    /** The entity this passer-by walks with. */
    @Nullable
    public UUID companion() {
        return companion;
    }

    public void setCompanion(@Nullable UUID companion) {
        this.companion = companion;
    }

    /** Walking speed modifier for goals: passers-by and visitors differ a little from each other. */
    public double walkSpeed() {
        int spread = Math.floorMod(getUUID().hashCode(), 21) - 10;
        return 0.5D * (1.0D + spread / 100.0D);
    }

    @Nullable
    public PasserbyGoal passerbyWalk() {
        return passerbyWalk;
    }

    // ------------------------------------------------------------------------------------------------ queries

    @Nullable
    public CitizenId citizenId() {
        return citizenId;
    }

    /** The record, server side only; {@code null} on the client or if the citizen was deleted. */
    @Nullable
    public CitizenRecord record() {
        if (citizenId == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        return CitizenManager.get(level.getServer(), citizenId).orElse(null);
    }

    @Nullable
    public CitizenRoutineGoal routine() {
        return routine;
    }

    /** Current activity as shown to players (server side). */
    public CitizenActivity activity() {
        if (routine != null && LCGameplayConfig.CITIZENS.dailyRoutines.get()) {
            return routine.displayActivity();
        }
        return CitizenActivity.WALKING;
    }

    /** Whether the citizen is working and standing at the given block, e.g. its shop counter. */
    public boolean isWorkingAt(BlockPos pos) {
        return routine != null && LCGameplayConfig.CITIZENS.dailyRoutines.get() && routine.isWorkingAt(pos);
    }

    public void replanRoutine() {
        if (routine != null) {
            routine.replan();
        }
    }

    public boolean isReducedAi() {
        return reducedAi;
    }

    public CitizenAppearance appearance() {
        return CitizenAppearance.unpack(entityData.get(DATA_APPEARANCE));
    }

    public long appearancePacked() {
        return entityData.get(DATA_APPEARANCE);
    }

    public Gender gender() {
        return (entityData.get(DATA_PROFILE) & 1) != 0 ? Gender.FEMALE : Gender.MALE;
    }

    public AgeGroup ageGroup() {
        int index = (entityData.get(DATA_PROFILE) >> 1) & 3;
        AgeGroup[] groups = AgeGroup.values();
        return groups[Math.min(index, groups.length - 1)];
    }

    public CitizenName citizenName() {
        return CitizenName.unpack(entityData.get(DATA_NAME));
    }

    /** The citizen's name in the given language. */
    public String nameIn(String language) {
        return CitizenNames.resolve(level().registryAccess(), citizenName(), gender(), language);
    }

    /** Uses a name tag's name if present, otherwise the generated name in the viewer's language (client) or English. */
    @Override
    public Component getName() {
        Component custom = getCustomName();
        if (custom != null) {
            return custom;
        }
        String language = level().isClientSide() ? CitizenNames.clientLanguage() : CitizenNames.DEFAULT_LANGUAGE;
        int key = entityData.get(DATA_NAME) ^ (entityData.get(DATA_PROFILE) & 1);
        if (key != cachedNameKey || !language.equals(cachedLanguage)) {
            cachedName = nameIn(language);
            cachedNameKey = key;
            cachedLanguage = language;
        }
        return Component.literal(cachedName);
    }

    /** Walk targets on paths and floors score higher than on natural ground. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBlockState(pos.below()).is(LCTags.Blocks.CITIZEN_OFF_ROAD) ? 0.0F : 10.0F;
    }

    // ------------------------------------------------------------------------------------------------ saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (citizenId != null) {
            tag.putUUID(TAG_ID, citizenId.uuid());
        }
        tag.putLong(TAG_APPEARANCE, entityData.get(DATA_APPEARANCE));
        tag.putInt(TAG_NAME, entityData.get(DATA_NAME));
        tag.putByte(TAG_PROFILE, entityData.get(DATA_PROFILE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID(TAG_ID)) {
            citizenId = new CitizenId(tag.getUUID(TAG_ID));
        }
        entityData.set(DATA_APPEARANCE, tag.getLong(TAG_APPEARANCE));
        entityData.set(DATA_NAME, tag.getInt(TAG_NAME));
        if (tag.contains(TAG_PROFILE)) {
            entityData.set(DATA_PROFILE, (byte) (tag.getByte(TAG_PROFILE) & ~OUTFIT_PREVIEW));
        }
    }
}
