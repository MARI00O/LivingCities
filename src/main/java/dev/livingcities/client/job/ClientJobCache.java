package dev.livingcities.client.job;

import dev.livingcities.job.JobDefinition;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.time.GameCalendar;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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

    /** "Mon–Fri", "Mon, Wed, Fri" or "every day". */
    public static Component days(JobDefinition.Shift shift) {
        List<Integer> days = shift.days().stream().distinct().sorted().toList();
        if (days.isEmpty() || days.size() == GameCalendar.DAYS_PER_WEEK) {
            return Component.translatable(LCLang.WORK_EVERY_DAY);
        }
        boolean contiguous = days.get(days.size() - 1) - days.get(0) == days.size() - 1;
        if (contiguous && days.size() > 2) {
            return Component.translatable(LCLang.WEEKDAYS[days.get(0)]).append("–")
                    .append(Component.translatable(LCLang.WEEKDAYS[days.get(days.size() - 1)]));
        }
        MutableComponent text = Component.empty();
        for (int i = 0; i < days.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(Component.translatable(LCLang.WEEKDAYS[days.get(i)]));
        }
        return text;
    }

    /** "Shift: 08:00–16:00 · Mon–Sat". */
    public static Component schedule(JobDefinition.Shift shift) {
        return Component.translatable(LCLang.WORK_SCHEDULE, GameCalendar.formatHour(shift.start()), GameCalendar.formatHour(shift.end()),
                days(shift));
    }

    /** "3:05" for a number of worked ticks (1000 ticks = one in-game hour). */
    public static String hours(long ticks) {
        long minutes = Math.max(0L, ticks) * 60L / 1_000L;
        return String.format("%d:%02d", minutes / 60L, minutes % 60L);
    }
}
