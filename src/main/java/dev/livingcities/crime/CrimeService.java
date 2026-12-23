package dev.livingcities.crime;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.CrimeStatusPayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.quest.QuestService;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.registry.LCTags;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialSavedData;
import dev.livingcities.social.SocialService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Crimes, witnesses, police and fines. A crime only counts when at least one citizen sees it; witnesses get angry
 * or frightened, the player loses reputation in the city, a fine is added and the nearest police officer (or a
 * temporary on-call officer) chases the player. An officer who catches the player collects the fine from the bank
 * account (any shortfall becomes loan debt). Call only on the server thread.
 */
public final class CrimeService {
    private static final int TICK_INTERVAL = 10;
    private static final int PATROL_INTERVAL = 40;
    private static final int RELEASE_DELAY = 100;
    private static final int RELEASE_TIMEOUT = 1_200;
    private static final double OBSERVE_DISTANCE = 24.0D;

    private static final Map<UUID, Chase> CHASES = new HashMap<>();
    /** Temporary officers → game time their chase ended ({@link Long#MAX_VALUE} while on a chase). */
    private static final Map<CitizenId, Long> ON_CALL = new HashMap<>();
    private static final Map<UUID, EnumMap<CrimeType, Long>> LAST_CRIME = new HashMap<>();

    private static final class Chase {
        final CitizenId officer;
        long started;

        Chase(CitizenId officer, long started) {
            this.officer = officer;
            this.started = started;
        }
    }

