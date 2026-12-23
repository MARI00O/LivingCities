package dev.livingcities.data;

/**
 * Save-format versions of LivingCities world data.
 * <p>
 * Every saved structure writes its version. Readers accept any version up to the current one and upgrade older
 * data while loading, so worlds from earlier stages keep working. Data without a version field predates
 * versioning and is read as version 1. Bump a constant only together with a migration in the matching reader.
 */
public final class SchemaVersions {
    /** Bank account attachment (Stage 2 layout). */
    public static final int BANK_ACCOUNT = 1;
    /**
     * Citizen registry saved data. 1 = Stage 3; 2 = Stage 4 (optional {@code temporary} flag and the uniform bits of
     * the packed appearance; both default to "absent", so version 1 data needs no migration).
     * 3 = Stage 5 (optional city link: {@code city} id and {@code city_resident} roster index; absent for citizens
     * that do not belong to a generated city, so older data needs no migration).
     * 4 = 0.6.2 (optional {@code passerby} flag of temporary street passers-by and workplace visitors; defaults to
     * false, so older data needs no migration).
     * 5 = Stage 10 (optional {@code family}: the player whose spouse or child the citizen is; absent means no family,
     * so older data needs no migration; the age may now change over time).
     */
    public static final int CITIZENS = 5;
    /** Relationships, reputation and unpaid fines (Stage 4). */
    public static final int SOCIAL = 1;
    /** Active quests, quest history, invitations and pending rewards (Stage 4). */
    public static final int QUESTS = 1;
    /**
     * Generated cities: names, districts, plots, apartments and resident rosters (Stage 5).
     * 2 (0.9.3): {@code staffing} — version of the residents' job assignment (older cities are re-staffed once).
     */
    public static final int CITIES = 2;
    /** Jobs, career levels, strikes, work experience and interview cooldowns (Stage 6). */
    public static final int JOBS = 1;
    /** Property records, returned belongings and pending notices (Stage 7). */
    public static final int PROPERTY = 1;
    /** Furniture stored in homes (picked up or delivered, not placed) and pending store deliveries (Stage 8). */
    public static final int FURNITURE = 1;
    /** Businesses: partners, employees, hired staff, stock, prices, account, day reports and owed payouts (Stage 9). */
    public static final int BUSINESS = 1;
    /**
     * Player families (Stage 10): engagement, spouse, children with their growth and needs, the family home, pantry,
     * baby on the way, adoption candidates, recognized friends and visit passes.
     */
    public static final int FAMILY = 1;
    /**
     * Phones (Stage 11): per-player profiles (number, conversations, call log, pins, location sharing, settings,
     * meetings, online orders, money received while offline) and the city news feed.
     */
    public static final int PHONE = 1;

    /** Guest register kept separately for each dimension. */
    public static final int HOTEL = 1;

    private SchemaVersions() {
    }
}
