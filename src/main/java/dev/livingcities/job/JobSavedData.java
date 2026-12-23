package dev.livingcities.job;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Job state of a world ({@code data/livingcities_jobs.dat}): every player's jobs, levels, strikes and experience.
 * Clocked-in shifts and team tasks are not saved; they end (and are paid) when the player leaves or the server stops.
 */
public final class JobSavedData extends SavedData {
    public static final String NAME = "livingcities_jobs";
    public static final Factory<JobSavedData> FACTORY = new Factory<>(JobSavedData::new, JobSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG_SCHEMA = "schema";
    private static final String TAG_PLAYERS = "players";

    private final Map<UUID, PlayerJobs> players = new HashMap<>();

    public JobSavedData() {
    }

    private static JobSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        JobSavedData data = new JobSavedData();
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        int schema = tag.contains(TAG_SCHEMA) ? tag.getInt(TAG_SCHEMA) : 1;
        if (schema > SchemaVersions.JOBS) {
            LOGGER.warn("Job data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.JOBS);
        }
        for (Tag entry : tag.getList(TAG_PLAYERS, Tag.TAG_COMPOUND)) {
            PlayerJobs.CODEC.parse(ops, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable job data: {}", error))
                    .ifPresent(p -> data.players.put(p.player, p));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        tag.putInt(TAG_SCHEMA, SchemaVersions.JOBS);
        ListTag list = new ListTag();
        for (PlayerJobs p : players.values()) {
            PlayerJobs.CODEC.encodeStart(ops, p)
                    .resultOrPartial(error -> LOGGER.error("Cannot save job data of {}: {}", p.player, error))
                    .ifPresent(list::add);
        }
        tag.put(TAG_PLAYERS, list);
        return tag;
    }

    /** The player's job state, created on first access. Call {@link #setDirty()} after changing it. */
    public PlayerJobs of(UUID player) {
        return players.computeIfAbsent(player, PlayerJobs::new);
    }

    /** The player's job state, or {@code null} if the player never had a job. */
    @org.jetbrains.annotations.Nullable
    public PlayerJobs find(UUID player) {
        return players.get(player);
    }

    public Collection<PlayerJobs> all() {
        return Collections.unmodifiableCollection(players.values());
    }
}
