package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.social.Relationship;
import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A data-driven condition of a dialogue entry or quest, written in JSON as an object with a {@code type}:
 * <pre>{@code
 * {"type": "relationship", "min": "friend"}          {"type": "traits", "any": ["grumpy", "shy"]}
 * {"type": "mood", "max": 39}                          {"type": "age", "groups": ["child"]}
 * {"type": "hour", "from": 22, "to": 5}                {"type": "flag", "flag": "introduced", "present": false}
 * }</pre>
 * See {@link Type} for the full list.
 */
public interface DialogueCondition {
    Codec<DialogueCondition> CODEC = Type.CODEC.dispatch("type", DialogueCondition::type, Type::codec);

    boolean test(DialogueEnv env);

    Type type();

    /** All condition types and their JSON names. */
    enum Type implements StringRepresentable {
        RELATIONSHIP(() -> RelationshipCondition.CODEC),
        FRIENDSHIP(() -> FriendshipCondition.CODEC),
        ROMANCE(() -> RomanceCondition.CODEC),
        MOOD(() -> MoodCondition.CODEC),
        TRAITS(() -> TraitsCondition.CODEC),
        NOT_TRAITS(() -> NotTraitsCondition.CODEC),
        AGE(() -> AgeCondition.CODEC),
        GENDER(() -> GenderCondition.CODEC),
        OCCUPATION(() -> OccupationCondition.CODEC),
        ACTIVITY(() -> ActivityCondition.CODEC),
        HOUR(() -> HourCondition.CODEC),
        WEEKEND(() -> WeekendCondition.CODEC),
        RAINING(() -> RainingCondition.CODEC),
        FLAG(() -> FlagCondition.CODEC),
        REPUTATION(() -> ReputationCondition.CODEC),
        RANDOM(() -> RandomCondition.CODEC),
        HAS_HOME(() -> HasHomeCondition.CODEC),
        HAS_WORKPLACE(() -> HasWorkplaceCondition.CODEC),
        TIMES_TALKED(() -> TimesTalkedCondition.CODEC);

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final Supplier<MapCodec<? extends DialogueCondition>> codec;

        Type(Supplier<MapCodec<? extends DialogueCondition>> codec) {
            this.codec = codec;
        }

        public MapCodec<? extends DialogueCondition> codec() {
            return codec.get();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static boolean inRange(int value, Optional<Integer> min, Optional<Integer> max) {
        return value >= min.orElse(Integer.MIN_VALUE) && value <= max.orElse(Integer.MAX_VALUE);
    }

    // ------------------------------------------------------------------------------------------------ conditions

    /** Relationship level between {@code min} and {@code max} (inclusive, both optional). */
    record RelationshipCondition(Optional<Relationship> min, Optional<Relationship> max) implements DialogueCondition {
        static final MapCodec<RelationshipCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Relationship.CODEC.optionalFieldOf("min").forGetter(RelationshipCondition::min),
                Relationship.CODEC.optionalFieldOf("max").forGetter(RelationshipCondition::max)
        ).apply(i, RelationshipCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            Relationship level = env.relationship().level();
            return min.map(level::atLeast).orElse(true) && max.map(m -> m.atLeast(level)).orElse(true);
        }

        @Override
        public Type type() {
            return Type.RELATIONSHIP;
        }
    }

    /** Friendship points (−100…100). */
    record FriendshipCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
        static final MapCodec<FriendshipCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("min").forGetter(FriendshipCondition::min),
                Codec.INT.optionalFieldOf("max").forGetter(FriendshipCondition::max)
        ).apply(i, FriendshipCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return inRange(env.relationship().friendship(), min, max);
        }

