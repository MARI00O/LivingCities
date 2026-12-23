package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What a citizen does during working hours. Stage 3 knows shopkeepers and generic workers; the job system of a
 * later stage adds real professions and wages on top of the workplace stored in {@link CitizenRecord}.
 */
public enum Occupation implements StringRepresentable, Translatable {
    UNEMPLOYED(false),
    STUDENT(false),
    RETIRED(false),
    SHOPKEEPER(true),
    WORKER(true),
    /** Stage 4: patrols around its workplace and answers calls about crimes. */
    POLICE(true);

    public static final Codec<Occupation> CODEC = StringRepresentable.fromEnum(Occupation::values);

    private final boolean works;

    Occupation(boolean works) {
        this.works = works;
    }

    /** Whether this occupation has working hours at a workplace. */
    public boolean works() {
        return works;
    }

    /** The occupation of someone without a workplace. */
    public static Occupation withoutWork(AgeGroup group) {
        return switch (group) {
            case CHILD -> STUDENT;
            case ADULT -> UNEMPLOYED;
            case ELDER -> RETIRED;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".occupation." + getSerializedName();
    }
}
