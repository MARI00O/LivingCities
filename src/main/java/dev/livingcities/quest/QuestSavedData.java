package dev.livingcities.quest;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Quest state of a world ({@code data/livingcities_quests.dat}): active quest instances, per-player history (for
 * cooldowns and statistics), the tracked quest of each player and rewards waiting for offline group members.
 */
public final class QuestSavedData extends SavedData {
    public static final String NAME = "livingcities_quests";
    public static final Factory<QuestSavedData> FACTORY = new Factory<>(QuestSavedData::new, QuestSavedData::load);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG_SCHEMA = "schema";
    private static final String TAG_ACTIVE = "active";
    private static final String TAG_PLAYERS = "players";

    /** Per-player quest memory. */
    private static final class PlayerQuests {
        static final Codec<PlayerQuests> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(p -> p.player),
                Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG).optionalFieldOf("last_completed", Map.of())
                        .forGetter(p -> p.lastCompleted),
                Codec.INT.optionalFieldOf("completed", 0).forGetter(p -> p.completed),
                UUIDUtil.CODEC.optionalFieldOf("tracked").forGetter(p -> java.util.Optional.ofNullable(p.tracked)),
                PendingReward.CODEC.listOf().optionalFieldOf("pending", List.of()).forGetter(p -> p.pending)
        ).apply(instance, (player, last, completed, tracked, pending) -> {
            PlayerQuests p = new PlayerQuests(player);
            p.lastCompleted.putAll(last);
            p.completed = completed;
            p.tracked = tracked.orElse(null);
            p.pending.addAll(pending);
            return p;
        }));

        final UUID player;
        final Map<ResourceLocation, Long> lastCompleted = new HashMap<>();
        int completed;
        @Nullable
        UUID tracked;
        final List<PendingReward> pending = new ArrayList<>();

        PlayerQuests(UUID player) {
            this.player = player;
        }
    }

    private final Map<UUID, QuestInstance> active = new LinkedHashMap<>();
    private final Map<UUID, PlayerQuests> players = new HashMap<>();

    public QuestSavedData() {
    }

    private static QuestSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        QuestSavedData data = new QuestSavedData();
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        int schema = tag.contains(TAG_SCHEMA) ? tag.getInt(TAG_SCHEMA) : 1;
        if (schema > SchemaVersions.QUESTS) {
            LOGGER.warn("Quest data uses schema {} from a newer LivingCities version (this version knows {})",
                    schema, SchemaVersions.QUESTS);
        }
        for (Tag entry : tag.getList(TAG_ACTIVE, Tag.TAG_COMPOUND)) {
            QuestInstance.CODEC.parse(ops, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable quest: {}", error))
                    .ifPresent(data::put);
        }
        for (Tag entry : tag.getList(TAG_PLAYERS, Tag.TAG_COMPOUND)) {
            PlayerQuests.CODEC.parse(ops, entry)
                    .resultOrPartial(error -> LOGGER.error("Skipping unreadable quest history: {}", error))
                    .ifPresent(p -> data.players.put(p.player, p));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        tag.putInt(TAG_SCHEMA, SchemaVersions.QUESTS);
        ListTag list = new ListTag();
        for (QuestInstance quest : active.values()) {
            QuestInstance.CODEC.encodeStart(ops, quest)
                    .resultOrPartial(error -> LOGGER.error("Cannot save quest {}: {}", quest.id(), error))
                    .ifPresent(list::add);
        }
        tag.put(TAG_ACTIVE, list);
        ListTag playerList = new ListTag();
        for (PlayerQuests p : players.values()) {
            PlayerQuests.CODEC.encodeStart(ops, p)
                    .resultOrPartial(error -> LOGGER.error("Cannot save quest history: {}", error))
                    .ifPresent(playerList::add);
        }
        tag.put(TAG_PLAYERS, playerList);
        return tag;
    }

    // ------------------------------------------------------------------------------------------------ instances

    void put(QuestInstance quest) {
        quest.attach(this);
        active.put(quest.id(), quest);
        setDirty();
    }

    @Nullable
    QuestInstance remove(UUID id) {
        QuestInstance removed = active.remove(id);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    @Nullable
    public QuestInstance get(UUID id) {
        return active.get(id);
    }

    public Collection<QuestInstance> all() {
        return Collections.unmodifiableCollection(active.values());
    }

    /** Active quests the player takes part in, oldest first. */
    public List<QuestInstance> of(UUID player) {
        List<QuestInstance> result = new ArrayList<>();
        for (QuestInstance quest : active.values()) {
            if (quest.isMember(player)) {
                result.add(quest);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------------------------------------ players

    private PlayerQuests player(UUID player) {
        return players.computeIfAbsent(player, PlayerQuests::new);
    }

    public long lastCompleted(UUID player, ResourceLocation quest) {
        PlayerQuests p = players.get(player);
        return p == null ? Long.MIN_VALUE : p.lastCompleted.getOrDefault(quest, Long.MIN_VALUE);
    }

    public int completedCount(UUID player) {
        PlayerQuests p = players.get(player);
        return p == null ? 0 : p.completed;
    }

    void recordCompletion(UUID player, ResourceLocation quest, long day) {
        PlayerQuests p = player(player);
        p.lastCompleted.put(quest, day);
        p.completed++;
        setDirty();
    }

    @Nullable
    public UUID tracked(UUID player) {
        PlayerQuests p = players.get(player);
        return p == null ? null : p.tracked;
    }

    void setTracked(UUID player, @Nullable UUID quest) {
        player(player).tracked = quest;
        setDirty();
    }

    void addPending(UUID player, PendingReward reward) {
        player(player).pending.add(reward);
        setDirty();
    }

    /** Removes and returns the player's waiting rewards. */
    List<PendingReward> takePending(UUID player) {
        PlayerQuests p = players.get(player);
        if (p == null || p.pending.isEmpty()) {
            return List.of();
        }
        List<PendingReward> rewards = List.copyOf(p.pending);
        p.pending.clear();
        setDirty();
        return rewards;
    }
}
