package dev.livingcities.city;

import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenSchedule;
import dev.livingcities.citizen.ai.ScheduleBlock;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.WorkSpot;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Brings the residents of generated cities to life near players. Every resident slot of a city (a bed in a home,
 * maybe a job) gets a citizen record the first time a player comes close; the citizen entity exists only while a
 * player is within the spawn radius and is not saved with the chunk. Citizens who died leave their home empty for
 * the configured number of days, then a new resident moves in.
 * <p>
 * A citizen appears where its routine says it is: at its post during working hours (behind the counter, next to the
 * office chair), at home at night and in the morning and evening, otherwise where it was last seen. Workers on duty
 * near a player are brought in first, so the shops and offices around the player are staffed.
 */
public final class CityPopulation {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int INTERVAL = 20;
    private static final int SPAWNS_PER_RUN = 6;

    private CityPopulation() {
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
        List<CityRecord> cities = CityRegistry.data(server).cities();
        if (cities.isEmpty()) {
            return;
        }
        int spawnRadius = LCGameplayConfig.CITIZENS.spawnRadius.get();
        int despawn = Math.max(spawnRadius + 16, LCGameplayConfig.CITIZENS.despawnDistance.get());
        for (CityRecord city : cities) {
            CityStaffing.update(server, city);
            List<ServerPlayer> near = new ArrayList<>();
            for (ServerPlayer player : players) {
                if (distanceOutside(city, player.getBlockX(), player.getBlockZ()) <= despawn) {
                    near.add(player);
                }
            }
            update(server, level, city, near, spawnRadius, despawn);
        }
    }

    private static int distanceOutside(CityRecord city, int x, int z) {
        int dx = Math.max(Math.max(city.bounds().minX() - x, x - city.bounds().maxX()), 0);
        int dz = Math.max(Math.max(city.bounds().minZ() - z, z - city.bounds().maxZ()), 0);
        return Math.max(dx, dz);
    }

    private record Candidate(Resident resident, BlockPos spawn, double distance) {
    }

