package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.city.District;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.job.Employment;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.PlayerJobs;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/** One server-side choice for the mounted flyer, district digest and GPS. */
public record NoticeJob(int flyer, JobDefinition job, @Nullable PlotRecord plot) {
    private record Flyer(ResourceLocation job, String phone) {}

    // The indices are saved block state values and must match the eight existing flyer models.
    private static final List<Flyer> FLYERS = List.of(
            new Flyer(LivingCities.id("janitor"), "555-014"),
            new Flyer(LivingCities.id("courier"), "555-027"),
            new Flyer(LivingCities.id("cook"), "555-039"),
            new Flyer(LivingCities.id("construction_worker"), "555-051"),
            new Flyer(LivingCities.id("cashier"), "555-064"),
            new Flyer(LivingCities.id("medic"), "555-072"),
            new Flyer(LivingCities.id("police_officer"), "555-091"),
            new Flyer(LivingCities.id("farmer"), "555-083"));

    String phone() {
        return FLYERS.get(flyer).phone();
    }

    ResourceLocation jobId() {
        return FLYERS.get(flyer).job();
    }

    /** The keypad sends unmatched numbers as '#' followed by the digits. */
    @Nullable
    public static ResourceLocation dialedJob(String key) {
        for (Flyer flyer : FLYERS) {
            if (key.equals("#" + flyer.phone().replace("-", ""))) {
                return flyer.job();
            }
        }
        return null;
    }

    @Nullable
    static NoticeJob select(@Nullable CityRecord city, BlockPos board, long day,
                            Function<ResourceLocation, JobDefinition> definitions, Collection<PlayerJobs> players) {
        District district = city == null ? null : city.districtAt(board.getX(), board.getZ()).orElse(null);
        List<NoticeJob> choices = new ArrayList<>(FLYERS.size());
        int bestPriority = -1;
        for (int i = 0; i < FLYERS.size(); i++) {
            ResourceLocation id = FLYERS.get(i).job();
            JobDefinition job = definitions.apply(id);
            if (job == null || !job.listed()) {
                continue;
            }
            if (city == null) {
                // Outside a generated city the Job Center offers open-area work without a GPS target.
                choices.add(new NoticeJob(i, job, null));
                continue;
            }

            // Keep one address per profession so a district with many shops still advertises other jobs.
            PlotRecord nearest = null;
            double distance = Double.POSITIVE_INFINITY;
            for (PlotRecord plot : city.plots()) {
                if (!job.workplaces().contains(plot.type())) {
                    continue;
                }
                // Local jobs always outrank city-wide ones, including when all local jobs are staffed.
                int priority = plot.district() == district ? 2 : 0;
                if (priority + 1 < bestPriority) {
                    continue;
                }
                if (!staffed(players, id, city, plot)) {
                    priority++;
                }
                if (priority < bestPriority) {
                    continue;
                }
                if (priority > bestPriority) {
                    bestPriority = priority;
                    choices.clear();
                    distance = Double.POSITIVE_INFINITY;
                }
                BlockPos address = plot.entrances().isEmpty() ? plot.bounds().getCenter() : plot.entrances().getFirst();
                double d = board.distSqr(address);
                if (d < distance) {
                    nearest = plot;
                    distance = d;
                }
            }
            if (nearest != null) {
                choices.add(new NoticeJob(i, job, nearest));
            }
        }
        if (choices.isEmpty()) {
            return null;
        }
        long offset = city == null ? 0 : Long.hashCode(city.seed()) + (district == null ? 0 : district.ordinal());
        return choices.get(Math.floorMod(day + offset, choices.size()));
    }

    // Include offline LAN players. A staffed address is still valid for cooperative shifts.
    private static boolean staffed(Collection<PlayerJobs> players, ResourceLocation id, CityRecord city, PlotRecord plot) {
        for (PlayerJobs player : players) {
            Employment employment = player.job(id);
            if (employment != null && employment.workplace.plot() == plot.id()
                    && city.id().equals(employment.workplace.city().orElse(null))) {
                return true;
            }
        }
        return false;
    }
}
