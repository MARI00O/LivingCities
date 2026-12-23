package dev.livingcities.citizen;

import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * All citizen records of a world ({@code data/livingcities_citizens.dat} next to the overworld data).
 * Also tracks, in memory only, which citizen entities are currently loaded.
 */
public final class CitizenSavedData extends SavedData {
    public static final String NAME = "livingcities_citizens";
    public static final Factory<CitizenSavedData> FACTORY = new Factory<>(CitizenSavedData::new, CitizenSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG_SCHEMA = "schema";
    private static final String TAG_CITIZENS = "citizens";

    private final Map<CitizenId, CitizenRecord> records = new LinkedHashMap<>();
    /** Loaded entities by citizen id. Not saved. */
    private final Map<CitizenId, CitizenEntity> loaded = new HashMap<>();

    public CitizenSavedData() {
    }

    private static CitizenSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CitizenSavedData data = new CitizenSavedData();
        int schema = tag.contains(TAG_SCHEMA) ? tag.getInt(TAG_SCHEMA) : 1;
        if (schema > SchemaVersions.CITIZENS) {
            LOGGER.warn("Citizen data uses schema {} from a newer LivingCities version (this version knows {}); "
                    + "unknown fields are ignored", schema, SchemaVersions.CITIZENS);
        }
        ListTag list = tag.getList(TAG_CITIZENS, Tag.TAG_COMPOUND);
        for (Tag entry : list) {
            CitizenRecord.CODEC.parse(NbtOps.INSTANCE, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable citizen record: {}", error))
                    .ifPresent(data::put);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TAG_SCHEMA, SchemaVersions.CITIZENS);
        ListTag list = new ListTag();
        for (CitizenRecord record : records.values()) {
            CitizenRecord.CODEC.encodeStart(NbtOps.INSTANCE, record)
                    .resultOrPartial(error -> LOGGER.error("Cannot save citizen {}: {}", record.id(), error))
                    .ifPresent(list::add);
        }
        tag.put(TAG_CITIZENS, list);
        return tag;
    }

    void put(CitizenRecord record) {
        record.attach(this);
        records.put(record.id(), record);
        setDirty();
    }

    @Nullable
    CitizenRecord remove(CitizenId id) {
        CitizenRecord removed = records.remove(id);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    @Nullable
    public CitizenRecord get(CitizenId id) {
        return records.get(id);
    }

    public Collection<CitizenRecord> records() {
        return Collections.unmodifiableCollection(records.values());
    }

    public int size() {
        return records.size();
    }

    @Nullable
    public CitizenEntity loadedEntity(CitizenId id) {
        CitizenEntity entity = loaded.get(id);
        return entity == null || entity.isRemoved() ? null : entity;
    }

    public boolean isLoaded(CitizenId id) {
        return loadedEntity(id) != null;
    }

    public int loadedCount() {
        return (int) loaded.values().stream().filter(entity -> !entity.isRemoved()).count();
    }

    void markLoaded(CitizenId id, CitizenEntity entity) {
        CitizenEntity previous = loaded.put(id, entity);
        if (previous != null && previous != entity && !previous.isRemoved()) {
            // Two entities for one citizen (e.g. a copied chunk): the newest one wins.
            LOGGER.debug("Duplicate citizen entity for {}; discarding the older one", id);
            previous.discard();
        }
    }

    void markUnloaded(CitizenId id, CitizenEntity entity) {
        loaded.remove(id, entity);
    }
}