    private static void update(MinecraftServer server, ServerLevel level, CityRecord city, List<ServerPlayer> players,
                               int spawnRadius, int despawn) {
        long day = GameCalendar.day(server);
        long dayTime = level.getDayTime();
        int replaceDays = LCGameplayConfig.CITY.residentReplacementDays.get();
        int maxLoaded = LCGameplayConfig.CITIZENS.maxLoadedPerCity.get();
        int loaded = 0;
        List<Candidate> candidates = new ArrayList<>();
        for (Resident resident : city.residents()) {
            CitizenRecord record = resident.citizen() != null
                    ? CitizenManager.get(server, resident.citizen()).orElse(null) : null;
            if (resident.citizen() != null && record == null) {
                city.vacate(resident, day);
            }
            if (record != null) {
                Optional<CitizenEntity> entity = CitizenManager.entity(server, record.id());
                if (entity.isPresent()) {
                    if (nearestDistance(players, entity.get().blockPosition()) > despawn) {
                        entity.get().discard();
                    } else {
                        loaded++;
                    }
                    continue;
                }
            } else if (resident.vacantSince() >= 0 && day - resident.vacantSince() < replaceDays) {
                continue;
            }
            if (players.isEmpty()) {
                continue;
            }
            BlockPos post = onDuty(server, level, city, resident, record, dayTime);
            BlockPos spawn = post != null ? post : spawnPoint(server, city, resident, record, dayTime);
            double distance = nearestDistance(players, spawn);
            if (distance <= spawnRadius && level.isPositionEntityTicking(spawn)) {
                // Workers on duty first: the shops and offices around the player should be staffed.
                candidates.add(new Candidate(resident, spawn, post != null ? distance * 0.5D : distance));
            }
        }
        if (candidates.isEmpty() || loaded >= maxLoaded) {
            return;
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distance));
        int budget = Math.min(SPAWNS_PER_RUN, maxLoaded - loaded);
        for (Candidate candidate : candidates) {
            if (budget <= 0) {
                break;
            }
            if (materialize(server, level, city, candidate.resident(), candidate.spawn())) {
                budget--;
            }
        }
    }

    /**
     * Where the resident works right now, if its routine has it at work (the record's own schedule, or the
     * planned hours of the job for a resident whose record does not exist yet); {@code null} otherwise.
     */
    @Nullable
    private static BlockPos onDuty(MinecraftServer server, ServerLevel level, CityRecord city, Resident resident,
                                   @Nullable CitizenRecord record, long dayTime) {
        BlockPos work;
        if (record != null) {
            GlobalPos workplace = record.workplace().orElse(null);
            if (workplace == null || workplace.dimension() != Level.OVERWORLD
                    || CitizenSchedule.at(record, dayTime, CitizenSchedule.roleOf(server, record)) != ScheduleBlock.WORK) {
                return null;
            }
            work = workplace.pos();
        } else {
            WorkSpot spot = resident.hasJob() ? CityStaffing.spot(city, resident.jobPlot(), resident.jobSpot()) : null;
            if (spot == null || !CitizenSchedule.plannedAtWork(spot.role(), dayTime)) {
                return null;
            }
            work = spot.pos();
        }
        return CitizenPlaces.workArrival(level, work);
    }

    /** Home in the night, morning and evening; otherwise where the citizen was last seen in the city. */
    private static BlockPos spawnPoint(MinecraftServer server, CityRecord city, Resident resident,
                                       @Nullable CitizenRecord record, long dayTime) {
        if (record == null) {
            return resident.spawn();
        }
        ScheduleBlock block = CitizenSchedule.at(record, dayTime, CitizenSchedule.roleOf(server, record));
        if (block == ScheduleBlock.SLEEP || block == ScheduleBlock.MORNING || block == ScheduleBlock.EVENING) {
            return resident.spawn();
        }
        return record.lastPos().dimension() == Level.OVERWORLD
                && city.contains(record.lastPos().pos().getX(), record.lastPos().pos().getZ())
                ? record.lastPos().pos() : resident.spawn();
    }

    private static double nearestDistance(List<ServerPlayer> players, BlockPos pos) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double dx = player.getX() - (pos.getX() + 0.5D);
            double dz = player.getZ() - (pos.getZ() + 0.5D);
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    /** Creates the resident's record if needed and spawns its entity. */
    private static boolean materialize(MinecraftServer server, ServerLevel level, CityRecord city, Resident resident, BlockPos spawn) {
        CitizenRecord record = resident.citizen() != null ? CitizenManager.get(server, resident.citizen()).orElse(null) : null;
        if (record == null) {
            record = createResident(server, level, city, resident);
        }
        CitizenEntity entity = LCEntities.CITIZEN.get().create(level);
        if (entity == null) {
            return false;
        }
        entity.assignRecord(record.id());
        entity.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
        return level.addFreshEntity(entity) && !entity.isRemoved();
    }

    private static CitizenRecord createResident(MinecraftServer server, ServerLevel level, CityRecord city, Resident resident) {
        RandomSource random = level.getRandom();
        CitizenRecord record = CitizenFactory.create(server, random, resident.age(), GlobalPos.of(Level.OVERWORLD, resident.spawn()));
        record.setCityResident(city.id(), resident.index());
        CitizenManager.register(server, record);
        CitizenManager.setHome(server, record, GlobalPos.of(Level.OVERWORLD, resident.bed()));
        WorkSpot spot = resident.hasJob() ? CityStaffing.spot(city, resident.jobPlot(), resident.jobSpot()) : null;
        if (spot != null) {
            CitizenManager.setWork(server, record, GlobalPos.of(Level.OVERWORLD, spot.pos()), spot.role().occupation());
        }
        city.assignCitizen(resident, record.id());
        LOGGER.debug("New resident {} in {}", record.id(), city.nameEn());
        return record;
    }
}
