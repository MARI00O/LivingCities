package dev.livingcities.family;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * {@code /lc family selftest}: builds a family for a made-up player on a free home of a generated city and checks the
 * family rules: marriage and moving in, adoption, a baby with a blended look, growing up and school, needs and the
 * pantry, visiting friends, the save/load round trip and clean-up. Works from the console; removes everything it made.
 */
public final class FamilySelfTest {
    private static final UUID OWNER = UUID.nameUUIDFromBytes("livingcities-selftest-family-owner".getBytes());
    private static final UUID FRIEND = UUID.nameUUIDFromBytes("livingcities-selftest-family-friend".getBytes());
    private static final String OWNER_NAME = "SelfTestParent";

    private FamilySelfTest() {
    }

    public static List<String> run(MinecraftServer server) {
        List<String> log = new ArrayList<>();
        int[] failures = {0};
        PropertyInfo home = findHome(server);
        if (home == null) {
            log.add("FAIL no free house or apartment in any generated city (generate a city first)");
            return log;
        }
        FamilySavedData data = FamilyService.data(server);
        if (data.existing(OWNER) != null) {
            cleanup(server, data, null);
        }
        PropertyRecord property = PropertyService.grantForTest(server, home, OWNER, OWNER_NAME);
        check(log, failures, property != null, "test home granted: " + home.id());
        if (property == null) {
            return log;
        }
        RandomSource random = RandomSource.create(42L);
        List<CitizenId> created = new ArrayList<>();
        try {
            // Marriage and moving in.
            CitizenRecord spouse = CitizenFactory.create(server, random, AgeGroup.ADULT, GlobalPos.of(Level.OVERWORLD, home.entrance()));
            CitizenManager.register(server, spouse);
            created.add(spouse.id());
            Household household = data.household(OWNER, OWNER_NAME);
            household.fiance = spouse.id();
            FamilyService.marry(server, OWNER, OWNER_NAME, spouse);
            check(log, failures, spouse.id().equals(household.spouse) && household.fiance == null, "spouse registered, engagement closed");
            check(log, failures, spouse.family().filter(OWNER::equals).isPresent() && spouse.isFamilyMember(), "spouse belongs to the family");
            check(log, failures, home.id().equals(household.home), "first own home became the family home");
            check(log, failures, !spouse.isCityResident(), "spouse left the city roster");
            int beds = FamilyService.bedsIn(server.overworld(), home).size();
            check(log, failures, beds == 0 || spouse.home().isPresent(), "spouse got a bed (" + beds + " beds in the home)");
            check(log, failures, FamilyService.householdOf(server, spouse.id()) == household, "household found from the spouse");

            // Adoption.
            int maxChildren = LCGameplayConfig.FAMILY.maxChildren.get();
            Gender girl = Gender.FEMALE;
            CitizenRecord adopted = FamilyService.addChild(server, household, CitizenName.random(random), girl, 8,
                    FamilyGenetics.randomChild(random, girl), true);
            created.add(adopted.id());
            Household.Member adoptedMember = household.member(adopted.id());
            check(log, failures, adoptedMember != null && adoptedMember.adopted() && adoptedMember.role() == FamilyRole.CHILD,
                    "adopted child is a member");
            check(log, failures, adopted.age() == 8 && FamilyService.ageOf(adoptedMember, FamilyService.today(server)) == 8,
                    "adopted child is 8 (record " + adopted.age() + ")");
            check(log, failures, adopted.name().last() == spouse.name().last(), "child takes the spouse's family name");
            check(log, failures, maxChildren < 1 || FamilyService.childCount(household) == 1, "one child counted");

            // A baby with a blended look.
            // The player's sampled colours are stored as palette indices: the darkest skin, black hair.
            household.playerSkin = FamilyGenetics.nearestSkin(CitizenAppearance.SKIN_TONES[CitizenAppearance.SKIN_TONES.length - 1]);
            household.playerHair = FamilyGenetics.nearestHair(CitizenAppearance.HAIR_COLORS[0]);
            household.babyDueDay = FamilyService.today(server);
            FamilyService.deliverBaby(server, household);
            CitizenRecord baby = household.children().stream().map(member -> CitizenManager.get(server, member.id()).orElse(null))
                    .filter(record -> record != null && !record.id().equals(adopted.id())).findFirst().orElse(null);
            check(log, failures, baby != null && household.babyDueDay < 0, "baby delivered");
            if (baby == null) {
                return log;
            }
            created.add(baby.id());
            int spouseSkin = spouse.appearance().skin();
            int playerSkin = household.playerSkin;
            int babySkin = baby.appearance().skin();
            check(log, failures, babySkin >= Math.min(spouseSkin, playerSkin) - 1 && babySkin <= Math.max(spouseSkin, playerSkin) + 1,
                    "baby skin " + babySkin + " between parents " + spouseSkin + " and " + playerSkin);
            check(log, failures, baby.age() == 0 && baby.isFamilyMember(), "baby is a newborn family member");

            // Growing up: the baby reaches school age, the adopted child becomes an adult.
            int perYear = Math.max(1, LCGameplayConfig.FAMILY.daysPerYear.get());
            int schoolAge = LCGameplayConfig.FAMILY.schoolAge.get();
            household.member(baby.id()).birthDay -= (long) schoolAge * perYear;
            adoptedMember.birthDay -= (long) (FamilyService.ADULT_AGE - 8) * perYear;
            FamilyService.updateChildren(server, household, false);
            check(log, failures, baby.age() == schoolAge, "baby grew to " + baby.age() + " (school age " + schoolAge + ")");
            boolean hasSchool = FamilyService.schoolSeat(server, household, baby) != null;
            if (hasSchool) {
                check(log, failures, baby.attendsSchool() && baby.workplace().isPresent(), "school-age child has a seat at the city school");
            } else {
                log.add("skip the city of the test home has no school");
            }
            check(log, failures, adopted.age() == FamilyService.ADULT_AGE && adopted.occupation() != Occupation.STUDENT,
                    "adopted child grew up and left school");

            // Needs and the pantry.
            long today = FamilyService.today(server);
            household.pantry = 0;
            household.members.values().forEach(member -> member.setNeed(FamilyNeed.FOOD, FamilyNeed.MAX));
            FamilyService.simulateDay(server, household, null, today);
            Household.Member spouseMember = household.member(spouse.id());
            check(log, failures, spouseMember.need(FamilyNeed.FOOD) < FamilyNeed.MAX, "empty pantry: the family goes hungry ("
                    + spouseMember.need(FamilyNeed.FOOD) + ")");
            int daily = FamilyService.dailyFood(server, household);
            household.pantry = daily * 2;
            int fun = spouseMember.need(FamilyNeed.FUN);
            FamilyService.simulateDay(server, household, null, today);
            check(log, failures, household.pantry == daily && spouseMember.need(FamilyNeed.FOOD) == FamilyNeed.MAX,
                    "stocked pantry feeds everyone (" + daily + " food a day)");
            check(log, failures, spouseMember.need(FamilyNeed.FUN) <= fun, "fun drops without play");

            // Friends and visits.
            household.friends.put(FRIEND, "SelfTestFriend");
            household.visitors.put(FRIEND, today + 1);
            check(log, failures, FamilyService.isVisitor(server, property, FRIEND), "invited friend may enter the home");
            check(log, failures, !FamilyService.isVisitor(server, property, UUID.randomUUID()), "strangers may not enter");
            check(log, failures, OWNER_NAME.equals(FamilyService.hostIfFriend(server, spouse, FRIEND)), "family recognizes the friend");

            // Save/load round trip.
            FamilySavedData loaded = data.roundTrip(server.registryAccess());
            Household copy = loaded.existing(OWNER);
            check(log, failures, copy != null && copy.members.size() == household.members.size() && copy.pantry == household.pantry
                            && spouse.id().equals(copy.spouse) && copy.friends.equals(household.friends) && copy.visitors.equals(household.visitors)
                            && copy.member(baby.id()) != null && copy.member(baby.id()).birthDay == household.member(baby.id()).birthDay,
                    "household survives save/load");
        } catch (RuntimeException e) {
            check(log, failures, false, "exception: " + e);
        } finally {
            cleanup(server, data, created);
            check(log, failures, data.existing(OWNER) == null && PropertyService.data(server).get(home.id()) == null, "everything removed");
        }
        log.add(failures[0] == 0 ? "ALL PASSED" : failures[0] + " FAILED");
        return log;
    }

    private static void cleanup(MinecraftServer server, FamilySavedData data, List<CitizenId> created) {
        Household household = data.existing(OWNER);
        List<CitizenId> ids = new ArrayList<>(created == null ? List.of() : created);
        if (household != null) {
            household.members.keySet().forEach(id -> {
                if (!ids.contains(id)) {
                    ids.add(id);
                }
            });
        }
        for (CitizenId id : ids) {
            CitizenManager.remove(server, id);
        }
        for (PropertyRecord record : List.copyOf(PropertyService.data(server).of(OWNER))) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info != null) {
                PropertyService.vacate(server, record, info, false);
            }
        }
        data.remove(OWNER);
    }

    private static PropertyInfo findHome(MinecraftServer server) {
        for (CityRecord city : CityRegistry.data(server).cities()) {
            for (PropertyInfo info : PropertyCatalog.of(city).all()) {
                if (info.kind() != PropertyKind.BUSINESS && !info.occupied() && PropertyService.data(server).get(info.id()) == null) {
                    return info;
                }
            }
        }
        return null;
    }

    private static void check(List<String> log, int[] failures, boolean ok, String what) {
        log.add((ok ? "ok   " : "FAIL ") + what);
        if (!ok) {
            failures[0]++;
        }
    }
}
