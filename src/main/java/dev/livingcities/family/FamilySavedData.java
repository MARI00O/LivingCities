package dev.livingcities.family;

import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Player families of a world ({@code data/livingcities_family.dat}), one {@link Household} per player UUID, so every LAN
 * player can have their own family. The data is small and changes all the time (needs, pantry), so it is written with
 * every world save.
 */
public final class FamilySavedData extends SavedData {
    public static final String NAME = "livingcities_family";
    public static final Factory<FamilySavedData> FACTORY = new Factory<>(FamilySavedData::new, FamilySavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG_SCHEMA = "schema";
    private static final String TAG_HOUSEHOLDS = "households";

    private final Map<UUID, Household> households = new LinkedHashMap<>();

    public FamilySavedData() {
    }

    static FamilySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        FamilySavedData data = new FamilySavedData();
        int schema = tag.contains(TAG_SCHEMA) ? tag.getInt(TAG_SCHEMA) : 1;
        if (schema > SchemaVersions.FAMILY) {
            LOGGER.warn("Family data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.FAMILY);
        }
        for (Tag entry : tag.getList(TAG_HOUSEHOLDS, Tag.TAG_COMPOUND)) {
            try {
                Household household = Household.load((CompoundTag) entry);
                data.households.put(household.owner, household);
            } catch (RuntimeException e) {
                LOGGER.error("Skipping unreadable family entry", e);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TAG_SCHEMA, SchemaVersions.FAMILY);
        ListTag list = new ListTag();
        for (Household household : households.values()) {
            if (!household.isEmpty()) {
                list.add(household.save());
            }
        }
        tag.put(TAG_HOUSEHOLDS, list);
        return tag;
    }

    @Override
    public boolean isDirty() {
        return !households.isEmpty() || super.isDirty();
    }

    /** The player's household, created when missing. */
    public Household household(UUID owner, String ownerName) {
        Household household = households.computeIfAbsent(owner, id -> new Household(id, ownerName));
        if (!ownerName.isEmpty() && !ownerName.equals(household.ownerName)) {
            household.ownerName = ownerName;
        }
        return household;
    }

    @Nullable
    public Household existing(UUID owner) {
        return households.get(owner);
    }

    public Collection<Household> all() {
        return Collections.unmodifiableCollection(households.values());
    }

    /** The household a citizen belongs to as spouse, fiancé or child. */
    @Nullable
    public Household householdOf(CitizenId citizen) {
        for (Household household : households.values()) {
            if (household.members.containsKey(citizen) || citizen.equals(household.fiance)) {
                return household;
            }
        }
        return null;
    }

    void remove(UUID owner) {
        households.remove(owner);
        setDirty();
    }

    /** Test helper: a copy made by saving and loading again. */
    FamilySavedData roundTrip(HolderLookup.Provider registries) {
        return load(save(new CompoundTag(), registries), registries);
    }
}
