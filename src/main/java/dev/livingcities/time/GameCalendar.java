package dev.livingcities.time;

import net.minecraft.server.MinecraftServer;

/**
 * In-game calendar derived from the overworld day time. Shared by every player in the world.
 * <p>
 * Day time 0 is 06:00 in the morning, 6000 is noon, 18000 is midnight. A week has seven days; days 6 and 7 of
 * each week (index 5 and 6) are the weekend.
 */
public final class GameCalendar {
    public static final long TICKS_PER_DAY = 24_000L;
    public static final int DAYS_PER_WEEK = 7;
    private static final double TICKS_PER_HOUR = 1000.0D;
    private static final double HOUR_AT_TICK_ZERO = 6.0D;

    private GameCalendar() {
    }

    /** Current in-game day number (0 for the first day). */
    public static long day(MinecraftServer server) {
        return Math.max(0L, server.overworld().getDayTime() / TICKS_PER_DAY);
    }

    /** Day number for a raw day-time value (the day changes at 06:00, like {@link #day}). */
    public static long dayOf(long dayTime) {
        return Math.max(0L, Math.floorDiv(dayTime, TICKS_PER_DAY));
    }

    /** Clock hour in {@code [0, 24)} for a raw day-time value, e.g. {@code 13.5} for 13:30. */
    public static double hourOf(long dayTime) {
        double hour = Math.floorMod(dayTime, TICKS_PER_DAY) / TICKS_PER_HOUR + HOUR_AT_TICK_ZERO;
        return hour >= 24.0D ? hour - 24.0D : hour;
    }

    /** Day of the week, 0 (Monday) to 6 (Sunday). */
    public static int dayOfWeek(long day) {
        return (int) Math.floorMod(day, DAYS_PER_WEEK);
    }

    public static boolean isWeekend(long day) {
        return dayOfWeek(day) >= 5;
    }

    /** "HH:MM" for an hour value such as {@code 8.5}. */
    public static String formatHour(double hour) {
        double wrapped = ((hour % 24.0D) + 24.0D) % 24.0D;
        int totalMinutes = (int) Math.round(wrapped * 60.0D) % (24 * 60);
        return String.format("%02d:%02d", totalMinutes / 60, totalMinutes % 60);
    }
}