        @Override
        public Type type() {
            return Type.FRIENDSHIP;
        }
    }

    /** Romance points (0…100). */
    record RomanceCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
        static final MapCodec<RomanceCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("min").forGetter(RomanceCondition::min),
                Codec.INT.optionalFieldOf("max").forGetter(RomanceCondition::max)
        ).apply(i, RomanceCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return inRange(env.relationship().romance(), min, max);
        }

        @Override
        public Type type() {
            return Type.ROMANCE;
        }
    }

    /** Citizen mood (0…100). */
    record MoodCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
        static final MapCodec<MoodCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("min").forGetter(MoodCondition::min),
                Codec.INT.optionalFieldOf("max").forGetter(MoodCondition::max)
        ).apply(i, MoodCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return inRange(env.record().mood(), min, max);
        }

        @Override
        public Type type() {
            return Type.MOOD;
        }
    }

    /** The citizen has at least one of the traits. */
    record TraitsCondition(List<PersonalityTrait> any) implements DialogueCondition {
        static final MapCodec<TraitsCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PersonalityTrait.CODEC.listOf().fieldOf("any").forGetter(TraitsCondition::any)
        ).apply(i, TraitsCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return any.stream().anyMatch(env.record()::has);
        }

        @Override
        public Type type() {
            return Type.TRAITS;
        }
    }

    /** The citizen has none of the traits. */
    record NotTraitsCondition(List<PersonalityTrait> none) implements DialogueCondition {
        static final MapCodec<NotTraitsCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PersonalityTrait.CODEC.listOf().fieldOf("none").forGetter(NotTraitsCondition::none)
        ).apply(i, NotTraitsCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return none.stream().noneMatch(env.record()::has);
        }

        @Override
        public Type type() {
            return Type.NOT_TRAITS;
        }
    }

    record AgeCondition(List<AgeGroup> groups) implements DialogueCondition {
        static final MapCodec<AgeCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                AgeGroup.CODEC.listOf().fieldOf("groups").forGetter(AgeCondition::groups)
        ).apply(i, AgeCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return groups.contains(env.record().ageGroup());
        }

        @Override
        public Type type() {
            return Type.AGE;
        }
    }

    record GenderCondition(Gender gender) implements DialogueCondition {
        static final MapCodec<GenderCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Gender.CODEC.fieldOf("gender").forGetter(GenderCondition::gender)
        ).apply(i, GenderCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.record().gender() == gender;
        }

        @Override
        public Type type() {
            return Type.GENDER;
        }
    }

    record OccupationCondition(List<Occupation> occupations) implements DialogueCondition {
        static final MapCodec<OccupationCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Occupation.CODEC.listOf().fieldOf("occupations").forGetter(OccupationCondition::occupations)
        ).apply(i, OccupationCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return occupations.contains(env.record().occupation());
        }

        @Override
        public Type type() {
            return Type.OCCUPATION;
        }
    }

    /** What the citizen is doing (as displayed). */
    record ActivityCondition(List<CitizenActivity> activities) implements DialogueCondition {
        static final MapCodec<ActivityCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                CitizenActivity.CODEC.listOf().fieldOf("activities").forGetter(ActivityCondition::activities)
        ).apply(i, ActivityCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return activities.contains(env.activity());
        }

        @Override
        public Type type() {
            return Type.ACTIVITY;
        }
    }

    /** In-game hour in [from, to); wraps around midnight when {@code from > to}. */
    record HourCondition(double from, double to) implements DialogueCondition {
        static final MapCodec<HourCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.doubleRange(0.0D, 24.0D).fieldOf("from").forGetter(HourCondition::from),
                Codec.doubleRange(0.0D, 24.0D).fieldOf("to").forGetter(HourCondition::to)
        ).apply(i, HourCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            double hour = env.hour();
            return from <= to ? hour >= from && hour < to : hour >= from || hour < to;
        }

        @Override
        public Type type() {
            return Type.HOUR;
        }
    }

    record WeekendCondition(boolean value) implements DialogueCondition {
        static final MapCodec<WeekendCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("value", true).forGetter(WeekendCondition::value)
        ).apply(i, WeekendCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.weekend() == value;
        }

        @Override
        public Type type() {
            return Type.WEEKEND;
        }
    }

    record RainingCondition(boolean value) implements DialogueCondition {
        static final MapCodec<RainingCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("value", true).forGetter(RainingCondition::value)
        ).apply(i, RainingCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.level().isRaining() == value;
        }

        @Override
        public Type type() {
            return Type.RAINING;
        }
    }

    /** A memory flag of the pair is present (or absent with {@code "present": false}). */
    record FlagCondition(String flag, boolean present) implements DialogueCondition {
        static final MapCodec<FlagCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("flag").forGetter(FlagCondition::flag),
                Codec.BOOL.optionalFieldOf("present", true).forGetter(FlagCondition::present)
        ).apply(i, FlagCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.relationship().hasFlag(flag) == present;
        }

        @Override
        public Type type() {
            return Type.FLAG;
        }
    }

    /** The player's reputation in the citizen's city. */
    record ReputationCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
        static final MapCodec<ReputationCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("min").forGetter(ReputationCondition::min),
                Codec.INT.optionalFieldOf("max").forGetter(ReputationCondition::max)
        ).apply(i, ReputationCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return inRange(env.reputation(), min, max);
        }

        @Override
        public Type type() {
            return Type.REPUTATION;
        }
    }

    record RandomCondition(float chance) implements DialogueCondition {
        static final MapCodec<RandomCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(RandomCondition::chance)
        ).apply(i, RandomCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.random().nextFloat() < chance;
        }

        @Override
        public Type type() {
            return Type.RANDOM;
        }
    }

    record HasHomeCondition(boolean value) implements DialogueCondition {
        static final MapCodec<HasHomeCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("value", true).forGetter(HasHomeCondition::value)
        ).apply(i, HasHomeCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.record().home().isPresent() == value;
        }

        @Override
        public Type type() {
            return Type.HAS_HOME;
        }
    }

    record HasWorkplaceCondition(boolean value) implements DialogueCondition {
        static final MapCodec<HasWorkplaceCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.optionalFieldOf("value", true).forGetter(HasWorkplaceCondition::value)
        ).apply(i, HasWorkplaceCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return env.record().hasJob() == value;
        }

        @Override
        public Type type() {
            return Type.HAS_WORKPLACE;
        }
    }

    /** How many conversations the pair has had before (0 = first meeting). */
    record TimesTalkedCondition(Optional<Integer> min, Optional<Integer> max) implements DialogueCondition {
        static final MapCodec<TimesTalkedCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("min").forGetter(TimesTalkedCondition::min),
                Codec.INT.optionalFieldOf("max").forGetter(TimesTalkedCondition::max)
        ).apply(i, TimesTalkedCondition::new));

        @Override
        public boolean test(DialogueEnv env) {
            return inRange(env.relationship().timesTalked(), min, max);
        }

        @Override
        public Type type() {
            return Type.TIMES_TALKED;
        }
    }
}