    private CrimeService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(CrimeService::onBlockBreak);
    }

    // ------------------------------------------------------------------------------------------------ fines

    public static long fine(MinecraftServer server, UUID player) {
        return SocialService.data(server).fine(player);
    }

    public static void setFine(ServerPlayer player, long amount) {
        SocialService.data(player.server).setFine(player.getUUID(), Math.max(0L, amount));
        syncStatus(player);
        QuestService.markDirty(player.server, player.getUUID());
    }

    /** Pays the whole fine to an officer; returns the amount paid. */
    public static long payFine(ServerPlayer player, CitizenEntity officer) {
        long fine = fine(player.server, player.getUUID());
        if (fine > 0) {
            BankService.chargeFine(player, fine);
            SocialService.data(player.server).setFine(player.getUUID(), 0L);
            LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.CRIME_FINE_PAID),
                    Component.translatable(LCLang.CRIME_FINE_PAID_BODY, Money.text(fine, player))));
        }
        endChase(player.server, player.getUUID(), false);
        syncStatus(player);
        QuestService.markDirty(player.server, player.getUUID());
        return fine;
    }

    /** The officer caught the player (or the player gave up): the fine is collected. */
    public static void arrest(ServerPlayer player, CitizenEntity officer) {
        CitizenRecord record = officer.record();
        long paid = payFine(player, officer);
        if (record != null) {
            Component name = DialogueService.nameOf(officer, record, player);
            DialogueService.chat(player, name, DialogueService.line(DialogueContext.POLICE_PAID, player, officer, record, name,
                    Money.text(paid, player)));
        }
    }

    // ------------------------------------------------------------------------------------------------ crimes

    public static void onCitizenHurt(ServerPlayer attacker, CitizenEntity victim) {
        report(attacker, CrimeType.ASSAULT, victim.position(), victim);
    }

    public static void onCitizenKilled(ServerPlayer killer, CitizenEntity victim) {
        report(killer, CrimeType.MURDER, victim.position(), victim);
    }

    /** Something was taken from a shop counter; {@code keeper} is the shopkeeper on duty, if any. */
    public static boolean onTheft(ServerPlayer thief, BlockPos counter, @Nullable CitizenEntity keeper) {
        return report(thief, CrimeType.THEFT, Vec3.atCenterOf(counter), keeper);
    }

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (event.getState().is(LCTags.Blocks.CITY_BLOCKS) || isCitizenProperty(level, pos)) {
            report(player, CrimeType.VANDALISM, Vec3.atCenterOf(pos), null);
        }
    }

    private static boolean isCitizenProperty(ServerLevel level, BlockPos pos) {
        GlobalPos here = GlobalPos.of(level.dimension(), pos);
        for (CitizenRecord record : CitizenManager.all(level.getServer())) {
            if (here.equals(record.home().orElse(null)) || here.equals(record.workplace().orElse(null))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reports a crime at {@code center}. Nothing happens unless a citizen sees it ({@code victim} always does).
     *
     * @return whether anyone witnessed it
     */
    public static boolean report(ServerPlayer player, CrimeType type, Vec3 center, @Nullable CitizenEntity victim) {
        if (!LCGameplayConfig.CRIME.enabled.get() || player.isSpectator()
                || LCGameplayConfig.CRIME.ignoreCreative.get() && player.isCreative()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        EnumMap<CrimeType, Long> last = LAST_CRIME.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(CrimeType.class));
        Long previous = last.get(type);
        if (previous != null && now - previous < type.cooldownTicks()) {
            return false;
        }
        double radius = LCGameplayConfig.CRIME.witnessRadius.get();
        List<CitizenEntity> witnesses = new ArrayList<>();
        for (CitizenEntity citizen : level.getEntitiesOfClass(CitizenEntity.class, new AABB(center, center).inflate(radius, radius / 2.0D, radius))) {
            if (citizen.record() == null || citizen.isSleeping() || citizen.distanceToSqr(center) > radius * radius) {
                continue;
            }
            if (citizen == victim || citizen.hasLineOfSight(player)) {
                witnesses.add(citizen);
            }
        }
        if (victim != null && victim.record() != null && !witnesses.contains(victim)) {
            witnesses.add(victim);
        }
        if (witnesses.isEmpty()) {
            return false;
        }
        last.put(type, now);
        MinecraftServer server = level.getServer();
        SocialService.addReputation(server, player.getUUID(), CityLookup.cityAt(level, BlockPos.containing(center)), -type.reputation());
        SocialSavedData social = SocialService.data(server);
        long fine = Math.min(LCGameplayConfig.CRIME.maxFine.get(), social.fine(player.getUUID()) + type.fine());
        social.setFine(player.getUUID(), fine);

        CitizenEntity speaker = null;
        boolean speakerAfraid = false;
        for (CitizenEntity witness : witnesses) {
            CitizenRecord record = witness.record();
            if (record == null) {
                continue;
            }
            RelationshipData data = SocialService.relationship(player, record);
            data.addFriendship(witness == victim ? LCGameplayConfig.CRIME.victimFriendship.get() : LCGameplayConfig.CRIME.witnessFriendship.get());
            record.adjustMood(-8);
            if (player.getUUID().equals(witness.talkingWith().orElse(null))) {
                DialogueService.end(server, player.getUUID(), true, false);
            }
            if (record.isPolice()) {
                continue;
            }
            boolean timid = record.ageGroup() != AgeGroup.ADULT || record.has(PersonalityTrait.SHY) || type == CrimeType.MURDER;
            if (timid) {
                data.makeAfraid(now + LCGameplayConfig.CRIME.fearTicks.get());
                witness.fleeFrom(player.getUUID(), Math.min(LCGameplayConfig.CRIME.fearTicks.get(), 600));
            } else {
                data.makeAngry(now + LCGameplayConfig.CRIME.angerTicks.get());
            }
            if (witness.isAlive() && (speaker == null || witness == victim)) {
                speaker = witness;
                speakerAfraid = timid;
            }
        }
        if (speaker != null && speaker.record() != null) {
            CitizenRecord record = speaker.record();
            Component name = DialogueService.nameOf(speaker, record, player);
            DialogueService.chat(player, name, DialogueService.line(speakerAfraid ? DialogueContext.AFRAID : DialogueContext.ANGRY,
                    player, speaker, record, name));
        }
        LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.CRIME_TOAST),
                Component.translatable(LCLang.CRIME_TOAST_BODY, type.component(), Money.text(type.fine(), player), type.reputation())));
        dispatch(player, level, center);
        syncStatus(player);
        QuestService.markDirty(server, player.getUUID());
        return true;
    }

    // ------------------------------------------------------------------------------------------------ police

    private static void dispatch(ServerPlayer player, ServerLevel level, Vec3 center) {
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        Chase existing = CHASES.get(player.getUUID());
        if (existing != null && CitizenManager.entity(server, existing.officer).isPresent()) {
            existing.started = now;
            return;
        }
        CitizenEntity officer = null;
        double best = Mth.square(LCGameplayConfig.CRIME.policeSearchRadius.get());
        for (CitizenRecord record : CitizenManager.all(server)) {
            if (!record.isPolice()) {
                continue;
            }
            CitizenEntity entity = CitizenManager.entity(server, record.id()).orElse(null);
            if (entity == null || entity.level() != level || !entity.isAlive() || entity.chaseTarget() != null) {
                continue;
            }
            double distance = entity.distanceToSqr(center);
            if (distance < best) {
                best = distance;
                officer = entity;
            }
        }
        if (officer == null) {
            officer = spawnOnCall(player, level);
        }
        if (officer == null) {
            return;
        }
        startChase(player, officer, now);
        player.displayClientMessage(Component.translatable(LCLang.CRIME_POLICE_CALLED).withStyle(ChatFormatting.RED), true);
    }

    private static void startChase(ServerPlayer player, CitizenEntity officer, long now) {
        CitizenId id = officer.citizenId();
        if (id == null) {
            return;
        }
        UUID talking = officer.talkingWith().orElse(null);
        if (talking != null) {
            DialogueService.end(player.server, talking, true, false);
        }
        officer.setFollowing(null, 0L);
        officer.setChaseTarget(player.getUUID());
        CHASES.put(player.getUUID(), new Chase(id, now));
        if (ON_CALL.containsKey(id)) {
            ON_CALL.put(id, Long.MAX_VALUE);
        }
    }

    @Nullable
    private static CitizenEntity spawnOnCall(ServerPlayer player, ServerLevel level) {
        int max = LCGameplayConfig.CRIME.maxOnCallOfficers.get();
        if (max <= 0) {
            return null;
        }
        long busy = ON_CALL.values().stream().filter(value -> value == Long.MAX_VALUE).count();
        if (busy >= max) {
            return null;
        }
        // Reuse an idle on-call officer that is still around.
        for (Map.Entry<CitizenId, Long> entry : ON_CALL.entrySet()) {
            if (entry.getValue() != Long.MAX_VALUE) {
                CitizenEntity idle = CitizenManager.entity(level.getServer(), entry.getKey()).orElse(null);
                if (idle != null && idle.level() == level && idle.distanceTo(player) < LCGameplayConfig.CRIME.policeSearchRadius.get()) {
                    return idle;
                }
            }
        }
        RandomSource random = level.getRandom();
        BlockPos spot = null;
        BlockPos base = player.blockPosition();
        for (int attempt = 0; attempt < 16 && spot == null; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = attempt < 10 ? 14 + random.nextInt(8) : 6 + random.nextInt(4);
            spot = CitizenPlaces.groundNear(level, base.getX() + Mth.floor(Math.cos(angle) * distance),
                    base.getZ() + Mth.floor(Math.sin(angle) * distance), base.getY());
        }
        if (spot == null) {
            return null;
        }
        MinecraftServer server = level.getServer();
        CitizenRecord record = CitizenFactory.createOnCallOfficer(server, random, GlobalPos.of(level.dimension(), spot));
        CitizenManager.register(server, record);
        CitizenEntity officer = LCEntities.CITIZEN.get().create(level);
        if (officer == null) {
            CitizenManager.remove(server, record.id());
            return null;
        }
        officer.assignRecord(record.id());
        officer.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        if (!level.addFreshEntity(officer)) {
            CitizenManager.remove(server, record.id());
            return null;
        }
        ON_CALL.put(record.id(), Long.MAX_VALUE);
        return officer;
    }

    /** Ends a chase; {@code escaped} tells the player they got away (the fine stays). */
    public static void endChase(MinecraftServer server, UUID playerId, boolean escaped) {
        Chase chase = CHASES.remove(playerId);
        if (chase == null) {
            return;
        }
        CitizenManager.entity(server, chase.officer).ifPresent(officer -> {
            if (playerId.equals(officer.chaseTarget())) {
                officer.setChaseTarget(null);
            }
        });
        if (ON_CALL.containsKey(chase.officer)) {
            ON_CALL.put(chase.officer, server.overworld().getGameTime());
        }
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            if (escaped) {
                player.displayClientMessage(Component.translatable(LCLang.CRIME_ESCAPED).withStyle(ChatFormatting.YELLOW), true);
            }
            syncStatus(player);
        }
    }

    public static boolean isChased(UUID player) {
        return CHASES.containsKey(player);
    }

    public static void syncStatus(ServerPlayer player) {
        LCNetwork.sendToPlayer(player, new CrimeStatusPayload(CHASES.containsKey(player.getUUID()), fine(player.server, player.getUUID())));
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server) {
        int tick = server.getTickCount();
        if (tick % TICK_INTERVAL != 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        double escape = LCGameplayConfig.CRIME.escapeDistance.get();
        long timeout = LCGameplayConfig.CRIME.chaseTimeoutTicks.get();
        for (Map.Entry<UUID, Chase> entry : List.copyOf(CHASES.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            CitizenEntity officer = CitizenManager.entity(server, entry.getValue().officer).orElse(null);
            boolean lost = player == null || officer == null || !player.isAlive() || player.level() != officer.level()
                    || player.distanceTo(officer) > escape || now - entry.getValue().started > timeout
                    || !entry.getKey().equals(officer.chaseTarget());
            if (lost) {
                endChase(server, entry.getKey(), player != null && player.isAlive());
            }
        }
        if (tick % PATROL_INTERVAL == 0) {
            patrol(server, now);
            releaseOnCall(server, now);
        }
    }

    /** Patrolling officers recognize players with unpaid fines; stray temporary officers are adopted for cleanup. */
    private static void patrol(MinecraftServer server, long now) {
        double sight = LCGameplayConfig.CRIME.policeSightRadius.get();
        for (CitizenRecord record : CitizenManager.all(server)) {
            if (!record.isPolice()) {
                continue;
            }
            CitizenEntity officer = CitizenManager.entity(server, record.id()).orElse(null);
            if (officer == null) {
                continue;
            }
            if (record.temporary() && !ON_CALL.containsKey(record.id()) && officer.chaseTarget() == null) {
                ON_CALL.put(record.id(), now);
            }
            if (sight <= 0 || !LCGameplayConfig.CRIME.enabled.get() || officer.chaseTarget() != null
                    || officer.talkingWith().isPresent() || officer.isSleeping() || !(officer.level() instanceof ServerLevel level)) {
                continue;
            }
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || LCGameplayConfig.CRIME.ignoreCreative.get() && player.isCreative()
                        || CHASES.containsKey(player.getUUID()) || fine(server, player.getUUID()) <= 0
                        || officer.distanceTo(player) > sight || !officer.hasLineOfSight(player)) {
                    continue;
                }
                startChase(player, officer, now);
                player.displayClientMessage(Component.translatable(LCLang.CRIME_SPOTTED).withStyle(ChatFormatting.RED), true);
                syncStatus(player);
                break;
            }
        }
    }

    /** Temporary officers leave once out of sight after their chase (or after a while anyway). */
    private static void releaseOnCall(MinecraftServer server, long now) {
        Iterator<Map.Entry<CitizenId, Long>> iterator = ON_CALL.entrySet().iterator();
        List<CitizenId> remove = new ArrayList<>();
        while (iterator.hasNext()) {
            Map.Entry<CitizenId, Long> entry = iterator.next();
            long released = entry.getValue();
            if (released == Long.MAX_VALUE || now - released < RELEASE_DELAY) {
                continue;
            }
            CitizenEntity officer = CitizenManager.entity(server, entry.getKey()).orElse(null);
            if (officer == null || now - released > RELEASE_TIMEOUT
                    || officer.level() instanceof ServerLevel level && !CitizenPlaces.isObserved(level, officer.position(), OBSERVE_DISTANCE)) {
                iterator.remove();
                remove.add(entry.getKey());
            }
        }
        for (CitizenId id : remove) {
            CitizenManager.remove(server, id);
        }
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    public static void onCitizenRemoved(MinecraftServer server, CitizenId citizen) {
        ON_CALL.remove(citizen);
        for (Map.Entry<UUID, Chase> entry : List.copyOf(CHASES.entrySet())) {
            if (entry.getValue().officer.equals(citizen)) {
                endChase(server, entry.getKey(), false);
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        endChase(player.server, player.getUUID(), false);
        LAST_CRIME.remove(player.getUUID());
    }

    public static void onServerStopped() {
        CHASES.clear();
        ON_CALL.clear();
        LAST_CRIME.clear();
    }

    /** Clears the fine and stops any chase (command). */
    public static void clear(ServerPlayer player) {
        endChase(player.server, player.getUUID(), false);
        setFine(player, 0L);
    }
}
