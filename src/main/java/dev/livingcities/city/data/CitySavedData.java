package dev.livingcities.city.data;

import com.mojang.logging.LogUtils;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All generated cities of a world ({@code data/livingcities_cities.dat} next to the overworld data), plus the
 * world's locked city grid (region size), so that changing the config later never makes new cities overlap old ones.
 * Only the server thread reads or changes this data.
 */
public final class CitySavedData extends SavedData {
    public static final String NAME = "livingcities_cities";
    public static final Factory<CitySavedData> FACTORY = new Factory<>(CitySavedData::new, CitySavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<ResourceLocation, CityRecord> cities = new LinkedHashMap<>();
    /** City region side length in chunks, fixed when the world first runs Stage 5 (0 = not fixed yet). */
    private int regionChunks;

    public CitySavedData() {
    }

    private static CitySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CitySavedData data = new CitySavedData();
        int schema = tag.contains("schema") ? tag.getInt("schema") : 1;
        if (schema > SchemaVersions.CITIES) {
            LOGGER.warn("City data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.CITIES);
        }
        data.regionChunks = tag.getInt("region_chunks");
        ListTag list = tag.getList("cities", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CityRecord city = CityRecord.load(list.getCompound(i));
            if (city != null) {
                data.add(city);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", SchemaVersions.CITIES);
        tag.putInt("region_chunks", regionChunks);
        ListTag list = new ListTag();
        for (CityRecord city : cities.values()) {
            list.add(city.save());
        }
        tag.put("cities", list);
        return tag;
    }

    public void add(CityRecord city) {
        city.attach(this);
        cities.put(city.id(), city);
        setDirty();
    }

    @Nullable
    public CityRecord get(ResourceLocation id) {
        return cities.get(id);
    }

    public List<CityRecord> cities() {
        return Collections.unmodifiableList(new ArrayList<>(cities.values()));
    }

    public int size() {
        return cities.size();
    }

    public int regionChunks() {
        return regionChunks;
    }

    public void setRegionChunks(int regionChunks) {
        this.regionChunks = regionChunks;
        setDirty();
    }
}
