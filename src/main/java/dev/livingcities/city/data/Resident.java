package dev.livingcities.city.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * One planned inhabitant of a city: a home (a house plot or an apartment) and maybe a job. The citizen record is
 * created the first time a player comes near; until then the resident exists only on paper.
 */
public final class Resident {
    public static final Codec<Resident> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("index").forGetter(r -> r.index),
            Codec.INT.fieldOf("home_plot").forGetter(r -> r.homePlot),
            Codec.INT.optionalFieldOf("home_unit", -1).forGetter(r -> r.homeUnit),
            BlockPos.CODEC.fieldOf("bed").forGetter(r -> r.bed),
            BlockPos.CODEC.fieldOf("spawn").forGetter(r -> r.spawn),
            AgeGroup.CODEC.fieldOf("age").forGetter(r -> r.age),
            Codec.INT.optionalFieldOf("job_plot", -1).forGetter(r -> r.jobPlot),
            Codec.INT.optionalFieldOf("job_spot", -1).forGetter(r -> r.jobSpot),
            CitizenId.CODEC.optionalFieldOf("citizen").forGetter(r -> Optional.ofNullable(r.citizen)),
            Codec.LONG.optionalFieldOf("vacant_since", -1L).forGetter(r -> r.vacantSince)
    ).apply(instance, Resident::new));

    private final int index;
    private final int homePlot;
    private final int homeUnit;
    private final BlockPos bed;
    private final BlockPos spawn;
    private final AgeGroup age;
    private int jobPlot;
    private int jobSpot;
    @Nullable
    private CitizenId citizen;
    private long vacantSince;

    private Resident(int index, int homePlot, int homeUnit, BlockPos bed, BlockPos spawn, AgeGroup age, int jobPlot,
                     int jobSpot, Optional<CitizenId> citizen, long vacantSince) {
        this.index = index;
        this.homePlot = homePlot;
        this.homeUnit = homeUnit;
        this.bed = bed;
        this.spawn = spawn;
        this.age = age;
        this.jobPlot = jobPlot;
        this.jobSpot = jobSpot;
        this.citizen = citizen.orElse(null);
        this.vacantSince = vacantSince;
    }

    public static Resident create(int index, int homePlot, int homeUnit, BlockPos bed, BlockPos spawn, AgeGroup age,
                                  int jobPlot, int jobSpot) {
        return new Resident(index, homePlot, homeUnit, bed, spawn, age, jobPlot, jobSpot, Optional.empty(), -1L);
    }

    public int index() {
        return index;
    }

    public int homePlot() {
        return homePlot;
    }

    /** Unit id inside the home plot, or -1 for a private house. */
    public int homeUnit() {
        return homeUnit;
    }

    /** Foot block of the resident's bed. */
    public BlockPos bed() {
        return bed;
    }

    /** Standing spot inside the home where the citizen appears. */
    public BlockPos spawn() {
        return spawn;
    }

    public AgeGroup age() {
        return age;
    }

    public boolean hasJob() {
        return jobPlot >= 0 && jobSpot >= 0;
    }

    public int jobPlot() {
        return jobPlot;
    }

    public int jobSpot() {
        return jobSpot;
    }

    /** Moves the resident to another job position ({@code -1, -1} = no job); see {@code CityStaffing}. */
    void setJob(int plot, int spot) {
        this.jobPlot = plot;
        this.jobSpot = spot;
    }

    @Nullable
    public CitizenId citizen() {
        return citizen;
    }

    void setCitizen(@Nullable CitizenId citizen) {
        this.citizen = citizen;
    }

    /** Game day since which the home has been empty after its citizen was gone, or -1. */
    public long vacantSince() {
        return vacantSince;
    }

    void setVacantSince(long day) {
        this.vacantSince = day;
    }
}
