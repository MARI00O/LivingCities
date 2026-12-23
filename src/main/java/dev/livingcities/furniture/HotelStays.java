package dev.livingcities.furniture;

import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One guest per room and one stay per guest in this dimension. No chunk loads or timers. */
public final class HotelStays extends SavedData {
    public static final Factory<HotelStays> FACTORY = new Factory<>(HotelStays::new, HotelStays::load);
    private final Map<BlockPos, UUID> guests = new HashMap<>();

    public static HotelStays get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "livingcities_hotel");
    }

    public UUID guest(BlockPos door) {
        return guests.get(door);
    }

    public BlockPos room(UUID guest) {
        for (var entry : guests.entrySet()) {
            if (entry.getValue().equals(guest)) return entry.getKey();
        }
        return null;
    }

    boolean checkIn(BlockPos door, UUID guest) {
        if (guests.containsKey(door) || room(guest) != null) return false;
        guests.put(door.immutable(), guest);
        setDirty();
        return true;
    }

    void release(BlockPos door) {
        if (guests.remove(door) != null) setDirty();
    }

    private static HotelStays load(CompoundTag tag, HolderLookup.Provider provider) {
        var stays = new HotelStays();
        var rows = tag.getList("stays", Tag.TAG_COMPOUND);
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.getCompound(i);
            if (row.hasUUID("guest") && row.contains("door", Tag.TAG_LONG)) {
                stays.checkIn(BlockPos.of(row.getLong("door")), row.getUUID("guest"));
            }
        }
        stays.setDirty(false);
        return stays;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("schema", SchemaVersions.HOTEL);
        var rows = new ListTag();
        guests.forEach((pos, guest) -> {
            var row = new CompoundTag();
            row.putLong("door", pos.asLong());
            row.putUUID("guest", guest);
            rows.add(row);
        });
        tag.put("stays", rows);
        return tag;
    }
}
