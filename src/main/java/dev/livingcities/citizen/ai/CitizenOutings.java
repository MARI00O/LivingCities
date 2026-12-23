package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.FurnitureSlot;
import dev.livingcities.city.data.PlotRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Public destinations from the existing city plan, chosen once at the start of an outing. */
final class CitizenOutings {
    private static final int MAX_CHECKS = 12;

    private CitizenOutings() {
    }

    /** Walk to the aisle next to a chair or to the path in front of a bench, never onto the furniture. */
    record Spot(BlockPos seat, BlockPos approach, boolean cafe) {
    }

    private record Candidate(FurnitureSlot slot, boolean cafe, double score) {
    }

    /**
     * Lunch favours a café. For a break, the sociable and big spenders are more likely to head to a café
     * than the shy or thrifty. Walkers only visit parks and squares within their usual radius of home.
     * All three keep the ordinary routine as a fallback outside cities or when no suitable place is loaded.
     */
    @Nullable
    static Spot find(ServerLevel level, BlockPos from, int radius, CitizenActivity activity, CitizenRecord record,
                     RandomSource random, @Nullable BlockPos home) {
        CityRecord city = CityRegistry.cityAt(level, from).orElse(null);
        return city == null ? null : select(level, city.plots(), city.baseY() + 1, from, radius, activity, record, random, home);
    }

    @Nullable
    static Spot select(ServerLevel level, List<PlotRecord> plots, int groundY, BlockPos from, int radius,
                       CitizenActivity activity, CitizenRecord record, RandomSource random, @Nullable BlockPos home) {
        boolean walk = activity == CitizenActivity.WALKING;
        boolean rain = level.isRaining();
        if (walk && rain) {
            return null;
        }
        boolean preferCafe = rain || activity == CitizenActivity.LUNCH
                || !walk && random.nextInt(6) < cafePreference(record);
        double limit = (double) radius * radius;
        List<Candidate> options = new ArrayList<>();
        for (PlotRecord plot : plots) {
            boolean cafe = plot.type() == PlotType.CAFE;
            if (cafe ? walk : rain || (plot.type() != PlotType.PARK && plot.type() != PlotType.SQUARE)) {
                continue;
            }
            if (plot.bounds().minX() > from.getX() + radius || plot.bounds().maxX() < from.getX() - radius
                    || plot.bounds().minZ() > from.getZ() + radius || plot.bounds().maxZ() < from.getZ() - radius) {
                continue;
            }
            for (FurnitureSlot slot : plot.furniture()) {
                if (slot.kind() != (cafe ? FurnitureKind.CHAIR : FurnitureKind.BENCH)
                        || !slot.facing().getAxis().isHorizontal() || slot.pos().getY() != groundY) {
                    continue; // Exclude the observation deck and other upper floors.
                }
                double distance = slot.pos().distSqr(from);
                if (distance > limit || walk && distance < 16.0D) {
                    continue;
                }
                // Vary the nearest few choices so lunch does not send an entire office to the same chair.
                double score = distance * (0.65D + random.nextDouble() * 0.35D) + random.nextDouble() * 32.0D;
                options.add(new Candidate(slot, cafe, score + (preferCafe == cafe ? 0.0D : limit + 32.0D)));
            }
        }
        options.sort(Comparator.comparingDouble(Candidate::score));
        // Only the shortlist touches the world. The plan may predate edits, demolition or a chunk unload.
        for (int i = 0; i < Math.min(MAX_CHECKS, options.size()); i++) {
            Candidate candidate = options.get(i);
            BlockPos seat = candidate.slot().pos();
            if (!level.isLoaded(seat) || !level.isPositionEntityTicking(seat) || level.isRainingAt(seat.above())
                    || !CitizenPlaces.isFreeSeat(level, seat)) {
                continue;
            }
            Direction facing = candidate.slot().facing();
            // Café chairs face a table. Approach along the aisle on either side of the chair.
            Direction first = candidate.cafe() ? facing.getClockWise() : facing;
            BlockPos approach = seat.relative(first);
            if (!usable(level, approach)) {
                if (!candidate.cafe()) {
                    continue;
                }
                approach = seat.relative(first.getOpposite());
                if (!usable(level, approach)) {
                    continue;
                }
            }
            if (approach.distSqr(from) <= limit && (home == null || approach.distSqr(home) <= limit)) {
                return new Spot(seat, approach, candidate.cafe());
            }
        }
        return null;
    }

    private static int cafePreference(CitizenRecord record) {
        int preference = 2;
        if (record.has(PersonalityTrait.FRIENDLY) || record.has(PersonalityTrait.SPENDTHRIFT)) {
            preference += 2;
        }
        if (record.has(PersonalityTrait.SHY) || record.has(PersonalityTrait.THRIFTY)) {
            preference--;
        }
        return preference;
    }

    static boolean usable(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.isPositionEntityTicking(pos) && CitizenPlaces.isStandable(level, pos)
                && !CitizenUnstuck.isObstacle(level.getBlockState(pos))
                && !CitizenUnstuck.isObstacle(level.getBlockState(pos.below()));
    }
}
