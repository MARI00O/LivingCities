package dev.livingcities.furniture;

import com.mojang.logging.LogUtils;
import dev.livingcities.data.SchemaVersions;
import dev.livingcities.property.PropertyId;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Furniture data ({@code data/livingcities_furniture.dat} next to the overworld data): the furniture storage of every
 * home (pieces picked up in edit mode or delivered by the store, counted by block id) and store deliveries still on
 * their way. Server thread only.
 */
public final class FurnitureSavedData extends SavedData {
    public static final String NAME = "livingcities_furniture";
    public static final Factory<FurnitureSavedData> FACTORY = new Factory<>(FurnitureSavedData::new, FurnitureSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();

    /** A store order on its way to a home. */
    public record Delivery(PropertyId home, String item, int count, long due, UUID buyer) {
    }

    private final Map<PropertyId, Map<String, Integer>> storage = new LinkedHashMap<>();
    private final List<Delivery> deliveries = new ArrayList<>();

    public FurnitureSavedData() {
    }

    // ------------------------------------------------------------------------------------------------ storage

    /** Stored pieces of a home (block id → count), in insertion order; unmodifiable. */
    public Map<String, Integer> storage(PropertyId home) {
        Map<String, Integer> stored = storage.get(home);
        return stored == null ? Map.of() : Collections.unmodifiableMap(stored);
    }

    public int count(PropertyId home, String id) {
        return storage(home).getOrDefault(id, 0);
    }

    public void add(PropertyId home, String id, int count) {
        if (count <= 0) {
            return;
        }
        storage.computeIfAbsent(home, key -> new LinkedHashMap<>()).merge(id, count, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        setDirty();
    }

    /** Takes pieces out of storage; returns false (and changes nothing) if there are not enough. */
    public boolean take(PropertyId home, String id, int count) {
        Map<String, Integer> stored = storage.get(home);
        int have = stored == null ? 0 : stored.getOrDefault(id, 0);
        if (count <= 0 || have < count) {
            return false;
        }
        if (have == count) {
            stored.remove(id);
            if (stored.isEmpty()) {
                storage.remove(home);
            }
        } else {
            stored.put(id, have - count);
        }
        setDirty();
        return true;
    }

    /** Empties a home's storage and returns what was in it. */
    public Map<String, Integer> clear(PropertyId home) {
        Map<String, Integer> removed = storage.remove(home);
        if (removed != null) {
            setDirty();
        }
        return removed == null ? Map.of() : removed;
    }

    // ------------------------------------------------------------------------------------------------ deliveries

    public List<Delivery> deliveries() {
        return Collections.unmodifiableList(deliveries);
    }

    public void addDelivery(Delivery delivery) {
        deliveries.add(delivery);
        setDirty();
    }

    /** Removes and returns the deliveries due at the given game time. */
    public List<Delivery> takeDue(long gameTime) {
        List<Delivery> due = new ArrayList<>();
        deliveries.removeIf(delivery -> {
            if (delivery.due() <= gameTime) {
                due.add(delivery);
                return true;
            }
            return false;
        });
        if (!due.isEmpty()) {
            setDirty();
        }
        return due;
    }

    /** Removes and returns all pending deliveries to a home. */
    public List<Delivery> takeDeliveries(PropertyId home) {
        List<Delivery> removed = new ArrayList<>();
        deliveries.removeIf(delivery -> {
            if (delivery.home().equals(home)) {
                removed.add(delivery);
                return true;
            }
            return false;
        });
        if (!removed.isEmpty()) {
            setDirty();
        }
        return removed;
    }

    public List<Delivery> deliveriesTo(PropertyId home) {
        return deliveries.stream().filter(delivery -> delivery.home().equals(home)).toList();
    }

    // ------------------------------------------------------------------------------------------------ save

    private static FurnitureSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        FurnitureSavedData data = new FurnitureSavedData();
        int schema = tag.contains("schema") ? tag.getInt("schema") : 1;
        if (schema > SchemaVersions.FURNITURE) {
            LOGGER.warn("Furniture data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.FURNITURE);
        }
        ListTag homes = tag.getList("storage", Tag.TAG_COMPOUND);
        for (int i = 0; i < homes.size(); i++) {
            CompoundTag home = homes.getCompound(i);
            PropertyId id = PropertyId.parse(home.getString("home"));
            if (id == null) {
                LOGGER.error("Skipping furniture storage of unreadable home {}", home.getString("home"));
                continue;
            }
            CompoundTag items = home.getCompound("items");
            for (String key : items.getAllKeys()) {
                int count = items.getInt(key);
                if (count > 0) {
                    data.storage.computeIfAbsent(id, k -> new LinkedHashMap<>()).put(key, count);
                }
            }
        }
        ListTag list = tag.getList("deliveries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            PropertyId id = PropertyId.parse(entry.getString("home"));
            if (id == null || !entry.hasUUID("buyer")) {
                continue;
            }
            data.deliveries.add(new Delivery(id, entry.getString("item"), Math.max(1, entry.getInt("count")),
                    entry.getLong("due"), entry.getUUID("buyer")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", SchemaVersions.FURNITURE);
        ListTag homes = new ListTag();
        storage.forEach((id, items) -> {
            CompoundTag home = new CompoundTag();
            home.putString("home", id.toString());
            CompoundTag counts = new CompoundTag();
            items.forEach(counts::putInt);
            home.put("items", counts);
            homes.add(home);
        });
        tag.put("storage", homes);
        ListTag list = new ListTag();
        for (Delivery delivery : deliveries) {
            CompoundTag entry = new CompoundTag();
            entry.putString("home", delivery.home().toString());
            entry.putString("item", delivery.item());
            entry.putInt("count", delivery.count());
            entry.putLong("due", delivery.due());
            entry.putUUID("buyer", delivery.buyer());
            list.add(entry);
        }
        tag.put("deliveries", list);
        return tag;
    }
}
