package dev.livingcities.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.CitizenId;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Saved job state of one player: current jobs, past experience per job and cooldowns. */
public final class PlayerJobs {
    /** Experience kept for a job after quitting or being fired, restored when hired again. */
    public static final class History {
        static final Codec<History> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("level", 0).forGetter(h -> h.level),
                Codec.INT.optionalFieldOf("xp", 0).forGetter(h -> h.xp),
                Codec.INT.optionalFieldOf("shifts", 0).forGetter(h -> h.shifts),
                Codec.LONG.optionalFieldOf("fired_until_day", -1L).forGetter(h -> h.firedUntilDay)
        ).apply(instance, (level, xp, shifts, fired) -> {
            History h = new History();
            h.level = level;
            h.xp = xp;
            h.shifts = shifts;
            h.firedUntilDay = fired;
            return h;
        }));

        public int level;
        public int xp;
        public int shifts;
        /** The player cannot be hired for this job before this day (after being fired). */
        public long firedUntilDay = -1L;
    }

    static final Codec<PlayerJobs> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("player").forGetter(p -> p.player),
            Codec.STRING.optionalFieldOf("name", "").forGetter(p -> p.name),
            Employment.CODEC.listOf().optionalFieldOf("jobs", List.of()).forGetter(p -> p.jobs),
            Codec.unboundedMap(ResourceLocation.CODEC, History.CODEC).optionalFieldOf("history", Map.of()).forGetter(p -> p.history),
            Codec.LONG.optionalFieldOf("quit_cooldown_until", 0L).forGetter(p -> p.quitCooldownUntil),
            Codec.INT.optionalFieldOf("total_shifts", 0).forGetter(p -> p.totalShifts),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("interview_cooldowns", Map.of())
                    .forGetter(p -> p.interviewCooldowns)
    ).apply(instance, (player, name, jobs, history, quit, total, interviews) -> {
        PlayerJobs p = new PlayerJobs(player);
        p.name = name;
        p.jobs.addAll(jobs);
        p.history.putAll(history);
        p.quitCooldownUntil = quit;
        p.totalShifts = total;
        p.interviewCooldowns.putAll(interviews);
        return p;
    }));

    public final UUID player;
    /** Last known player name, shown to coworkers in the Job Center. */
    public String name = "";
    public final List<Employment> jobs = new ArrayList<>();
    public final Map<ResourceLocation, History> history = new HashMap<>();
    /** Game time until which no new job can be taken after quitting. */
    public long quitCooldownUntil;
    /** Completed shifts in all jobs (work experience). */
    public int totalShifts;
    /** Citizen id → day from which a failed interview can be retried. */
    public final Map<String, Long> interviewCooldowns = new HashMap<>();

    public PlayerJobs(UUID player) {
        this.player = player;
    }

    @Nullable
    public Employment job(ResourceLocation id) {
        for (Employment employment : jobs) {
            if (employment.job.equals(id)) {
                return employment;
            }
        }
        return null;
    }

    public History history(ResourceLocation job) {
        return history.computeIfAbsent(job, k -> new History());
    }

    /** Highest level reached in a job, currently or in the past; -1 if never worked there. */
    public int bestLevel(ResourceLocation job) {
        Employment current = job(job);
        History past = history.get(job);
        int best = current == null ? -1 : current.level;
        if (past != null && (past.shifts > 0 || past.xp > 0 || past.level > 0)) {
            best = Math.max(best, past.level);
        }
        return best;
    }

    public long interviewCooldown(CitizenId citizen) {
        return interviewCooldowns.getOrDefault(citizen.uuid().toString(), -1L);
    }
}
