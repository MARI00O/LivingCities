package dev.livingcities.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.CitizenId;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/** A job a player currently holds (saved). Days are in-game day numbers, times are raw day-time ticks. */
public final class Employment {
    public static final Codec<Employment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("job").forGetter(e -> e.job),
            Workplace.CODEC.fieldOf("workplace").forGetter(e -> e.workplace),
            Codec.INT.optionalFieldOf("level", 0).forGetter(e -> e.level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(e -> e.xp),
            Codec.INT.optionalFieldOf("shifts", 0).forGetter(e -> e.shifts),
            Codec.INT.optionalFieldOf("strikes", 0).forGetter(e -> e.strikes),
            Codec.INT.optionalFieldOf("clean_shifts", 0).forGetter(e -> e.cleanShifts),
            Codec.LONG.optionalFieldOf("hired_time", 0L).forGetter(e -> e.hiredTime),
            Codec.LONG.optionalFieldOf("worked_day", -1L).forGetter(e -> e.workedDay),
            Codec.LONG.optionalFieldOf("absent_day", -1L).forGetter(e -> e.absentDay),
            Codec.LONG.optionalFieldOf("strike_day", -1L).forGetter(e -> e.strikeDay),
            Codec.LONG.optionalFieldOf("completed_day", -1L).forGetter(e -> e.completedDay),
            Codec.LONG.optionalFieldOf("earned", 0L).forGetter(e -> e.earned),
            CitizenId.CODEC.optionalFieldOf("employer").forGetter(e -> Optional.ofNullable(e.employer))
    ).apply(instance, (job, workplace, level, xp, shifts, strikes, clean, hired, worked, absent, strikeDay, completed, earned, employer) -> {
        Employment e = new Employment(job, workplace, hired, employer.orElse(null));
        e.level = level;
        e.xp = xp;
        e.shifts = shifts;
        e.strikes = strikes;
        e.cleanShifts = clean;
        e.workedDay = worked;
        e.absentDay = absent;
        e.strikeDay = strikeDay;
        e.completedDay = completed;
        e.earned = earned;
        return e;
    }));

    public final ResourceLocation job;
    public final Workplace workplace;
    /** Day-time when the player was hired; shifts that started before it are never counted as missed. */
    public final long hiredTime;
    /** The citizen who hired the player, if hired through an interview. */
    public final CitizenId employer;
    public int level;
    public int xp;
    public int shifts;
    public int strikes;
    /** Completed shifts since the last strike or forgiven strike. */
    public int cleanShifts;
    /** Day of the last shift the player clocked in for. */
    public long workedDay = -1L;
    /** Day the player was marked absent (late beyond the grace time while online). */
    public long absentDay = -1L;
    /** Day a strike was last given, so one day never gives two. */
    public long strikeDay = -1L;
    /** Day of the last shift that counted as completed, so one day never counts twice. */
    public long completedDay = -1L;
    /** Total money earned in this job (cents). */
    public long earned;

    public Employment(ResourceLocation job, Workplace workplace, long hiredTime, CitizenId employer) {
        this.job = job;
        this.workplace = workplace;
        this.hiredTime = hiredTime;
        this.employer = employer;
    }
}
