package dev.livingcities.client.quest;

import dev.livingcities.network.s2c.CrimeStatusPayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Client copy of the player's quest log, the asked-for waypoint and the crime status. */
public final class ClientQuestCache {
    private static QuestSyncPayload quests = new QuestSyncPayload(List.of(), List.of(), Optional.empty(), 0, Component.empty(), 0L);
    @Nullable
    private static Waypoint waypoint;
    private static boolean chased;
    private static long fine;
    private static int revision;

    /** A marker on the HUD. */
    public record Waypoint(BlockPos pos, Component label, int radius, long expiresAt) {
    }

    private ClientQuestCache() {
    }

    public static void update(QuestSyncPayload payload) {
        quests = payload;
        fine = payload.fine();
        revision++;
    }

    /** Distance (blocks, horizontal) at which an asked-for route counts as reached and disappears. */
    public static final double ARRIVAL_DISTANCE = 4.0D;

    /**
     * A new route replaces the previous one. Asking again for the route that is shown right now hides it (the
     * "Route" buttons work as a toggle).
     */
    public static void setWaypoint(WaypointPayload payload, long gameTime) {
        if (waypoint != null && gameTime < waypoint.expiresAt() && waypoint.pos().equals(payload.pos())) {
            waypoint = null;
            return;
        }
        waypoint = new Waypoint(payload.pos(), payload.label(), 0, gameTime + payload.ticks());
    }

    /** Whether the marker is an asked-for route (not the tracked quest). */
    public static boolean isRoute(Waypoint marker) {
        return marker == waypoint;
    }

    public static void updateCrime(CrimeStatusPayload payload) {
        chased = payload.chased();
        fine = payload.fine();
        revision++;
    }

    public static QuestSyncPayload quests() {
        return quests;
    }

    /** Changes whenever new data arrived (screens rebuild when it differs). */
    public static int revision() {
        return revision;
    }

    public static boolean chased() {
        return chased;
    }

    public static long fine() {
        return fine;
    }

    public static Optional<QuestSyncPayload.QuestView> quest(UUID id) {
        return quests.quests().stream().filter(q -> q.id().equals(id)).findFirst();
    }

    /** The marker to show: a fresh asked-for waypoint first, otherwise the tracked quest's target. */
    @Nullable
    public static Waypoint marker(long gameTime) {
        if (waypoint != null) {
            if (gameTime < waypoint.expiresAt()) {
                return waypoint;
            }
            waypoint = null;
        }
        Optional<UUID> tracked = quests.tracked();
        if (tracked.isEmpty()) {
            return null;
        }
        Optional<QuestSyncPayload.QuestView> quest = quest(tracked.get());
        if (quest.isEmpty() || quest.get().target().isEmpty()) {
            return null;
        }
        return new Waypoint(quest.get().target().get(), quest.get().title(), quest.get().radius(), Long.MAX_VALUE);
    }

    public static void clearWaypoint() {
        waypoint = null;
    }

    public static void clear() {
        quests = new QuestSyncPayload(List.of(), List.of(), Optional.empty(), 0, Component.empty(), 0L);
        waypoint = null;
        chased = false;
        fine = 0L;
        revision++;
    }
}
