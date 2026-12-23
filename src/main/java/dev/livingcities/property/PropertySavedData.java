package dev.livingcities.property;

import com.mojang.logging.LogUtils;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Property held by players ({@code data/livingcities_property.dat} next to the overworld data): one
 * {@link PropertyRecord} per owned or rented property, plus belongings and notices waiting for players who were
 * offline when they were evicted. Server thread only.
 */
public final class PropertySavedData extends SavedData {
    public static final String NAME = "livingcities_property";
    public static final Factory<PropertySavedData> FACTORY = new Factory<>(PropertySavedData::new, PropertySavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<PropertyId, PropertyRecord> records = new LinkedHashMap<>();
    /** Items returned after an eviction or a sale, waiting for the player to log in. */
    private final Map<UUID, List<ItemStack>> returned = new HashMap<>();
    /** Chat notices for offline players. */
    private final Map<UUID, List<Component>> notices = new HashMap<>();

    public PropertySavedData() {
    }

    private static PropertySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PropertySavedData data = new PropertySavedData();
        int schema = tag.contains("schema") ? tag.getInt("schema") : 1;
        if (schema > SchemaVersions.PROPERTY) {
            LOGGER.warn("Property data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.PROPERTY);
        }
        ListTag list = tag.getList("records", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            PropertyRecord record = PropertyRecord.load(list.getCompound(i), registries);
            if (record != null) {
                record.mailbox.addListener(container -> data.setDirty());
                data.records.put(record.id(), record);
            } else {
                LOGGER.error("Skipping unreadable property entry {}", list.getCompound(i).getString("id"));
            }
        }
        ListTag returned = tag.getList("returned", Tag.TAG_COMPOUND);
        for (int i = 0; i < returned.size(); i++) {
            CompoundTag entry = returned.getCompound(i);
            if (!entry.hasUUID("player")) {
                continue;
            }
            List<ItemStack> items = new ArrayList<>();
            ListTag stacks = entry.getList("items", Tag.TAG_COMPOUND);
            for (int j = 0; j < stacks.size(); j++) {
                ItemStack.parse(registries, stacks.getCompound(j)).ifPresent(items::add);
            }
            if (!items.isEmpty()) {
                data.returned.put(entry.getUUID("player"), items);
            }
        }
        ListTag notices = tag.getList("notices", Tag.TAG_COMPOUND);
        for (int i = 0; i < notices.size(); i++) {
            CompoundTag entry = notices.getCompound(i);
            if (!entry.hasUUID("player")) {
                continue;
            }
            List<Component> lines = new ArrayList<>();
            ListTag texts = entry.getList("lines", Tag.TAG_STRING);
            for (int j = 0; j < texts.size(); j++) {
                Component line = Component.Serializer.fromJson(texts.getString(j), registries);
                if (line != null) {
                    lines.add(line);
                }
            }
            if (!lines.isEmpty()) {
                data.notices.put(entry.getUUID("player"), lines);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", SchemaVersions.PROPERTY);
        ListTag list = new ListTag();
        for (PropertyRecord record : records.values()) {
            list.add(record.save(registries));
        }
        tag.put("records", list);
        ListTag returnedList = new ListTag();
        returned.forEach((player, items) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            ListTag stacks = new ListTag();
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    stacks.add(stack.save(registries));
                }
            }
            entry.put("items", stacks);
            returnedList.add(entry);
        });
        tag.put("returned", returnedList);
        ListTag noticeList = new ListTag();
        notices.forEach((player, lines) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            ListTag texts = new ListTag();
            for (Component line : lines) {
                texts.add(StringTag.valueOf(Component.Serializer.toJson(line, registries)));
            }
            entry.put("lines", texts);
            noticeList.add(entry);
        });
        tag.put("notices", noticeList);
        return tag;
    }

    @Nullable
    public PropertyRecord get(PropertyId id) {
        return records.get(id);
    }

    public Collection<PropertyRecord> all() {
        return Collections.unmodifiableCollection(records.values());
    }

    /** Records a player owns, rents or shares as a roommate, in order of acquisition. */
    public List<PropertyRecord> of(UUID player) {
        List<PropertyRecord> list = new ArrayList<>();
        for (PropertyRecord record : records.values()) {
            if (record.isMember(player)) {
                list.add(record);
            }
        }
        return list;
    }

    PropertyRecord create(PropertyId id, UUID owner, String ownerName, Tenure tenure, long day) {
        PropertyRecord record = new PropertyRecord(id, owner, ownerName, tenure, day);
        record.mailbox.addListener(container -> setDirty());
        records.put(id, record);
        setDirty();
        return record;
    }

    void remove(PropertyId id) {
        if (records.remove(id) != null) {
            setDirty();
        }
    }

    void addReturned(UUID player, List<ItemStack> items) {
        if (items.isEmpty()) {
            return;
        }
        returned.computeIfAbsent(player, id -> new ArrayList<>()).addAll(items);
        setDirty();
    }

    List<ItemStack> takeReturned(UUID player) {
        List<ItemStack> items = returned.remove(player);
        if (items != null) {
            setDirty();
        }
        return items == null ? List.of() : items;
    }

    void addNotice(UUID player, Component line) {
        List<Component> lines = notices.computeIfAbsent(player, id -> new ArrayList<>());
        lines.add(line);
        while (lines.size() > 20) {
            lines.remove(0);
        }
        setDirty();
    }

    List<Component> takeNotices(UUID player) {
        List<Component> lines = notices.remove(player);
        if (lines != null) {
            setDirty();
        }
        return lines == null ? List.of() : lines;
    }
}
