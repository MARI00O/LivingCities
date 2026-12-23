package dev.livingcities.business;

import com.mojang.logging.LogUtils;
import dev.livingcities.data.SchemaVersions;
import dev.livingcities.property.PropertyId;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Business data ({@code data/livingcities_business.dat} next to the overworld data): every running business and the
 * money owed to players who were offline when it was paid (profit shares, wages, returned balances). Server thread only.
 */
public final class BusinessSavedData extends SavedData {
    public static final String NAME = "livingcities_business";
    public static final Factory<BusinessSavedData> FACTORY = new Factory<>(BusinessSavedData::new, BusinessSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Money waiting for a player's next login, with the number of payments it collects. */
    public static final class Pending {
        public long amount;
        public int payments;
    }

    private final Map<PropertyId, BusinessRecord> businesses = new LinkedHashMap<>();
    private final Map<UUID, Pending> pending = new LinkedHashMap<>();

    public BusinessSavedData() {
    }

    @Nullable
    public BusinessRecord get(PropertyId id) {
        return businesses.get(id);
    }

    public Collection<BusinessRecord> all() {
        return Collections.unmodifiableCollection(businesses.values());
    }

    void put(BusinessRecord record) {
        businesses.put(record.id(), record);
        setDirty();
    }

    @Nullable
    BusinessRecord remove(PropertyId id) {
        BusinessRecord removed = businesses.remove(id);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    /** Adds money for a player's next login. */
    void addPending(UUID player, long amount) {
        if (amount <= 0) {
            return;
        }
        Pending entry = pending.computeIfAbsent(player, key -> new Pending());
        entry.amount = Math.min(dev.livingcities.economy.Money.MAX_AMOUNT, entry.amount + amount);
        entry.payments++;
        setDirty();
    }

    @Nullable
    Pending takePending(UUID player) {
        Pending entry = pending.remove(player);
        if (entry != null) {
            setDirty();
        }
        return entry;
    }

    public long pendingAmount(UUID player) {
        Pending entry = pending.get(player);
        return entry == null ? 0L : entry.amount;
    }

    private static BusinessSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        BusinessSavedData data = new BusinessSavedData();
        int schema = tag.contains("schema") ? tag.getInt("schema") : 1;
        if (schema > SchemaVersions.BUSINESS) {
            LOGGER.warn("Business data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.BUSINESS);
        }
        ListTag list = tag.getList("businesses", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            BusinessRecord record = BusinessRecord.load(list.getCompound(i));
            if (record == null) {
                LOGGER.error("Skipping unreadable business entry {}", i);
                continue;
            }
            data.businesses.put(record.id(), record);
        }
        ListTag owed = tag.getList("pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < owed.size(); i++) {
            CompoundTag entry = owed.getCompound(i);
            if (entry.hasUUID("player")) {
                Pending value = new Pending();
                value.amount = Math.max(0L, entry.getLong("amount"));
                value.payments = entry.getInt("payments");
                data.pending.put(entry.getUUID("player"), value);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", SchemaVersions.BUSINESS);
        ListTag list = new ListTag();
        businesses.values().forEach(record -> list.add(record.save()));
        tag.put("businesses", list);
        ListTag owed = new ListTag();
        pending.forEach((player, value) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putLong("amount", value.amount);
            entry.putInt("payments", value.payments);
            owed.add(entry);
        });
        tag.put("pending", owed);
        return tag;
    }
}
