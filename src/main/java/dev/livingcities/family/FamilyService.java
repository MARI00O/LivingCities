package dev.livingcities.family;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyId;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import dev.livingcities.registry.LCItems;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Player families (Stage 10): proposals, marriage, the spouse and children moving into the player's home, adoption
 * and babies, children growing up and going to school, the daily needs and the pantry, and the friends the family
 * knows. The wedding itself is run by {@link WeddingCeremony}, the screen by {@link FamilyMenu}, the entities by
 * {@link FamilyPopulation}. Call only on the server thread.
 */
public final class FamilyService {
    private static final int DAY_CHECK_INTERVAL = 100;
    /** Children are adults (and leave school) from this age. */
    public static final int ADULT_AGE = 18;
    /** Children below this age are babies and toddlers: they stay at home and eat half. */
    public static final int TODDLER_AGE = 3;
    public static final String FLAG_ENGAGED = "engaged";
    public static final String FLAG_FAMILY = "family";

    private FamilyService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(FamilyService::onServerTick);
        bus.addListener(FamilyService::onLogin);
        bus.addListener(FamilyService::onLogout);
        bus.addListener(FamilyService::onServerStopping);
        bus.addListener(FamilyService::onServerStopped);
    }

    public static FamilySavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FamilySavedData.FACTORY, FamilySavedData.NAME);
    }

    // ------------------------------------------------------------------------------------------------ queries

    public static Household household(ServerPlayer player) {
        return data(player.server).household(player.getUUID(), player.getGameProfile().getName());
    }

    @Nullable
    public static Household existing(MinecraftServer server, UUID owner) {
        return data(server).existing(owner);
    }

    /** The household the citizen belongs to (as spouse, fiancé or child), if any. */
    @Nullable
    public static Household householdOf(MinecraftServer server, CitizenId citizen) {
        return data(server).householdOf(citizen);
    }

    /** Whether the citizen is the spouse or a child of this player. */
    public static boolean isFamilyOf(ServerPlayer player, CitizenRecord record) {
        return record.family().filter(player.getUUID()::equals).isPresent();
    }

    @Nullable
    public static Household.Member memberOf(ServerPlayer player, CitizenRecord record) {
        if (!isFamilyOf(player, record)) {
            return null;
        }
        Household household = existing(player.server, player.getUUID());
        return household == null ? null : household.member(record.id());
    }

    public static boolean isFiance(ServerPlayer player, CitizenRecord record) {
        Household household = existing(player.server, player.getUUID());
        return household != null && record.id().equals(household.fiance);
    }

    public static long today(MinecraftServer server) {
        return GameCalendar.day(server);
    }

    /** Age in years of a child member on the given day. */
    public static int ageOf(Household.Member member, long day) {
        int perYear = Math.max(1, LCGameplayConfig.FAMILY.daysPerYear.get());
        return (int) Math.max(0L, Math.floorDiv(day - member.birthDay, perYear));
    }

    /** The family home, if the owner still holds it. */
    @Nullable
    public static PropertyInfo homeInfo(MinecraftServer server, Household household) {
        if (household.home == null) {
            return null;
        }
        PropertyRecord record = PropertyService.data(server).get(household.home);
        if (record == null || !record.isMember(household.owner)) {
            return null;
        }
        return PropertyCatalog.get(server, household.home);
    }

    /** Homes (houses and apartments) the player owns, rents or shares, in order of acquisition. */
    public static List<PropertyInfo> homesOf(MinecraftServer server, UUID player) {
        List<PropertyInfo> homes = new ArrayList<>();
        for (PropertyRecord record : PropertyService.data(server).of(player)) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info != null && info.kind() != PropertyKind.BUSINESS) {
                homes.add(info);
            }
        }
        return homes;
    }

    /** Whether the player may come into the property as an invited friend of the family living there. */
    public static boolean isVisitor(MinecraftServer server, PropertyRecord property, UUID player) {
        long today = today(server);
        for (Household household : data(server).all()) {
            if (property.id().equals(household.home)) {
                Long until = household.visitors.get(player);
                if (until != null && today <= until) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The name of the host if the player is a friend the citizen's family knows, otherwise {@code null}. */
    @Nullable
    public static String hostIfFriend(MinecraftServer server, CitizenRecord record, UUID player) {
        Optional<UUID> owner = record.family();
        if (owner.isEmpty() || owner.get().equals(player)) {
            return null;
        }
        Household household = existing(server, owner.get());
        return household != null && household.friends.containsKey(player) ? household.ownerName : null;
    }

    public static int childCount(Household household) {
        return household.children().size() + (household.babyDueDay >= 0 ? 1 : 0);
    }

    /** Food points the family eats per day. */
    public static int dailyFood(MinecraftServer server, Household household) {
        long today = today(server);
        int total = 0;
        for (Household.Member member : household.members.values()) {
            total += portion(member, today);
        }
        return total;
    }

    private static int portion(Household.Member member, long day) {
        if (member.role == FamilyRole.SPOUSE) {
            return LCGameplayConfig.FAMILY.foodAdult.get();
        }
        int age = ageOf(member, day);
        if (age >= ADULT_AGE) {
            return LCGameplayConfig.FAMILY.foodAdult.get();
        }
        int child = LCGameplayConfig.FAMILY.foodChild.get();
        return age < TODDLER_AGE ? (child + 1) / 2 : child;
    }

    // ------------------------------------------------------------------------------------------------ proposal

    /** Whether the player may propose to this partner now (thresholds reached, nobody else promised). */
    public static boolean canPropose(ServerPlayer player, CitizenRecord record, RelationshipData data) {
        if (record.ageGroup() == AgeGroup.CHILD || record.temporary() || record.isFamilyMember()) {
            return false;
        }
        if (data.bond() != Relationship.PARTNER) {
            return false;
        }
        Household household = existing(player.server, player.getUUID());
        if (household != null && (household.spouse != null || household.fiance != null)) {
            return false;
        }
        return data.friendship() >= LCGameplayConfig.FAMILY.proposeFriendship.get()
                && data.romance() >= LCGameplayConfig.FAMILY.proposeRomance.get();
    }

    public enum ProposalResult {
        YES,
        NO,
        NO_RING
    }

    /** The player proposes with the ring in the main hand. The ring is used up when the answer is yes. */
    public static ProposalResult propose(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, RelationshipData data) {
        ItemStack ring = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!ring.is(LCItems.ENGAGEMENT_RING.get())) {
            return ProposalResult.NO_RING;
        }
        if (record.mood() < 25 || data.isAngry(player.serverLevel().getGameTime())) {
            return ProposalResult.NO;
        }
        if (!player.getAbilities().instabuild) {
            ring.shrink(1);
        }
        Household household = household(player);
        household.fiance = record.id();
        household.engagedDay = today(player.server);
        data.setFlag(FLAG_ENGAGED, true);
        record.adjustMood(20);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HEART, citizen.getX(), citizen.getEyeY() + 0.4D, citizen.getZ(), 8, 0.4D, 0.3D, 0.4D, 0.0D);
        level.playSound(null, citizen.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.8F, 1.4F);
        player.sendSystemMessage(Component.translatable(LCLang.FAMILY_ENGAGED,
                DialogueService.nameOf(citizen, record, player), Component.keybind(LCLang.KEY_FAMILY)).withStyle(ChatFormatting.LIGHT_PURPLE));
        return ProposalResult.YES;
    }

    // ------------------------------------------------------------------------------------------------ marriage

    /**
     * Marries the player to the fiancé (end of the wedding): the bond becomes {@link Relationship#SPOUSE} and the spouse
     * moves into the family home (or as soon as there is one).
     */
    public static void marry(MinecraftServer server, UUID owner, String ownerName, CitizenRecord spouse) {
        Household household = data(server).household(owner, ownerName);
        long today = today(server);
        household.fiance = null;
        household.spouse = spouse.id();
        household.weddingDay = today;
        Household.Member member = new Household.Member(spouse.id(), FamilyRole.SPOUSE, today);
        household.members.put(spouse.id(), member);
        RelationshipData relationship = SocialService.relationship(server, owner, spouse.id());
        relationship.setBond(Relationship.SPOUSE);
        relationship.setFlag(FLAG_ENGAGED, false);
        relationship.setFlag(FLAG_FAMILY, true);
        spouse.setFamily(owner);
        spouse.adjustMood(30);
        if (household.home == null) {
            List<PropertyInfo> homes = homesOf(server, owner);
            if (!homes.isEmpty()) {
                household.home = homes.get(0).id();
            }
        }
        household.lastProcessedDay = Math.max(household.lastProcessedDay, today);
        CitizenManager.entity(server, spouse.id()).ifPresent(CitizenEntity::onFamilyChanged);
        dev.livingcities.phone.PhoneNews.achievement(server, owner, Component.translatable(dev.livingcities.lang.LCPhoneLang.NEWS_ACH_WEDDING,
                dev.livingcities.phone.PhoneNews.citizenName(server, spouse)));
        if (!moveIn(server, household)) {
            PropertyService.notifyPlayer(server, owner, Component.translatable(LCLang.FAMILY_NEEDS_HOME,
                    displayName(server, spouse, owner)).withStyle(ChatFormatting.YELLOW));
        }
    }

    /** Moves every member into the family home and gives each a bed. Returns whether there is a home. */
    public static boolean moveIn(MinecraftServer server, Household household) {
        PropertyInfo info = homeInfo(server, household);
        if (info == null) {
            return false;
        }
        for (Household.Member member : household.members()) {
            CitizenManager.get(server, member.id).ifPresent(record -> leaveCity(server, record));
        }
        assignBeds(server, household, info);
        updateChildren(server, household, false);
        return true;
    }

    /** Takes a citizen off its city's roster; the job stays if the config allows it. */
    static void leaveCity(MinecraftServer server, CitizenRecord record) {
        boolean keepJob = LCGameplayConfig.FAMILY.spouseKeepsJob.get() && record.hasJob();
        if (record.isCityResident() && record.city().isPresent()) {
            CityRecord city = CityRegistry.get(server, record.city().get());
            Resident resident = city == null ? null : city.resident(record.cityResident());
            if (resident != null && record.id().equals(resident.citizen())) {
                if (keepJob && resident.hasJob()) {
                    // The job goes with the citizen; whoever moves into the old home looks for another one.
                    city.assignJob(resident, -1, -1);
                }
                city.vacate(resident, today(server));
            }
            record.leaveCity();
        }
        if (!keepJob && record.occupation() != Occupation.STUDENT && record.hasJob()) {
            CitizenManager.setWork(server, record, null, Occupation.UNEMPLOYED);
        }
        CitizenManager.entity(server, record.id()).ifPresent(CitizenEntity::onFamilyChanged);
    }

    /** Beds (head halves) inside the property. */
    public static List<BlockPos> bedsIn(ServerLevel level, PropertyInfo info) {
        List<BlockPos> beds = new ArrayList<>();
        BoundingBox area = info.area();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
                        beds.add(cursor.immutable());
                    }
                }
            }
        }
        return beds;
    }

    /**
     * Gives every member a bed of the home: the spouse first, then the children from the oldest. The bed the owner
     * sleeps in (their respawn point, or the first bed when it is unknown and there are beds to spare) stays free.
     * Members without a bed live at a spot near the entrance and complain.
     */
    static void assignBeds(MinecraftServer server, Household household, PropertyInfo info) {
        ServerLevel level = server.overworld();
        List<BlockPos> free = bedsIn(level, info);
        ServerPlayer owner = server.getPlayerList().getPlayer(household.owner);
        BlockPos respawn = owner != null && owner.getRespawnDimension() == Level.OVERWORLD ? owner.getRespawnPosition() : null;
        if (respawn != null) {
            free.removeIf(bed -> bed.distManhattan(respawn) <= 1);
        } else if (free.size() > household.members.size()) {
            free.remove(0);
        }
        List<Household.Member> order = new ArrayList<>(household.members.values());
        long today = today(server);
        order.sort((a, b) -> a.role != b.role ? a.role.compareTo(b.role) : Long.compare(a.birthDay, b.birthDay));
        Set<BlockPos> taken = new HashSet<>();
        List<CitizenRecord> homeless = new ArrayList<>();
        // Keep beds that are still valid.
        for (Household.Member member : order) {
            CitizenRecord record = CitizenManager.get(server, member.id).orElse(null);
            if (record == null) {
                continue;
            }
            BlockPos current = record.home().filter(home -> home.dimension() == Level.OVERWORLD).map(GlobalPos::pos).orElse(null);
            if (current != null && free.contains(current) && taken.add(current)) {
                continue;
            }
            homeless.add(record);
        }
        for (CitizenRecord record : homeless) {
            BlockPos bed = null;
            for (BlockPos candidate : free) {
                if (!taken.contains(candidate)) {
                    bed = candidate;
                    break;
                }
            }
            if (bed != null) {
                taken.add(bed);
                CitizenManager.setHome(server, record, GlobalPos.of(Level.OVERWORLD, bed));
            } else {
                BlockPos spot = CitizenPlaces.standableNear(level, info.entrance(), 3);
                CitizenManager.setHome(server, record, GlobalPos.of(Level.OVERWORLD, spot != null ? spot : info.entrance()));
            }
        }
        if (today >= 0 && homeless.size() > 0 && taken.size() < household.members.size()) {
            PropertyService.notifyPlayer(server, household.owner,
                    Component.translatable(LCLang.FAMILY_NO_BEDS).withStyle(ChatFormatting.YELLOW));
        }
    }

    /** Changes the family home and moves everybody there. */
    public static boolean setHome(ServerPlayer player, PropertyId id) {
        Household household = household(player);
        boolean valid = homesOf(player.server, player.getUUID()).stream().anyMatch(info -> info.id().equals(id));
        if (!valid) {
            return false;
        }
        household.home = id;
        for (Household.Member member : household.members()) {
            CitizenManager.get(player.server, member.id).ifPresent(record -> record.setHome(null));
        }
        moveIn(player.server, household);
        return true;
    }

    // ------------------------------------------------------------------------------------------------ children

    /** Fresh adoption candidates once a day. */
    static void refreshCandidates(MinecraftServer server, Household household) {
        long today = today(server);
        if (household.candidatesDay == today && !household.candidates.isEmpty()) {
            return;
        }
        household.candidatesDay = today;
        household.candidates.clear();
        RandomSource random = RandomSource.create(household.owner.getLeastSignificantBits() ^ today * 341873128712L);
        int min = Math.min(LCGameplayConfig.FAMILY.adoptionMinAge.get(), LCGameplayConfig.FAMILY.adoptionMaxAge.get());
        int max = Math.max(LCGameplayConfig.FAMILY.adoptionMinAge.get(), LCGameplayConfig.FAMILY.adoptionMaxAge.get());
        for (int i = 0; i < LCGameplayConfig.FAMILY.adoptionCandidates.get(); i++) {
            Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            household.candidates.add(new Household.Candidate(CitizenName.random(random), gender,
                    min + random.nextInt(max - min + 1), FamilyGenetics.randomChild(random, gender).pack()));
        }
    }

    /** Why the player cannot take a child in now, or {@code null} if they can. */
    @Nullable
    public static Component childBlocker(MinecraftServer server, Household household) {
        if (homeInfo(server, household) == null) {
            return Component.translatable(LCLang.FAMILY_ERROR_NO_HOME);
        }
        if (childCount(household) >= LCGameplayConfig.FAMILY.maxChildren.get()) {
            return Component.translatable(LCLang.FAMILY_ERROR_MAX_CHILDREN, LCGameplayConfig.FAMILY.maxChildren.get());
        }
        return null;
    }

    /** Adopts candidate {@code index} for the agency fee. Returns an error, or {@code null} on success. */
    @Nullable
    public static Component adopt(ServerPlayer player, int index) {
        Household household = household(player);
        refreshCandidates(player.server, household);
        Component blocker = childBlocker(player.server, household);
        if (blocker != null) {
            return blocker;
        }
        if (index < 0 || index >= household.candidates.size()) {
            return Component.translatable(LCLang.FAMILY_ERROR_GONE);
        }
        long fee = LCGameplayConfig.FAMILY.adoptionFee.get();
        if (fee > 0 && !BankService.charge(player, fee, TransactionType.ADOPTION, "")) {
            return Component.translatable(LCLang.FAMILY_ERROR_MONEY, Money.text(fee, player));
        }
        Household.Candidate candidate = household.candidates.remove(index);
        CitizenRecord child = addChild(player.server, household, candidate.name(), candidate.gender(), candidate.age(),
                candidate.look(), true);
        player.sendSystemMessage(Component.translatable(LCLang.FAMILY_ADOPTED, displayName(player.server, child, player.getUUID()),
                candidate.age()).withStyle(ChatFormatting.GREEN));
        return null;
    }

    /** Takes a child into the family (adopted or newborn) and gives it a bed. */
    public static CitizenRecord addChild(MinecraftServer server, Household household, CitizenName name, Gender gender, int age,
                                         CitizenAppearance look, boolean adopted) {
        long today = today(server);
        CitizenRecord spouse = household.spouse == null ? null : CitizenManager.get(server, household.spouse).orElse(null);
        // Children take the family name of the spouse; a single parent's child keeps its own.
        CitizenName childName = spouse != null ? new CitizenName(name.first(), spouse.name().last()) : name;
        PropertyInfo info = homeInfo(server, household);
        GlobalPos origin = GlobalPos.of(Level.OVERWORLD, info != null ? info.entrance() : server.overworld().getSharedSpawnPos());
        CitizenRecord record = CitizenFactory.createChild(server, server.overworld().getRandom(), gender, age, childName, look, origin);
        record.setFamily(household.owner);
        CitizenManager.register(server, record);
        Household.Member member = new Household.Member(record.id(), FamilyRole.CHILD, today);
        member.adopted = adopted;
        member.birthDay = today - (long) age * Math.max(1, LCGameplayConfig.FAMILY.daysPerYear.get());
        household.members.put(record.id(), member);
        RelationshipData relationship = SocialService.relationship(server, household.owner, record.id());
        relationship.setFriendship(RelationshipData.MAX_FRIENDSHIP);
        relationship.setFlag(FLAG_FAMILY, true);
        relationship.setFlag("introduced", true);
        if (info != null) {
            assignBeds(server, household, info);
        }
        updateChildren(server, household, false);
        dev.livingcities.phone.PhoneNews.achievement(server, household.owner, Component.translatable(adopted
                ? dev.livingcities.lang.LCPhoneLang.NEWS_ACH_ADOPTED : dev.livingcities.lang.LCPhoneLang.NEWS_ACH_BABY,
                dev.livingcities.phone.PhoneNews.citizenName(server, record)));
        return record;
    }

    /** Why the couple cannot have a baby now, or {@code null}. */
    @Nullable
    public static Component babyBlocker(MinecraftServer server, Household household) {
        CitizenRecord spouse = household.spouse == null ? null : CitizenManager.get(server, household.spouse).orElse(null);
        if (spouse == null) {
            return Component.translatable(LCLang.FAMILY_ERROR_NOT_MARRIED);
        }
        if (household.babyDueDay >= 0) {
            return Component.translatable(LCLang.FAMILY_ERROR_BABY_COMING);
        }
        Component blocker = childBlocker(server, household);
        if (blocker != null) {
            return blocker;
        }
        if (spouse.mood() < LCGameplayConfig.FAMILY.babyMinMood.get()) {
            return Component.translatable(LCLang.FAMILY_ERROR_SPOUSE_MOOD);
        }
        return null;
    }

    /** The couple decides to have a baby; it arrives after {@code family.babyDays}. */
    @Nullable
    public static Component planBaby(ServerPlayer player) {
        Household household = household(player);
        Component blocker = babyBlocker(player.server, household);
        if (blocker != null) {
            return blocker;
        }
        int days = LCGameplayConfig.FAMILY.babyDays.get();
        household.babyDueDay = today(player.server) + days;
        if (days == 0) {
            deliverBaby(player.server, household);
        } else {
            player.sendSystemMessage(Component.translatable(LCLang.FAMILY_BABY_PLANNED, days).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return null;
    }

    /** The baby arrives: a newborn that looks like both parents. */
    static void deliverBaby(MinecraftServer server, Household household) {
        household.babyDueDay = -1L;
        CitizenRecord spouse = household.spouse == null ? null : CitizenManager.get(server, household.spouse).orElse(null);
        if (spouse == null || homeInfo(server, household) == null) {
            return;
        }
        RandomSource random = server.overworld().getRandom();
        Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        CitizenAppearance look = FamilyGenetics.blend(random, gender, spouse.appearance(), household.playerSkin, household.playerHair);
        CitizenRecord baby = addChild(server, household, CitizenName.random(random), gender, 0, look, false);
        spouse.adjustMood(25);
        PropertyService.notifyPlayer(server, household.owner, Component.translatable(LCLang.FAMILY_BABY_BORN,
                displayName(server, baby, household.owner), displayName(server, spouse, household.owner)).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Brings the children's ages, school seats and looks up to date. {@code announce} sends the "grown up" and "starts
     * school" messages.
     */
    static void updateChildren(MinecraftServer server, Household household, boolean announce) {
        long today = today(server);
        int schoolAge = LCGameplayConfig.FAMILY.schoolAge.get();
        for (Household.Member member : household.children()) {
            CitizenRecord record = CitizenManager.get(server, member.id).orElse(null);
            if (record == null) {
                continue;
            }
            int age = ageOf(member, today);
            boolean changed = record.setAge(age);
            if (age >= ADULT_AGE) {
                if (record.occupation() == Occupation.STUDENT) {
                    CitizenManager.setWork(server, record, null, Occupation.UNEMPLOYED);
                    if (announce) {
                        PropertyService.notifyPlayer(server, household.owner, Component.translatable(LCLang.FAMILY_GROWN_UP,
                                displayName(server, record, household.owner)).withStyle(ChatFormatting.GREEN));
                    }
                    changed = false;
                }
            } else if (age >= schoolAge) {
                GlobalPos seat = schoolSeat(server, household, record);
                if (seat != null && !seat.equals(record.workplace().orElse(null))) {
                    boolean first = record.workplace().isEmpty();
                    CitizenManager.setWork(server, record, seat, Occupation.STUDENT);
                    changed = false;
                    if (announce && first) {
                        PropertyService.notifyPlayer(server, household.owner, Component.translatable(LCLang.FAMILY_STARTS_SCHOOL,
                                displayName(server, record, household.owner)).withStyle(ChatFormatting.GREEN));
                    }
                }
            } else if (record.workplace().isPresent()) {
                CitizenManager.setWork(server, record, null, Occupation.STUDENT);
                changed = false;
            }
            if (changed) {
                CitizenManager.entity(server, record.id()).ifPresent(CitizenEntity::refreshFromRecord);
            }
        }
    }

    /**
     * A chair in the school of the home's city (the nearest school), one per child where possible. {@code null} when the
     * city has no school or there is no home.
     */
    @Nullable
    static GlobalPos schoolSeat(MinecraftServer server, Household household, CitizenRecord child) {
        PropertyInfo info = homeInfo(server, household);
        if (info == null) {
            return null;
        }
        CityRecord city = info.city();
        PlotRecord school = null;
        double best = Double.MAX_VALUE;
        for (PlotRecord plot : city.plots()) {
            if (plot.type() != PlotType.SCHOOL) {
                continue;
            }
            double distance = plot.bounds().getCenter().distSqr(info.entrance());
            if (distance < best) {
                best = distance;
                school = plot;
            }
        }
        if (school == null) {
            return null;
        }
        List<BlockPos> chairs = school.studentSeats();
        if (chairs.isEmpty()) {
            return school.entrances().isEmpty() ? null : GlobalPos.of(Level.OVERWORLD, school.entrances().getFirst());
        }
        GlobalPos current = child.workplace().orElse(null);
        if (current != null && chairs.contains(current.pos())) {
            return current;
        }
        Set<BlockPos> used = new HashSet<>();
        for (Household other : data(server).all()) {
            for (Household.Member member : other.children()) {
                if (!member.id.equals(child.id())) {
                    CitizenManager.get(server, member.id).flatMap(CitizenRecord::workplace).ifPresent(work -> used.add(work.pos()));
                }
            }
        }
        int start = Math.floorMod(child.seed(), chairs.size());
        for (int i = 0; i < chairs.size(); i++) {
            BlockPos chair = chairs.get((start + i) % chairs.size());
            if (!used.contains(chair)) {
                return GlobalPos.of(Level.OVERWORLD, chair);
            }
        }
        return GlobalPos.of(Level.OVERWORLD, chairs.get(start));
    }

    // ------------------------------------------------------------------------------------------------ daily life

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % DAY_CHECK_INTERVAL == 0) {
            processDays(server);
        }
        WeddingCeremony.tick(server);
        FamilyPopulation.tick(server);
        FamilyMenu.tick(server);
    }

    /** Works off finished days of every family whose owner is online (catching up after a break). */
    public static void processDays(MinecraftServer server) {
        long today = today(server);
        for (Household household : List.copyOf(data(server).all())) {
            if (household.members.isEmpty() && household.babyDueDay < 0) {
                household.lastProcessedDay = today;
                continue;
            }
            if (household.lastProcessedDay < 0) {
                household.lastProcessedDay = today;
            }
            ServerPlayer owner = server.getPlayerList().getPlayer(household.owner);
            if (owner != null && household.lastProcessedDay < today) {
                int days = (int) Math.min(today - household.lastProcessedDay, LCGameplayConfig.FAMILY.maxCatchUpDays.get());
                for (int i = days - 1; i >= 0; i--) {
                    simulateDay(server, household, owner, today - i);
                }
                household.lastProcessedDay = today;
                reportNeeds(server, household, owner);
            }
            if (household.babyDueDay >= 0 && today >= household.babyDueDay) {
                deliverBaby(server, household);
            }
            updateChildren(server, household, true);
        }
    }

    // ------------------------------------------------------------------------------------------------ test helpers

    /** {@code /lc family engage}: the citizen becomes the player's fiancé(e) without ring or relationship check. */
    public static void engageForTest(ServerPlayer player, CitizenRecord record) {
        Household household = household(player);
        household.fiance = record.id();
        household.engagedDay = today(player.server);
    }

    /** {@code /lc family baby}: the baby arrives at once (planned or not). */
    public static void deliverBabyNow(MinecraftServer server, Household household) {
        deliverBaby(server, household);
    }

    /** {@code /lc family grow}: every child is {@code years} older. */
    public static void growForTest(MinecraftServer server, Household household, int years) {
        long days = (long) years * Math.max(1, LCGameplayConfig.FAMILY.daysPerYear.get());
        for (Household.Member member : household.children()) {
            member.birthDay -= days;
        }
        updateChildren(server, household, true);
    }

    /** {@code /lc family day}: lives {@code days} family days now (meals, groceries, needs, a planned baby). */
    public static void passDaysForTest(MinecraftServer server, Household household, int days) {
        household.lastProcessedDay = today(server) - days;
        if (household.babyDueDay >= 0) {
            household.babyDueDay -= days;
        }
        for (Household.Member member : household.members.values()) {
            if (member.role == FamilyRole.CHILD) {
                member.birthDay -= days;
            }
        }
        processDays(server);
    }

    /** One family day: groceries, meals, needs and their effect on the mood. */
    public static void simulateDay(MinecraftServer server, Household household, @Nullable ServerPlayer owner, long day) {
        int need = 0;
        for (Household.Member member : household.members.values()) {
            need += portion(member, day);
        }
        if (owner != null && household.autoGroceries && hasAdult(server, household) && household.pantry < need && need > 0) {
            buyGroceries(owner, household, true);
        }
        int funDecay = LCGameplayConfig.FAMILY.funDecay.get();
        int attentionDecay = LCGameplayConfig.FAMILY.attentionDecay.get();
        int hungerLoss = LCGameplayConfig.FAMILY.hungerLoss.get();
        for (Household.Member member : household.members.values()) {
            int portion = portion(member, day);
            if (household.pantry >= portion) {
                household.pantry -= portion;
                member.setNeed(FamilyNeed.FOOD, FamilyNeed.MAX);
            } else {
                household.pantry = 0;
                member.addNeed(FamilyNeed.FOOD, -hungerLoss);
            }
            member.addNeed(FamilyNeed.FUN, member.role == FamilyRole.SPOUSE ? -funDecay / 2 : -funDecay);
            member.addNeed(FamilyNeed.ATTENTION, -attentionDecay);
            CitizenRecord record = CitizenManager.get(server, member.id).orElse(null);
            if (record != null) {
                int average = member.average();
                if (average < FamilyNeed.LOW) {
                    record.adjustMood(-6);
                } else if (average >= 70) {
                    record.adjustMood(3);
                }
            }
        }
    }

    private static boolean hasAdult(MinecraftServer server, Household household) {
        long today = today(server);
        for (Household.Member member : household.members.values()) {
            if (member.role == FamilyRole.SPOUSE || ageOf(member, today) >= ADULT_AGE) {
                return true;
            }
        }
        return false;
    }

    /**
     * Buys {@code family.groceryDays} days of food (up to the pantry size) from the owner's checking account. Returns
     * the food points bought (0 if nothing was needed or the account could not pay).
     */
    public static int buyGroceries(ServerPlayer owner, Household household, boolean automatic) {
        int daily = dailyFood(owner.server, household);
        int room = LCGameplayConfig.FAMILY.maxPantry.get() - household.pantry;
        int points = Math.min(room, Math.max(1, daily) * LCGameplayConfig.FAMILY.groceryDays.get());
        if (points <= 0) {
            return 0;
        }
        long cost = points * LCGameplayConfig.FAMILY.groceryPrice.get();
        if (cost > 0 && !BankService.charge(owner, cost, TransactionType.GROCERIES, "")) {
            owner.sendSystemMessage(Component.translatable(LCLang.FAMILY_GROCERIES_FAILED, Money.text(cost, owner))
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        household.pantry += points;
        household.lastGroceryDay = today(owner.server);
        owner.sendSystemMessage(Component.translatable(automatic ? LCLang.FAMILY_GROCERIES_AUTO : LCLang.FAMILY_GROCERIES_BOUGHT,
                points, Money.text(cost, owner)).withStyle(ChatFormatting.GRAY));
        return points;
    }

    /** Puts the food in the player's main hand into the pantry (its hunger points per item). */
    public static int stockPantry(ServerPlayer player) {
        Household household = household(player);
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        net.minecraft.world.food.FoodProperties food = stack.getFoodProperties(player);
        if (stack.isEmpty() || food == null || food.nutrition() <= 0) {
            return -1;
        }
        int room = LCGameplayConfig.FAMILY.maxPantry.get() - household.pantry;
        int items = Math.min(stack.getCount(), room / food.nutrition());
        if (items <= 0) {
            return 0;
        }
        stack.shrink(items);
        household.pantry += items * food.nutrition();
        return items * food.nutrition();
    }

    /** A chat line about needs that are low, after the family day was worked off. */
    private static void reportNeeds(MinecraftServer server, Household household, ServerPlayer owner) {
        for (Household.Member member : household.members.values()) {
            FamilyNeed lowest = member.lowest();
            if (member.need(lowest) < FamilyNeed.LOW) {
                CitizenManager.get(server, member.id).ifPresent(record -> owner.sendSystemMessage(Component.translatable(
                        LCLang.FAMILY_NEED_ALERT, displayName(server, record, owner.getUUID()), lowest.component())
                        .withStyle(ChatFormatting.YELLOW)));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ interactions

    /** The first chat of the day with a family member gives attention. Returns whether the citizen is family. */
    public static boolean onTalk(ServerPlayer player, CitizenRecord record) {
        Household.Member member = memberOf(player, record);
        if (member == null) {
            return false;
        }
        long today = today(player.server);
        if (member.lastTalkDay != today) {
            member.lastTalkDay = today;
            member.addNeed(FamilyNeed.ATTENTION, LCGameplayConfig.FAMILY.talkAttention.get());
        }
        return true;
    }

    /** A gift, a flirt or a walk with a family member is fun for them. */
    public static void onSocial(ServerPlayer player, CitizenRecord record, int fun) {
        Household.Member member = memberOf(player, record);
        if (member != null) {
            member.addNeed(FamilyNeed.FUN, fun);
            member.addNeed(FamilyNeed.ATTENTION, fun / 2);
        }
    }

    public enum Answer {
        DONE,
        ALREADY,
        NO_FOOD,
        NOT_POSSIBLE
    }

    /** A home-cooked meal shared with an adult family member: fills the player and uses pantry food. */
    public static Answer shareMeal(ServerPlayer player, CitizenRecord record) {
        Household.Member member = memberOf(player, record);
        if (member == null) {
            return Answer.NOT_POSSIBLE;
        }
        Household household = household(player);
        long today = today(player.server);
        if (member.lastMealDay == today) {
            return Answer.ALREADY;
        }
        int cost = LCGameplayConfig.FAMILY.mealCost.get();
        if (household.pantry < cost) {
            return Answer.NO_FOOD;
        }
        household.pantry -= cost;
        member.lastMealDay = today;
        member.addNeed(FamilyNeed.ATTENTION, 10);
        member.addNeed(FamilyNeed.FOOD, 20);
        player.getFoodData().eat(8, 0.8F);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.7F, 1.0F);
        record.adjustMood(3);
        return Answer.DONE;
    }

    /** Playing with a child, once a day. */
    public static Answer play(ServerPlayer player, CitizenEntity citizen, CitizenRecord record) {
        Household.Member member = memberOf(player, record);
        if (member == null || member.role != FamilyRole.CHILD) {
            return Answer.NOT_POSSIBLE;
        }
        long today = today(player.server);
        if (member.lastPlayDay == today) {
            return Answer.ALREADY;
        }
        member.lastPlayDay = today;
        member.addNeed(FamilyNeed.FUN, LCGameplayConfig.FAMILY.playFun.get());
        member.addNeed(FamilyNeed.ATTENTION, 5);
        record.adjustMood(5);
        player.serverLevel().sendParticles(ParticleTypes.NOTE, citizen.getX(), citizen.getEyeY() + 0.5D, citizen.getZ(), 4, 0.4D, 0.2D, 0.4D, 0.5D);
        citizen.getJumpControl().jump();
        return Answer.DONE;
    }

    /** Helping a schoolchild with homework, once a day. */
    public static Answer homework(ServerPlayer player, CitizenRecord record) {
        Household.Member member = memberOf(player, record);
        if (member == null || member.role != FamilyRole.CHILD || !record.attendsSchool()) {
            return Answer.NOT_POSSIBLE;
        }
        long today = today(player.server);
        if (member.lastHomeworkDay == today) {
            return Answer.ALREADY;
        }
        member.lastHomeworkDay = today;
        member.addNeed(FamilyNeed.ATTENTION, LCGameplayConfig.FAMILY.homeworkAttention.get());
        member.addNeed(FamilyNeed.FUN, 5);
        record.adjustMood(3);
        return Answer.DONE;
    }

    /** The lowest need of a family member if it is low enough to mention, else {@code null}. */
    @Nullable
    public static FamilyNeed pressingNeed(ServerPlayer player, CitizenRecord record) {
        Household.Member member = memberOf(player, record);
        if (member == null) {
            return null;
        }
        FamilyNeed lowest = member.lowest();
        return member.need(lowest) < FamilyNeed.LOW ? lowest : null;
    }

    // ------------------------------------------------------------------------------------------------ friends

    /** Invites an online player to come over: the family will know them, and they may enter the home for a while. */
    @Nullable
    public static Component inviteVisitor(ServerPlayer host, String name) {
        ServerPlayer guest = host.server.getPlayerList().getPlayerByName(name);
        if (guest == null || guest == host) {
            return Component.translatable(LCLang.FAMILY_ERROR_PLAYER, name);
        }
        Household household = household(host);
        PropertyInfo info = homeInfo(host.server, household);
        if (info == null) {
            return Component.translatable(LCLang.FAMILY_ERROR_NO_HOME);
        }
        long until = today(host.server) + LCGameplayConfig.FAMILY.visitDays.get();
        household.friends.put(guest.getUUID(), guest.getGameProfile().getName());
        household.visitors.put(guest.getUUID(), until);
        guest.sendSystemMessage(Component.translatable(LCLang.FAMILY_VISIT_INVITED, host.getDisplayName(),
                info.labelWithCity(dev.livingcities.citizen.name.CitizenNames.languageOf(guest))).withStyle(ChatFormatting.AQUA));
        dev.livingcities.network.LCNetwork.sendToPlayer(guest, new dev.livingcities.network.s2c.WaypointPayload(info.entrance(),
                Component.translatable(LCLang.FAMILY_VISIT_WAYPOINT, host.getDisplayName()),
                LCGameplayConfig.SOCIAL.waypointTicks.get() * 4));
        return null;
    }

    /** Makes a player known to the family (wedding guests, visitors). */
    public static void addFriend(MinecraftServer server, UUID owner, UUID friend, String name) {
        Household household = existing(server, owner);
        if (household != null && !owner.equals(friend)) {
            household.friends.put(friend, name);
        }
    }

    public static void forgetFriend(ServerPlayer host, UUID friend) {
        Household household = household(host);
        household.friends.remove(friend);
        household.visitors.remove(friend);
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    /** A citizen was deleted: it leaves its family. */
    public static void onCitizenRemoved(MinecraftServer server, CitizenId citizen) {
        Household household = householdOf(server, citizen);
        if (household == null) {
            return;
        }
        household.members.remove(citizen);
        if (citizen.equals(household.spouse)) {
            household.spouse = null;
            household.babyDueDay = -1L;
        }
        if (citizen.equals(household.fiance)) {
            household.fiance = null;
        }
        WeddingCeremony.onCitizenRemoved(server, citizen);
    }

    /** The family home was given up: the family stays together and waits for a new home. */
    public static void onVacate(MinecraftServer server, PropertyRecord record) {
        for (Household household : data(server).all()) {
            if (record.id().equals(household.home)) {
                household.home = null;
                household.visitors.clear();
                List<PropertyInfo> homes = new ArrayList<>(homesOf(server, household.owner));
                homes.removeIf(info -> info.id().equals(record.id()));
                if (!homes.isEmpty()) {
                    household.home = homes.get(0).id();
                    for (Household.Member member : household.members()) {
                        CitizenManager.get(server, member.id).ifPresent(citizen -> citizen.setHome(null));
                    }
                    moveIn(server, household);
                } else if (!household.members.isEmpty()) {
                    PropertyService.notifyPlayer(server, household.owner,
                            Component.translatable(LCLang.FAMILY_HOME_LOST).withStyle(ChatFormatting.YELLOW));
                }
            }
        }
    }

    /** A player sampled their skin colours (family screen): used for the look of babies. */
    public static void setPlayerLook(ServerPlayer player, int skinRgb, int hairRgb) {
        if (skinRgb < 0 && hairRgb < 0) {
            return;
        }
        Household household = household(player);
        if (skinRgb >= 0) {
            household.playerSkin = FamilyGenetics.nearestSkin(skinRgb & 0xFFFFFF);
        }
        if (hairRgb >= 0) {
            household.playerHair = FamilyGenetics.nearestHair(hairRgb & 0xFFFFFF);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Household household = existing(player.server, player.getUUID());
            if (household != null) {
                household.ownerName = player.getGameProfile().getName();
            }
            for (Household other : data(player.server).all()) {
                if (other.friends.containsKey(player.getUUID())) {
                    other.friends.put(player.getUUID(), player.getGameProfile().getName());
                }
            }
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WeddingCeremony.onLogout(player);
            FamilyMenu.onLogout(player);
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        WeddingCeremony.onServerStopping(event.getServer());
        FamilyPopulation.onServerStopping(event.getServer());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        WeddingCeremony.clear();
        FamilyMenu.clear();
        FamilyPopulation.clear();
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** The citizen's name in the language of the given player (English when offline). */
    public static Component displayName(MinecraftServer server, CitizenRecord record, UUID reader) {
        ServerPlayer player = server.getPlayerList().getPlayer(reader);
        if (player != null) {
            return DialogueService.nameOf(server, record, player);
        }
        return Component.literal(record.displayName(server.registryAccess(), "en_us"));
    }
}
