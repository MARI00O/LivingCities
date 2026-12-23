package dev.livingcities.city;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * A job position offered by a building (a work spot in its plot). Citizens created from the city plan fill these
 * positions; the job stage will let players apply for them too.
 */
public enum JobRole implements StringRepresentable, Translatable {
    SHOPKEEPER(Occupation.SHOPKEEPER),
    CLERK(Occupation.WORKER),
    BANKER(Occupation.WORKER),
    TEACHER(Occupation.WORKER),
    DOCTOR(Occupation.WORKER),
    NURSE(Occupation.WORKER),
    POLICE_OFFICER(Occupation.POLICE),
    FIREFIGHTER(Occupation.WORKER),
    WAITER(Occupation.WORKER),
    RECEPTIONIST(Occupation.WORKER),
    OFFICE_WORKER(Occupation.WORKER),
    FACTORY_WORKER(Occupation.WORKER),
    WAREHOUSE_WORKER(Occupation.WORKER),
    MAYOR(Occupation.WORKER),
    REAL_ESTATE_AGENT(Occupation.WORKER),
    JOB_COUNSELOR(Occupation.WORKER);

    public static final Codec<JobRole> CODEC = StringRepresentable.fromEnum(JobRole::values);

    private final Occupation occupation;

    JobRole(Occupation occupation) {
        this.occupation = occupation;
    }

    /**
     * Whether the job keeps going on weekends: shops, cafés, banks, agencies, hospitals, police and the other public
     * services stay open every day; offices, schools, factories, warehouses and the town hall close.
     */
    public boolean worksWeekends() {
        return switch (this) {
            case TEACHER, OFFICE_WORKER, FACTORY_WORKER, WAREHOUSE_WORKER, MAYOR -> false;
            default -> true;
        };
    }

    /**
     * Whether the worker serves customers at a counter or desk and therefore eats at the post instead of leaving for
     * the lunch break (the counter is never left unattended).
     */
    public boolean staysAtPostForLunch() {
        return switch (this) {
            case SHOPKEEPER, CLERK, BANKER, WAITER, RECEPTIONIST, REAL_ESTATE_AGENT, JOB_COUNSELOR, NURSE, POLICE_OFFICER -> true;
            default -> false;
        };
    }

    /** Whether the worker walks around the work spot (factory floors, warehouses) instead of keeping still. */
    public boolean movesAround() {
        return this == FACTORY_WORKER || this == WAREHOUSE_WORKER;
    }

    /** The citizen occupation used by the daily routine for this job. */
    public Occupation occupation() {
        return occupation;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "city." + LivingCities.MOD_ID + ".job." + getSerializedName();
    }
}
