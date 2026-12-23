package dev.livingcities.citizen;

import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Rolls new, unique citizens: name, gender, age, personality, look and starting mood. */
public final class CitizenFactory {
    private CitizenFactory() {
    }

    /**
     * Creates a record (not yet registered).
     *
     * @param ageGroup requested life stage, or {@code null} for a random one using the configured chances
     */
    public static CitizenRecord create(MinecraftServer server, RandomSource random, @Nullable AgeGroup ageGroup, GlobalPos origin) {
        Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        AgeGroup group = ageGroup != null ? ageGroup : randomGroup(random);
        int age = group.randomAge(random);
        List<PersonalityTrait> traits = randomTraits(random);
        CitizenAppearance appearance = CitizenAppearance.random(random, gender, group);
        if (isYoungWoman(gender, group, age) && random.nextDouble() < LCGameplayConfig.CITIZENS.youngWomenLookChance.get()) {
            appearance = appearance.withLook(1 + random.nextInt(CitizenAppearance.YOUNG_WOMAN_LOOKS));
        }
        int mood = 55 + random.nextInt(26);
        return CitizenRecord.create(CitizenId.random(), CitizenName.random(random), gender, age, traits, appearance,
                Occupation.withoutWork(group), origin, mood, server.overworld().getGameTime(), random.nextInt(),
                GameCalendar.day(server));
    }

    /**
     * A police officer: an adult in uniform. {@code workplace} is the patrol point (may be {@code null} for an
     * on-call officer that only exists for one chase).
     */
    public static CitizenRecord createOfficer(MinecraftServer server, RandomSource random, GlobalPos origin,
                                              @Nullable GlobalPos workplace) {
        CitizenRecord record = create(server, random, AgeGroup.ADULT, origin);
        record.setUniform(CitizenAppearance.UNIFORM_POLICE);
        if (workplace != null) {
            record.setWork(workplace, Occupation.POLICE);
        }
        return record;
    }

    /** A temporary officer sent to a crime scene when no police citizen is nearby; deleted after the chase. */
    public static CitizenRecord createOnCallOfficer(MinecraftServer server, RandomSource random, GlobalPos origin) {
        return CitizenRecord.createTemporary(createOfficer(server, random, origin, null));
    }

    /**
     * A passer-by walking the streets or visiting a player's workplace (a customer, a patient…); deleted when no
     * player is near any more. {@code ageGroup} {@code null} rolls a random life stage.
     */
    public static CitizenRecord createPasserby(MinecraftServer server, RandomSource random, @Nullable AgeGroup ageGroup,
                                               GlobalPos origin) {
        return CitizenRecord.createPasserby(create(server, random, ageGroup, origin));
    }

    /**
     * A child of a player's family (Stage 10): born (age 0) or adopted, with the given name, gender and look. The
     * record is not registered yet.
     */
    public static CitizenRecord createChild(MinecraftServer server, RandomSource random, Gender gender, int age,
                                            CitizenName name, CitizenAppearance appearance, GlobalPos origin) {
        int mood = 65 + random.nextInt(21);
        return CitizenRecord.create(CitizenId.random(), name, gender, Math.max(0, age), randomTraits(random), appearance,
                Occupation.STUDENT, origin, mood, server.overworld().getGameTime(), random.nextInt(), GameCalendar.day(server));
    }

    /** Two or three personality traits, never two opposites (for adoption candidates). */
    public static List<PersonalityTrait> rollTraits(RandomSource random) {
        return randomTraits(random);
    }

    private static AgeGroup randomGroup(RandomSource random) {
        double child = LCGameplayConfig.CITIZENS.childChance.get();
        double elder = LCGameplayConfig.CITIZENS.elderChance.get();
        double roll = random.nextDouble();
        if (roll < child) {
            return AgeGroup.CHILD;
        }
        return roll < child + elder ? AgeGroup.ELDER : AgeGroup.ADULT;
    }

    /** Two or three traits, never two opposites. */
    private static List<PersonalityTrait> randomTraits(RandomSource random) {
        int count = random.nextFloat() < 0.35F ? 3 : 2;
        PersonalityTrait[] all = PersonalityTrait.values();
        List<PersonalityTrait> traits = new ArrayList<>(count);
        int attempts = 0;
        while (traits.size() < count && attempts++ < 50) {
            PersonalityTrait trait = all[random.nextInt(all.length)];
            if (!traits.contains(trait) && (trait.opposite() == null || !traits.contains(trait.opposite()))) {
                traits.add(trait);
            }
        }
        return traits;
    }

    /** Women from 18 up to {@code citizens.youngWomenMaxAge} get the complete drawn looks (if enabled). */
    public static boolean isYoungWoman(Gender gender, AgeGroup group, int age) {
        return LCGameplayConfig.CITIZENS.youngWomenLooks.get() && gender == Gender.FEMALE && group == AgeGroup.ADULT
                && age <= LCGameplayConfig.CITIZENS.youngWomenMaxAge.get();
    }

    /**
     * Gives citizens created before the young women looks existed (or with the looks switched off at the time) one
     * of them, chosen by id so that the same citizen always gets the same look. Returns whether the look changed.
     */
    public static boolean updateLook(CitizenRecord record) {
        // Family members keep their look (children keep the one blended from their parents when they grow up).
        if (record.appearance().look() != CitizenAppearance.LOOK_NONE || record.isFamilyMember()
                || !isYoungWoman(record.gender(), record.ageGroup(), record.age())) {
            return false;
        }
        int hash = record.id().hashCode() * 31 + record.age();
        if (Math.floorMod(hash >>> 3, 1000) >= Math.round(LCGameplayConfig.CITIZENS.youngWomenLookChance.get() * 1000.0D)) {
            return false;
        }
        record.setLook(1 + Math.floorMod(hash, CitizenAppearance.YOUNG_WOMAN_LOOKS));
        return true;
    }
}
