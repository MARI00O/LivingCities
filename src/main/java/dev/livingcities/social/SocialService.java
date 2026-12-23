package dev.livingcities.social;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.quest.QuestService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-side access to relationships and reputation. Call only on the server thread.
 */
public final class SocialService {
    public static final int MIN_REPUTATION = -1_000;
    public static final int MAX_REPUTATION = 1_000;

    private SocialService() {
    }

    public static SocialSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SocialSavedData.FACTORY, SocialSavedData.NAME);
    }

    /** The citizen's memory of the player (created on first access). */
    public static RelationshipData relationship(MinecraftServer server, UUID player, CitizenId citizen) {
        return data(server).relationship(player, citizen);
    }

    public static RelationshipData relationship(ServerPlayer player, CitizenRecord record) {
        return relationship(player.server, player.getUUID(), record.id());
    }

    public static Relationship level(ServerPlayer player, CitizenRecord record) {
        RelationshipData data = data(player.server).existing(player.getUUID(), record.id());
        return data == null ? Relationship.STRANGER : data.level();
    }

    // ------------------------------------------------------------------------------------------------ romance

    /** The citizen the player is the partner or spouse of, if any. */
    public static Optional<CitizenId> partnerOf(MinecraftServer server, UUID player) {
        for (Map.Entry<CitizenId, RelationshipData> entry : data(server).relationshipsOf(player).entrySet()) {
            if (entry.getValue().bond() != null) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /** The player the citizen is bonded with, if any. */
    public static Optional<UUID> partnerOf(MinecraftServer server, CitizenId citizen) {
        for (Map.Entry<UUID, RelationshipData> entry : data(server).playersKnowing(citizen).entrySet()) {
            if (entry.getValue().bond() != null) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /** Whether the citizen is bonded with a different player. */
    public static boolean isTakenByOther(MinecraftServer server, CitizenId citizen, UUID player) {
        return partnerOf(server, citizen).filter(other -> !other.equals(player)).isPresent();
    }

    /** Whether the player may ask this citizen to be their partner right now. */
    public static boolean canAskOut(ServerPlayer player, CitizenRecord record, RelationshipData data) {
        return record.ageGroup() != AgeGroup.CHILD
                && !record.temporary()
                && data.bond() == null
                && data.level() == Relationship.CLOSE_FRIEND
                && data.romance() >= LCGameplayConfig.SOCIAL.partnerRomanceThreshold.get()
                && partnerOf(player.server, player.getUUID()).isEmpty()
                && partnerOf(player.server, record.id()).isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ reputation

    public static int reputation(ServerPlayer player, CityRef city) {
        return data(player.server).reputation(player.getUUID(), city);
    }

    public static int reputation(MinecraftServer server, UUID player, CityRef city) {
        return data(server).reputation(player, city);
    }

    public static void setReputation(MinecraftServer server, UUID player, CityRef city, int value) {
        data(server).setReputation(player, city, Mth.clamp(value, MIN_REPUTATION, MAX_REPUTATION));
        QuestService.markDirty(server, player);
    }

    public static void addReputation(MinecraftServer server, UUID player, CityRef city, int delta) {
        if (delta != 0) {
            setReputation(server, player, city, reputation(server, player, city) + delta);
        }
    }

    /** Called when a citizen is deleted: other players forget it. */
    public static void forgetCitizen(MinecraftServer server, CitizenId citizen) {
        data(server).forgetCitizen(citizen);
    }
}
