package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.citizen.name.CitizenNames;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Persistent data of one citizen, stored in {@link CitizenSavedData} with the world. It lives independently of the
 * entity: when the entity's chunk unloads the record stays, and the entity re-attaches to it by {@link CitizenId}
 * when the chunk loads again. Only the logical server reads or changes records.
 */
public final class CitizenRecord {
    public static final int MIN_MOOD = 0;
    public static final int MAX_MOOD = 100;

    /** The Stage 3 fields (a record codec group holds at most 16 fields). */
    private static final MapCodec<CitizenRecord> BASE_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CitizenId.CODEC.fieldOf("id").forGetter(r -> r.id),
            CitizenName.CODEC.fieldOf("name").forGetter(r -> r.name),
            Gender.CODEC.fieldOf("gender").forGetter(r -> r.gender),
            Codec.intRange(0, 150).fieldOf("age").forGetter(r -> r.age),
            PersonalityTrait.CODEC.listOf().optionalFieldOf("traits", List.of()).forGetter(r -> List.copyOf(r.traits)),
            Codec.LONG.fieldOf("appearance").forGetter(r -> r.appearance),
            Occupation.CODEC.optionalFieldOf("occupation", Occupation.UNEMPLOYED).forGetter(r -> r.occupation),
            GlobalPos.CODEC.optionalFieldOf("home").forGetter(r -> Optional.ofNullable(r.home)),
            GlobalPos.CODEC.optionalFieldOf("workplace").forGetter(r -> Optional.ofNullable(r.workplace)),
            GlobalPos.CODEC.fieldOf("origin").forGetter(r -> r.origin),
            Codec.INT.optionalFieldOf("mood", 60).forGetter(r -> r.mood),
            GlobalPos.CODEC.optionalFieldOf("last_pos").forGetter(r -> Optional.ofNullable(r.lastPos)),
            Codec.LONG.optionalFieldOf("last_seen", 0L).forGetter(r -> r.lastSeen),
            Codec.INT.optionalFieldOf("seed", 0).forGetter(r -> r.seed),
            Codec.LONG.optionalFieldOf("created_day", 0L).forGetter(r -> r.createdDay),
            CitizenActivity.CODEC.optionalFieldOf("activity", CitizenActivity.IDLE).forGetter(r -> r.activity)
    ).apply(instance, CitizenRecord::new));

    /** Saved form: the Stage 3 fields plus Stage 4 additions, all in one flat object. */
    public static final Codec<CitizenRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BASE_CODEC.forGetter(r -> r),
            Codec.BOOL.optionalFieldOf("temporary", false).forGetter(r -> r.temporary),
            ResourceLocation.CODEC.optionalFieldOf("city").forGetter(r -> Optional.ofNullable(r.city)),
            Codec.INT.optionalFieldOf("city_resident", -1).forGetter(r -> r.cityResident),
            Codec.BOOL.optionalFieldOf("passerby", false).forGetter(r -> r.passerby),
            net.minecraft.core.UUIDUtil.CODEC.optionalFieldOf("family").forGetter(r -> Optional.ofNullable(r.family))
    ).apply(instance, (record, temporary, city, cityResident, passerby, family) -> {
        record.temporary = temporary;
        record.passerby = passerby;
        record.family = family.orElse(null);
        record.city = city.orElse(null);
        record.cityResident = city.isPresent() ? cityResident : -1;
        return record;
    }));

    private final CitizenId id;
    private final CitizenName name;
    private final Gender gender;
    /** Mutable since Stage 10: children of a player's family grow up over the in-game days. */
    private int age;
    private final EnumSet<PersonalityTrait> traits;
    private long appearance;
    private final int seed;
    private final long createdDay;
    private final GlobalPos origin;
    private Occupation occupation;
    @Nullable
    private GlobalPos home;
    @Nullable
    private GlobalPos workplace;
    private int mood;
    @Nullable
    private GlobalPos lastPos;
    private long lastSeen;
    private CitizenActivity activity;
    /** Stage 4: an on-call police officer that exists only for one chase and is deleted afterwards. */
    private boolean temporary;
    /**
     * A passer-by on the streets of a city (or a visitor of a player's workplace): always {@link #temporary()}, never
     * saved with the chunk, and deleted when no player is around any more.
     */
    private boolean passerby;
    /** Stage 5: the generated city this citizen lives in, and its resident slot there (-1 if none). */
    @Nullable
    private ResourceLocation city;
    private int cityResident = -1;
    /**
     * Stage 10: the player whose family this citizen belongs to (spouse or child), or {@code null}. Family members
     * are not city residents any more; their entities exist only near players (see {@code FamilyPopulation}).
     */
    @Nullable
    private java.util.UUID family;
    @Nullable
    private SavedData owner;

    private CitizenRecord(CitizenId id, CitizenName name, Gender gender, int age, List<PersonalityTrait> traits,
                          long appearance, Occupation occupation, Optional<GlobalPos> home, Optional<GlobalPos> workplace,
                          GlobalPos origin, int mood, Optional<GlobalPos> lastPos, long lastSeen, int seed,
                          long createdDay, CitizenActivity activity) {
        this.id = id;
        this.name = name;
        this.gender = gender;
        this.age = age;
        this.traits = traits.isEmpty() ? EnumSet.noneOf(PersonalityTrait.class) : EnumSet.copyOf(traits);
        this.appearance = appearance;
        this.occupation = occupation;
        this.home = home.orElse(null);
        this.workplace = workplace.orElse(null);
        this.origin = origin;
        this.mood = Mth.clamp(mood, MIN_MOOD, MAX_MOOD);
        this.lastPos = lastPos.orElse(origin);
        this.lastSeen = lastSeen;
        this.seed = seed;
        this.createdDay = createdDay;
        this.activity = activity;
    }

    /** A new record; used by {@link CitizenFactory}. */
    static CitizenRecord create(CitizenId id, CitizenName name, Gender gender, int age, List<PersonalityTrait> traits,
                                CitizenAppearance appearance, Occupation occupation, GlobalPos origin, int mood,
                                long gameTime, int seed, long createdDay) {
        return new CitizenRecord(id, name, gender, age, traits, appearance.pack(), occupation, Optional.empty(),
                Optional.empty(), origin, mood, Optional.of(origin), gameTime, seed, createdDay, CitizenActivity.IDLE);
    }

    /** A new temporary on-call police officer; used by {@link CitizenFactory#createOnCallOfficer}. */
    static CitizenRecord createTemporary(CitizenRecord base) {
        base.temporary = true;
        base.occupation = Occupation.POLICE;
        return base;
    }

    /** A new passer-by; used by {@link CitizenFactory#createPasserby}. */
    static CitizenRecord createPasserby(CitizenRecord base) {
        base.temporary = true;
        base.passerby = true;
        return base;
    }

    /** Whether this citizen is a passer-by (see {@link #passerby}); passers-by are also {@link #temporary()}. */
    public boolean passerby() {
        return passerby;
    }

    /** Whether this citizen is temporary: an on-call officer or a passer-by, removed when no longer needed. */
    public boolean temporary() {
        return temporary;
    }

    /** The generated city this citizen is a resident of, if any. */
    public Optional<ResourceLocation> city() {
        return Optional.ofNullable(city);
    }

    /** Index of the citizen's resident slot in its city, or -1. */
    public int cityResident() {
        return cityResident;
    }

    /** Whether the citizen belongs to a generated city (its entity exists only near players). */
    public boolean isCityResident() {
        return city != null && cityResident >= 0;
    }

    /** Makes the citizen a resident of a generated city; used when the city population is created. */
    public void setCityResident(ResourceLocation city, int resident) {
        this.city = city;
        this.cityResident = resident;
        changed();
    }

    /** Takes the citizen off its city's resident roster (it moved out, e.g. in with a player's family). */
    public void leaveCity() {
        if (city != null || cityResident >= 0) {
            city = null;
            cityResident = -1;
            changed();
        }
    }

    /** The player whose family this citizen belongs to, if any (Stage 10). */
    public Optional<java.util.UUID> family() {
        return Optional.ofNullable(family);
    }

    /** Whether this citizen is a spouse or child in a player's family. */
    public boolean isFamilyMember() {
        return family != null;
    }

    /** Joins ({@code player}) or leaves ({@code null}) a player's family. */
    public void setFamily(@Nullable java.util.UUID player) {
        if (!java.util.Objects.equals(family, player)) {
            family = player;
            changed();
        }
    }

    void attach(SavedData owner) {
        this.owner = owner;
    }

    private void changed() {
        if (owner != null) {
            owner.setDirty();
        }
    }

    // ------------------------------------------------------------------------------------------------ identity

    public CitizenId id() {
        return id;
    }

    public CitizenName name() {
        return name;
    }

    /** The name as text in the given language (see {@link CitizenNames}). */
    public String displayName(RegistryAccess registries, String language) {
        return CitizenNames.resolve(registries, name, gender, language);
    }

    public Gender gender() {
        return gender;
    }

    public int age() {
        return age;
    }

    public AgeGroup ageGroup() {
        return AgeGroup.ofAge(age);
    }

    /** Changes the age (a family child grows up); returns whether it changed. */
    public boolean setAge(int value) {
        int clamped = Mth.clamp(value, 0, 150);
        if (clamped == age) {
            return false;
        }
        age = clamped;
        changed();
        return true;
    }

    public Set<PersonalityTrait> traits() {
        return EnumSet.copyOf(traits);
    }

    public boolean has(PersonalityTrait trait) {
        return traits.contains(trait);
    }

    public void writePortrait(net.minecraft.nbt.CompoundTag tag) {
        tag.putLong("look", appearancePacked());
        tag.putByte("profile", (byte) CitizenStyle.profile(gender(), ageGroup()));
    }

    public long appearancePacked() {
        return appearance;
    }

    public CitizenAppearance appearance() {
        return CitizenAppearance.unpack(appearance);
    }

    /** Gives the citizen a complete drawn look ({@link CitizenAppearance#LOOK_NONE} = layered look). */
    public void setLook(int look) {
        long packed = appearance().withLook(look).pack();
        if (packed != appearance) {
            appearance = packed;
            changed();
        }
    }

    /** Puts on or takes off a work uniform (see {@link CitizenAppearance#UNIFORM_POLICE}). */
    public void setUniform(int uniform) {
        long packed = appearance().withUniform(uniform).pack();
        if (packed != appearance) {
            appearance = packed;
            changed();
        }
    }

    /** Per-citizen random seed for small schedule offsets. */
    public int seed() {
        return seed;
    }

    public long createdDay() {
        return createdDay;
    }

    /** Where the citizen first appeared; the centre of its walks while it has no home. */
    public GlobalPos origin() {
        return origin;
    }

    // ------------------------------------------------------------------------------------------------ home and work

    public Optional<GlobalPos> home() {
        return Optional.ofNullable(home);
    }

    public void setHome(@Nullable GlobalPos home) {
        this.home = home;
        changed();
    }

    public Optional<GlobalPos> workplace() {
        return Optional.ofNullable(workplace);
    }

    public Occupation occupation() {
        return occupation;
    }

    /** Sets the workplace and occupation together; {@code null} workplace means no job. */
    public void setWork(@Nullable GlobalPos workplace, Occupation occupation) {
        this.workplace = workplace;
        this.occupation = workplace == null ? Occupation.withoutWork(ageGroup()) : occupation;
        changed();
    }

    /**
     * Whether the citizen goes to school (Stage 10): a child of a player's family with a seat at a city school as its
     * "workplace". School hours come from {@code family.schoolStartHour}/{@code schoolEndHour}.
     */
    public boolean attendsSchool() {
        return workplace != null && occupation == Occupation.STUDENT && ageGroup() == AgeGroup.CHILD;
    }

    /** Whether the citizen has working hours today-style (a job with a workplace). */
    public boolean hasJob() {
        return workplace != null && occupation.works();
    }

    /** Whether this citizen is a police officer (patrolling or on call). */
    public boolean isPolice() {
        return occupation == Occupation.POLICE;
    }

    // ------------------------------------------------------------------------------------------------ state

    public int mood() {
        return mood;
    }

    public MoodLevel moodLevel() {
        return MoodLevel.of(mood);
    }

    public void adjustMood(int delta) {
        int value = Mth.clamp(mood + delta, MIN_MOOD, MAX_MOOD);
        if (value != mood) {
            mood = value;
            changed();
        }
    }

    /** Mood the citizen drifts back to over time, depending on personality. */
    public int baselineMood() {
        int base = 60;
        if (has(PersonalityTrait.CHEERFUL)) {
            base += 12;
        }
        if (has(PersonalityTrait.GRUMPY)) {
            base -= 12;
        }
        if (has(PersonalityTrait.FRIENDLY)) {
            base += 4;
        }
        return base;
    }

    /** Moves the mood one step towards the baseline (background simulation). */
    public void driftMood() {
        int baseline = baselineMood();
        if (mood != baseline) {
            adjustMood(mood < baseline ? 1 : -1);
        }
    }

    public GlobalPos lastPos() {
        return lastPos == null ? origin : lastPos;
    }

    /** Game time when the entity last updated this record. */
    public long lastSeen() {
        return lastSeen;
    }

    public void updateSeen(GlobalPos pos, long gameTime) {
        this.lastPos = pos;
        this.lastSeen = gameTime;
        changed();
    }

    public CitizenActivity activity() {
        return activity;
    }

    public void setActivity(CitizenActivity activity) {
        if (this.activity != activity) {
            this.activity = activity;
            changed();
        }
    }
}
