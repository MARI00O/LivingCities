package dev.livingcities.citizen;

import dev.livingcities.crime.CrimeService;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.quest.QuestService;
import dev.livingcities.social.SocialService;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Server-side access to citizens: records, loaded entities, the citizen cap and job/home assignment.
 * Call only on the server thread.
 */
public final class CitizenManager {
    private CitizenManager() {
    }

    public static CitizenSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CitizenSavedData.FACTORY, CitizenSavedData.NAME);
    }

    public static Optional<CitizenRecord> get(MinecraftServer server, CitizenId id) {
        return Optional.ofNullable(data(server).get(id));
    }

    public static Collection<CitizenRecord> all(MinecraftServer server) {
        return data(server).records();
    }

    public static int count(MinecraftServer server) {
        return data(server).size();
    }

    public static int cap() {
        return LCGameplayConfig.CITIZENS.maxCitizens.get();
    }

    /** Citizens that count towards the cap: everyone except city residents and temporary citizens (passers-by, on-call officers). */
    public static int cappedCount(MinecraftServer server) {
        int count = 0;
        for (CitizenRecord record : all(server)) {
            if (!record.isCityResident() && !record.temporary()) {
                count++;
            }
        }
        return count;
    }

    /** Whether another citizen may be created without exceeding the cap (city residents have their own limit). */
    public static boolean canCreate(MinecraftServer server) {
        return cappedCount(server) < cap();
    }

    public static void register(MinecraftServer server, CitizenRecord record) {
        data(server).put(record);
    }

    /** The loaded entity of a citizen, if its chunk is loaded. */
    public static Optional<CitizenEntity> entity(MinecraftServer server, CitizenId id) {
        return Optional.ofNullable(data(server).loadedEntity(id));
    }

    /** Deletes a citizen: removes the record and the entity if it is loaded. An unloaded entity removes itself on load. */
    public static boolean remove(MinecraftServer server, CitizenId id) {
        CitizenSavedData data = data(server);
        CitizenEntity entity = data.loadedEntity(id);
        CitizenRecord removed = data.remove(id);
        if (entity != null) {
            entity.discard();
        }
        if (removed != null) {
            onRemoved(server, removed);
        }
        return removed != null;
    }

    /** Removes only the record (the entity died). */
    public static void forget(MinecraftServer server, CitizenId id) {
        CitizenRecord removed = data(server).remove(id);
        if (removed != null) {
            onRemoved(server, removed);
        }
    }

    /** A citizen is gone for good: its quests fail, conversations end and players forget it. */
    private static void onRemoved(MinecraftServer server, CitizenRecord removed) {
        DialogueService.onCitizenRemoved(server, removed.id());
        QuestService.onCitizenRemoved(server, removed.id());
        CrimeService.onCitizenRemoved(server, removed.id());
        dev.livingcities.family.FamilyService.onCitizenRemoved(server, removed.id());
        if (!removed.temporary()) {
            SocialService.forgetCitizen(server, removed.id());
        }
    }

    public static void onEntityLoaded(MinecraftServer server, CitizenId id, CitizenEntity entity) {
        data(server).markLoaded(id, entity);
    }

    public static void onEntityUnloaded(MinecraftServer server, CitizenId id, CitizenEntity entity) {
        data(server).markUnloaded(id, entity);
    }

    /** Finds a citizen by the start of its id (see {@link CitizenId#shortId()}). Empty if none or ambiguous. */
    public static List<CitizenRecord> findByPrefix(MinecraftServer server, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<CitizenRecord> result = new ArrayList<>();
        for (CitizenRecord record : all(server)) {
            if (record.id().toString().startsWith(lower)) {
                result.add(record);
            }
        }
        return result;
    }

    /** The citizen who works at the given shop counter, if any. */
    public static Optional<CitizenRecord> shopkeeperOf(MinecraftServer server, GlobalPos counter) {
        for (CitizenRecord record : all(server)) {
            if (record.occupation() == Occupation.SHOPKEEPER && counter.equals(record.workplace().orElse(null))) {
                return Optional.of(record);
            }
        }
        return Optional.empty();
    }

    /** Whether the shopkeeper is currently standing at the counter during working hours. */
    public static boolean isOnDuty(MinecraftServer server, CitizenRecord shopkeeper, GlobalPos counter) {
        CitizenEntity entity = data(server).loadedEntity(shopkeeper.id());
        return entity != null && entity.level().dimension() == counter.dimension() && entity.isWorkingAt(counter.pos());
    }

    /** Assigns a home (any block; a bed lets the citizen sleep in it). */
    public static void setHome(MinecraftServer server, CitizenRecord record, @Nullable GlobalPos home) {
        record.setHome(home);
        replan(server, record);
    }

    /**
     * Assigns a workplace. A Shop Counter makes the citizen its shopkeeper; a previous shopkeeper of that counter
     * loses the job.
     */
    public static void setWork(MinecraftServer server, CitizenRecord record, @Nullable GlobalPos workplace, Occupation occupation) {
        if (workplace != null && occupation == Occupation.SHOPKEEPER) {
            for (CitizenRecord other : all(server)) {
                if (other != record && other.occupation() == Occupation.SHOPKEEPER && workplace.equals(other.workplace().orElse(null))) {
                    other.setWork(null, Occupation.UNEMPLOYED);
                    replan(server, other);
                }
            }
        }
        record.setWork(workplace, occupation);
        if (!record.temporary()) {
            record.setUniform(record.isPolice() ? CitizenAppearance.UNIFORM_POLICE : CitizenAppearance.UNIFORM_NONE);
        }
        CitizenEntity entity = data(server).loadedEntity(record.id());
        if (entity != null) {
            entity.refreshFromRecord();
        }
        replan(server, record);
    }

    private static void replan(MinecraftServer server, CitizenRecord record) {
        CitizenEntity entity = data(server).loadedEntity(record.id());
        if (entity != null) {
            entity.replanRoutine();
        }
    }
}
