package dev.livingcities.family;

import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenSchedule;
import dev.livingcities.citizen.ai.ScheduleBlock;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEnv;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.registry.LCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Brings family members to life near players, like {@link dev.livingcities.city.CityPopulation} does for city residents:
 * an entity exists only while a player is within the spawn radius and is not saved with the chunk. A member appears at
 * school or work during those hours, otherwise at home. Members also greet the players around them: the owner when
 * they come home, friends of the family by name (with the host's name) and strangers who walk into the home.
 */
public final class FamilyPopulation {
    private static final int INTERVAL = 20;
    private static final double GREET_DISTANCE = 6.0D;
    private static final Map<String, Long> GREETED = new HashMap<>();

    private FamilyPopulation() {
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) {
                players.add(player);
            }
        }
        int spawnRadius = LCGameplayConfig.CITIZENS.spawnRadius.get();
        int despawn = Math.max(spawnRadius + 16, LCGameplayConfig.CITIZENS.despawnDistance.get());
        for (Household household : FamilyService.data(server).all()) {
            if (household.members.isEmpty()) {
                continue;
            }
            PropertyInfo home = FamilyService.homeInfo(server, household);
            for (Household.Member member : household.members()) {
                CitizenRecord record = CitizenManager.get(server, member.id()).orElse(null);
                if (record == null || record.isCityResident() || home == null) {
                    // Not moved in yet: the city still brings the spouse to life in the old home.
                    continue;
                }
                CitizenEntity entity = CitizenManager.entity(server, record.id()).orElse(null);
                if (entity != null) {
                    if (entity.level() == level && nearest(players, entity.blockPosition()) > despawn
                            && !WeddingCeremony.involves(record.id())) {
                        entity.discard();
                    } else if (entity.level() == level) {
                        greet(server, level, household, home, entity, record, players);
                    }
                    continue;
                }
                if (players.isEmpty()) {
                    continue;
                }
                BlockPos spawn = spawnPoint(server, level, household, member, record, home);
                if (spawn != null && nearest(players, spawn) <= spawnRadius && level.isPositionEntityTicking(spawn)) {
                    materialize(level, record, spawn);
                }
            }
        }
    }

    /** At school or work during those hours, otherwise at home next to the bed. */
    @Nullable
    private static BlockPos spawnPoint(MinecraftServer server, ServerLevel level, Household household, Household.Member member,
                                       CitizenRecord record, PropertyInfo home) {
        ScheduleBlock block = CitizenSchedule.at(record, level.getDayTime(), CitizenSchedule.roleOf(server, record));
        GlobalPos work = record.workplace().orElse(null);
        if (block == ScheduleBlock.WORK && work != null && work.dimension() == Level.OVERWORLD
                && (record.attendsSchool() || record.hasJob())) {
            BlockPos arrival = CitizenPlaces.workArrival(level, work.pos());
            if (arrival != null) {
                return arrival;
            }
        }
        GlobalPos bed = record.home().orElse(null);
        if (bed == null || bed.dimension() != Level.OVERWORLD || !level.isLoaded(bed.pos())) {
            return level.isLoaded(home.entrance()) ? home.entrance() : null;
        }
        if (level.getBlockState(bed.pos()).getBlock() instanceof BedBlock) {
            BlockPos near = CitizenPlaces.standableNear(level, bed.pos(), 2);
            return near != null ? near : bed.pos().above();
        }
        return CitizenPlaces.standSpot(level, bed.pos());
    }

    private static void materialize(ServerLevel level, CitizenRecord record, BlockPos spawn) {
        CitizenEntity entity = LCEntities.CITIZEN.get().create(level);
        if (entity == null) {
            return;
        }
        entity.assignRecord(record.id());
        entity.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(entity);
    }

    private static double nearest(List<ServerPlayer> players, BlockPos pos) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double dx = player.getX() - (pos.getX() + 0.5D);
            double dz = player.getZ() - (pos.getZ() + 0.5D);
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------ greetings

    private static void greet(MinecraftServer server, ServerLevel level, Household household, PropertyInfo home,
                              CitizenEntity entity, CitizenRecord record, List<ServerPlayer> players) {
        if (entity.isSleeping() || entity.talkingWith().isPresent() || WeddingCeremony.involves(record.id())) {
            return;
        }
        long now = level.getGameTime();
        long cooldown = LCGameplayConfig.FAMILY.greetCooldownTicks.get();
        boolean memberAtHome = home.area().isInside(entity.blockPosition());
        for (ServerPlayer player : players) {
            if (player.distanceToSqr(entity) > GREET_DISTANCE * GREET_DISTANCE || !entity.hasLineOfSight(player)) {
                continue;
            }
            UUID id = player.getUUID();
            boolean playerAtHome = home.area().isInside(player.blockPosition());
            DialogueContext context;
            Object[] extras = new Object[0];
            if (id.equals(household.owner)) {
                if (!playerAtHome || !memberAtHome) {
                    continue;
                }
                context = DialogueContext.FAMILY_WELCOME;
            } else if (household.friends.containsKey(id)) {
                context = DialogueContext.FAMILY_FRIEND;
                extras = new Object[]{household.ownerName};
            } else if (playerAtHome && memberAtHome) {
                context = DialogueContext.FAMILY_STRANGER;
            } else {
                continue;
            }
            String key = record.id() + "|" + id;
            Long last = GREETED.get(key);
            if (last != null && now - last < cooldown) {
                continue;
            }
            GREETED.put(key, now);
            Component name = DialogueService.nameOf(entity, record, player);
            DialogueService.chat(player, name, DialogueLibrary.say(context, DialogueEnv.of(player, entity, record), name, extras));
            entity.getLookControl().setLookAt(player, 30.0F, 30.0F);
        }
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    /** Family entities are not saved: remove them before the world is written. */
    public static void onServerStopping(MinecraftServer server) {
        for (Household household : FamilyService.data(server).all()) {
            for (Household.Member member : household.members()) {
                CitizenManager.get(server, member.id()).filter(record -> !record.isCityResident())
                        .flatMap(record -> CitizenManager.entity(server, record.id())).ifPresent(CitizenEntity::discard);
            }
        }
    }

    public static void clear() {
        GREETED.clear();
    }
}
