package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.WorkSpot;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/**
 * The daily plan, based on the in-game clock and the configured hours, shifted per citizen:
 * early birds and night owls, children and the elderly, plus up to ±20 minutes of personal jitter so a street does
 * not empty in the same second.
 * <pre>
 *  bedtime → wake-up        SLEEP
 *  wake-up → +1 h           MORNING (at home)
 *  work start → lunch       WORK      (working days, citizens with a workplace)
 *  lunch → +1 h             LUNCH
 *  lunch end → work end     WORK
 *  school start → end       WORK      (weekdays, family children who go to school)
 *  bedtime − 1.5 h → bed    EVENING (at home)
 *  everything else          FREE (shopping, ATM, walks, resting)
 * </pre>
 * The job role (see {@link #roleOf}) refines this: shops and other public services work on weekends too
 * ({@code servicesOpenOnWeekends}) and counter staff eat at their post instead of taking the lunch break away
 * ({@code lunchAtPost}), so a counter is staffed during the whole working day.
 */
public final class CitizenSchedule {
    private static final double LUNCH_LENGTH = 1.0D;
    private static final double MORNING_LENGTH = 1.0D;
    private static final double EVENING_LENGTH = 1.5D;

    private CitizenSchedule() {
    }

    /** The plan for a citizen whose job role is derived from the occupation only. */
    public static ScheduleBlock at(CitizenRecord record, long dayTime) {
        return at(record, dayTime, defaultRole(record));
    }

    public static ScheduleBlock at(CitizenRecord record, long dayTime, @Nullable JobRole role) {
        LCGameplayConfig.Citizens config = LCGameplayConfig.CITIZENS;
        double hour = GameCalendar.hourOf(dayTime);
        long day = GameCalendar.dayOf(dayTime);
        double jitter = (Math.floorMod(record.seed(), 41) - 20) / 60.0D;

        double shift = jitter;
        if (record.has(PersonalityTrait.EARLY_BIRD)) {
            shift -= 1.0D;
        }
        if (record.has(PersonalityTrait.NIGHT_OWL)) {
            shift += 1.5D;
        }
        AgeGroup group = record.ageGroup();
        double wake = config.wakeUpHour.get() + shift + (group == AgeGroup.ELDER ? -0.5D : 0.0D);
        double bed = config.bedtimeHour.get() + shift + switch (group) {
            case CHILD -> -1.5D;
            case ELDER -> -1.0D;
            case ADULT -> 0.0D;
        };

        if (inWindow(hour, bed, wake)) {
            return ScheduleBlock.SLEEP;
        }

        if (record.attendsSchool() && !GameCalendar.isWeekend(day)) {
            // Stage 10: family children at school on weekdays.
            double start = LCGameplayConfig.FAMILY.schoolStartHour.get();
            double end = LCGameplayConfig.FAMILY.schoolEndHour.get();
            if (inWindow(hour, start, end)) {
                return ScheduleBlock.WORK;
            }
        }

        boolean workDay = record.hasJob() && isWorkDay(day, role);
        if (workDay) {
            double start = config.workStartHour.get() + jitter / 2.0D
                    + (record.has(PersonalityTrait.HARDWORKING) ? -0.25D : 0.0D)
                    + (record.has(PersonalityTrait.LAZY) ? 0.25D : 0.0D);
            double end = config.workEndHour.get() + (record.has(PersonalityTrait.HARDWORKING) ? 0.5D : 0.0D);
            double lunch = config.lunchHour.get();
            if (inWindow(hour, lunch, lunch + LUNCH_LENGTH) && inWindow(hour, start, end) && !lunchAtPost(role)) {
                return ScheduleBlock.LUNCH;
            }
            if (inWindow(hour, start, end)) {
                return ScheduleBlock.WORK;
            }
        }

        if (inWindow(hour, wake, wake + MORNING_LENGTH)) {
            return ScheduleBlock.MORNING;
        }
        if (inWindow(hour, bed - EVENING_LENGTH, bed)) {
            return ScheduleBlock.EVENING;
        }
        return ScheduleBlock.FREE;
    }

    /**
     * Whether a job of this role is at work at the time, using the configured hours without personal shifts. Used for
     * city residents whose record does not exist yet.
     */
    public static boolean plannedAtWork(JobRole role, long dayTime) {
        LCGameplayConfig.Citizens config = LCGameplayConfig.CITIZENS;
        double hour = GameCalendar.hourOf(dayTime);
        return isWorkDay(GameCalendar.dayOf(dayTime), role)
                && inWindow(hour, config.workStartHour.get(), config.workEndHour.get())
                && (lunchAtPost(role) || !inWindow(hour, config.lunchHour.get(), config.lunchHour.get() + LUNCH_LENGTH));
    }

    private static boolean isWorkDay(long day, @Nullable JobRole role) {
        LCGameplayConfig.Citizens config = LCGameplayConfig.CITIZENS;
        if (!config.weekends.get() || !GameCalendar.isWeekend(day)) {
            return true;
        }
        return role != null && role.worksWeekends() && config.servicesOpenOnWeekends.get();
    }

    private static boolean lunchAtPost(@Nullable JobRole role) {
        return role != null && role.staysAtPostForLunch() && LCGameplayConfig.CITIZENS.lunchAtPost.get();
    }

    /** Role used when the exact work spot is unknown: shopkeepers and officers are service jobs. */
    @Nullable
    private static JobRole defaultRole(CitizenRecord record) {
        return switch (record.occupation()) {
            case SHOPKEEPER -> JobRole.SHOPKEEPER;
            case POLICE -> JobRole.POLICE_OFFICER;
            default -> null;
        };
    }

    /**
     * The job role of a citizen: the role of its work spot in the city plan when the citizen is a city resident who
     * still works there, otherwise derived from the occupation ({@code null} for plain workers).
     */
    @Nullable
    public static JobRole roleOf(MinecraftServer server, CitizenRecord record) {
        GlobalPos work = record.workplace().orElse(null);
        if (work == null || record.occupation() == Occupation.UNEMPLOYED) {
            return null;
        }
        if (record.isCityResident() && record.city().isPresent()) {
            CityRecord city = CityRegistry.data(server).get(record.city().get());
            Resident resident = city == null ? null : city.resident(record.cityResident());
            if (resident != null && resident.hasJob()) {
                PlotRecord plot = city.plot(resident.jobPlot());
                if (plot != null && resident.jobSpot() < plot.workSpots().size()) {
                    WorkSpot spot = plot.workSpots().get(resident.jobSpot());
                    if (spot.pos().equals(work.pos())) {
                        return spot.role();
                    }
                }
            }
        }
        return defaultRole(record);
    }

    /** What an unloaded citizen is probably doing (shown by commands). */
    public static CitizenActivity predictedActivity(CitizenRecord record, long dayTime) {
        return switch (at(record, dayTime)) {
            case SLEEP -> CitizenActivity.SLEEPING;
            case MORNING, EVENING -> CitizenActivity.AT_HOME;
            case WORK -> CitizenActivity.WORKING;
            case LUNCH -> CitizenActivity.LUNCH;
            case FREE -> CitizenActivity.WALKING;
        };
    }

    /** Whether {@code hour} lies in {@code [from, to)} on a 24-hour clock; windows may wrap past midnight. */
    static boolean inWindow(double hour, double from, double to) {
        double start = wrap(from);
        double end = wrap(to);
        if (start == end) {
            return false;
        }
        return start < end ? hour >= start && hour < end : hour >= start || hour < end;
    }

    private static double wrap(double hour) {
        return ((hour % 24.0D) + 24.0D) % 24.0D;
    }
}
