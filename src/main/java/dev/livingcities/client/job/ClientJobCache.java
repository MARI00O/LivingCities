package dev.livingcities.client.job;

import dev.livingcities.job.JobDefinition;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Latest job snapshot received from the server and helpers to read the synced job definitions. Client main thread only. */
public final class ClientJobCache {
    private static final JobSyncPayload EMPTY = new JobSyncPayload(List.of(), Optional.empty(), 3);

    private static JobSyncPayload snapshot = EMPTY;
    private static int revision;

    private ClientJobCache() {
    }

    public static JobSyncPayload get() {
        return snapshot;
    }

    public static Optional<JobSyncPayload.ShiftView> shift() {
        return snapshot.shift();
    }

    /** Increases with every update, so open screens notice new data. */
    public static int revision() {
        return revision;
    }

    public static void update(JobSyncPayload payload) {
        snapshot = payload;
        revision++;
    }

    /** Called when leaving a world or server so another world never shows stale data. */
    public static void clear() {
        snapshot = EMPTY;
        revision++;
    }

    /** A job definition from the datapack registry synced by the server, or null if unknown. */
    @Nullable
    public static JobDefinition definition(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        return minecraft.level.registryAccess().registry(LCDatapackRegistries.JOB).map(registry -> registry.get(id)).orElse(null);
    }

    public static Component name(ResourceLocation id) {
        JobDefinition definition = definition(id);
        return definition == null ? Component.literal(id.toString()) : definition.name();
    }

    public static Component days(JobDefinition.Shift shift) {
        return shift.daysText();
    }

    public static Component schedule(JobDefinition.Shift shift) {
        return shift.schedule();
    }

    /** "3:05" for a number of worked ticks (1000 ticks = one in-game hour). */
    public static String hours(long ticks) {
        long minutes = Math.max(0L, ticks) * 60L / 1_000L;
        return String.format("%d:%02d", minutes / 60L, minutes % 60L);
    }
}
