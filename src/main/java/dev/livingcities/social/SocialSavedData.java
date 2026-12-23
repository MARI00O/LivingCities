package dev.livingcities.social;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Social state of a world ({@code data/livingcities_social.dat}): relationships per player–citizen pair, reputation
 * per player and city, and unpaid fines per player. All keys are player UUIDs, so any number of LAN players works.
 */
public final class SocialSavedData extends SavedData {
    public static final String NAME = "livingcities_social";
    public static final Factory<SocialSavedData> FACTORY = new Factory<>(SocialSavedData::new, SocialSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG_SCHEMA = "schema";
    private static final String TAG_RELATIONSHIPS = "relationships";
    private static final String TAG_REPUTATION = "reputation";
    private static final String TAG_FINES = "fines";

    private record PairEntry(UUID player, CitizenId citizen, RelationshipData data) {
        static final Codec<PairEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(PairEntry::player),
                CitizenId.CODEC.fieldOf("citizen").forGetter(PairEntry::citizen),
                RelationshipData.CODEC.fieldOf("data").forGetter(PairEntry::data)
        ).apply(instance, PairEntry::new));
    }

    private record ReputationEntry(UUID player, ResourceLocation city, int value) {
        static final Codec<ReputationEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(ReputationEntry::player),
                ResourceLocation.CODEC.fieldOf("city").forGetter(ReputationEntry::city),
                Codec.INT.fieldOf("value").forGetter(ReputationEntry::value)
        ).apply(instance, ReputationEntry::new));
    }

    private record FineEntry(UUID player, long amount) {
        static final Codec<FineEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(FineEntry::player),
                Codec.LONG.fieldOf("amount").forGetter(FineEntry::amount)
        ).apply(instance, FineEntry::new));
    }

    private final Map<UUID, Map<CitizenId, RelationshipData>> relationships = new HashMap<>();
    private final Map<UUID, Map<ResourceLocation, Integer>> reputation = new HashMap<>();
    private final Map<UUID, Long> fines = new HashMap<>();

    public SocialSavedData() {
    }

    private static SocialSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        SocialSavedData data = new SocialSavedData();
        int schema = tag.contains(TAG_SCHEMA) ? tag.getInt(TAG_SCHEMA) : 1;
        if (schema > SchemaVersions.SOCIAL) {
            LOGGER.warn("Social data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.SOCIAL);
        }
        for (Tag entry : tag.getList(TAG_RELATIONSHIPS, Tag.TAG_COMPOUND)) {
            PairEntry.CODEC.parse(NbtOps.INSTANCE, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable relationship: {}", error))
                    .ifPresent(pair -> data.putRelationship(pair.player(), pair.citizen(), pair.data()));
        }
        for (Tag entry : tag.getList(TAG_REPUTATION, Tag.TAG_COMPOUND)) {
            ReputationEntry.CODEC.parse(NbtOps.INSTANCE, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable reputation: {}", error))
                    .ifPresent(rep -> data.reputation.computeIfAbsent(rep.player(), k -> new HashMap<>()).put(rep.city(), rep.value()));
        }
        for (Tag entry : tag.getList(TAG_FINES, Tag.TAG_COMPOUND)) {
            FineEntry.CODEC.parse(NbtOps.INSTANCE, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable fine: {}", error))
                    .ifPresent(fine -> data.fines.put(fine.player(), Math.max(0L, fine.amount())));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TAG_SCHEMA, SchemaVersions.SOCIAL);
        ListTag pairs = new ListTag();
        relationships.forEach((player, map) -> map.forEach((citizen, data) ->
                PairEntry.CODEC.encodeStart(NbtOps.INSTANCE, new PairEntry(player, citizen, data))
                        .resultOrPartial(error -> LOGGER.error("Cannot save relationship: {}", error))
                        .ifPresent(pairs::add)));
        tag.put(TAG_RELATIONSHIPS, pairs);
        ListTag reps = new ListTag();
        reputation.forEach((player, map) -> map.forEach((city, value) ->
                ReputationEntry.CODEC.encodeStart(NbtOps.INSTANCE, new ReputationEntry(player, city, value))
                        .resultOrPartial(error -> LOGGER.error("Cannot save reputation: {}", error))
                        .ifPresent(reps::add)));
        tag.put(TAG_REPUTATION, reps);
        ListTag fineList = new ListTag();
        fines.forEach((player, amount) -> {
            if (amount > 0L) {
                FineEntry.CODEC.encodeStart(NbtOps.INSTANCE, new FineEntry(player, amount))
                        .resultOrPartial(error -> LOGGER.error("Cannot save fine: {}", error))
                        .ifPresent(fineList::add);
            }
        });
        tag.put(TAG_FINES, fineList);
        return tag;
    }

    private void putRelationship(UUID player, CitizenId citizen, RelationshipData data) {
        data.attach(this);
        relationships.computeIfAbsent(player, k -> new HashMap<>()).put(citizen, data);
    }

    /** The pair's data, created (as strangers) on first access. */
    public RelationshipData relationship(UUID player, CitizenId citizen) {
        Map<CitizenId, RelationshipData> map = relationships.computeIfAbsent(player, k -> new HashMap<>());
        RelationshipData data = map.get(citizen);
        if (data == null) {
            data = new RelationshipData();
            data.attach(this);
            map.put(citizen, data);
            setDirty();
        }
        return data;
    }

    /** The pair's data if the citizen has ever met the player. */
    @Nullable
    public RelationshipData existing(UUID player, CitizenId citizen) {
        Map<CitizenId, RelationshipData> map = relationships.get(player);
        return map == null ? null : map.get(citizen);
    }

    /** All relationships of a player. */
    public Map<CitizenId, RelationshipData> relationshipsOf(UUID player) {
        Map<CitizenId, RelationshipData> map = relationships.get(player);
        return map == null ? Map.of() : Collections.unmodifiableMap(map);
    }

    /** All players a citizen knows, with their data. */
    public Map<UUID, RelationshipData> playersKnowing(CitizenId citizen) {
        Map<UUID, RelationshipData> result = new HashMap<>();
        relationships.forEach((player, map) -> {
            RelationshipData data = map.get(citizen);
            if (data != null) {
                result.put(player, data);
            }
        });
        return result;
    }

    /** Forgets a deleted citizen. */
    public void forgetCitizen(CitizenId citizen) {
        boolean removed = false;
        for (Map<CitizenId, RelationshipData> map : relationships.values()) {
            removed |= map.remove(citizen) != null;
        }
        if (removed) {
            setDirty();
        }
    }

    public int reputation(UUID player, CityRef city) {
        Map<ResourceLocation, Integer> map = reputation.get(player);
        return map == null ? 0 : map.getOrDefault(city.id(), 0);
    }

    public void setReputation(UUID player, CityRef city, int value) {
        reputation.computeIfAbsent(player, k -> new HashMap<>()).put(city.id(), value);
        setDirty();
    }

    public long fine(UUID player) {
        return fines.getOrDefault(player, 0L);
    }

    public void setFine(UUID player, long amount) {
        if (amount <= 0L) {
            if (fines.remove(player) != null) {
                setDirty();
            }
        } else {
            fines.put(player, amount);
            setDirty();
        }
    }
}
