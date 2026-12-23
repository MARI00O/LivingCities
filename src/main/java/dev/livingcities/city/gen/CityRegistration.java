package dev.livingcities.city.gen;

import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.city.CityNames;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.CityStaffing;
import dev.livingcities.city.UnitType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.CitySavedData;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.city.gen.build.PlotBuilders;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers a city in the world data the first time one of its tiles is generated. The plot layouts are computed on
 * the world generation thread; the record itself (name, plots, resident roster) is created on the server thread.
 */
public final class CityRegistration {
    private static final Logger LOGGER = LogUtils.getLogger();
    /**
     * Version of the city generator for new cities, saved with every city. Version 1: the original buildings;
     * version 2 (Stage 12): modern architecture, furnished streets, landmarks and waterfronts; version 3 (Stage 13):
     * richer interiors with the third furniture set (decor, working pieces, gyms, patios). Existing cities keep
     * the version they were generated with, so their remaining chunks match the parts already built.
     */
    public static final int GEN_VERSION = 3;
    private static final Set<Long> REQUESTED = ConcurrentHashMap.newKeySet();

    private CityRegistration() {
    }

    /** Called from world generation threads. */
    public static void request(WorldGenLevel level, CityPlan plan) {
        CityGeometry g = plan.geometry();
        if (CityGenSettings.get().knownAt(g.regionX(), g.regionZ()) != null || !REQUESTED.add(g.regionKey())) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            REQUESTED.remove(g.regionKey());
            return;
        }
        List<PlotRecord> plots = layouts(plan);
        server.execute(() -> register(server, plan, plots));
    }

    /** Registers a generated city that is missing from the world data (server thread). */
    public static void ensure(MinecraftServer server, CityPlan plan) {
        CityGeometry g = plan.geometry();
        if (CityGenSettings.get().knownAt(g.regionX(), g.regionZ()) != null || !REQUESTED.add(g.regionKey())) {
            return;
        }
        register(server, plan, layouts(plan));
    }

    /** Forgets pending requests when the server stops. */
    public static void clear() {
        REQUESTED.clear();
    }

    private static List<PlotRecord> layouts(CityPlan plan) {
        long start = System.nanoTime();
        List<PlotRecord> plots = new ArrayList<>(plan.plots().size());
        for (PlotSpec spec : plan.plots()) {
            plots.add(PlotBuilders.layout(plan, spec));
        }
        LOGGER.debug("Computed {} plot layouts in {} ms", plots.size(), (System.nanoTime() - start) / 1_000_000L);
        return plots;
    }

    private static void register(MinecraftServer server, CityPlan plan, List<PlotRecord> plots) {
        CitySavedData data = CityRegistry.data(server);
        CityGeometry g = plan.geometry();
        ResourceLocation id = CityRecord.idFor(g.regionX(), g.regionZ());
        CityGenSettings settings = CityGenSettings.get();
        if (data.get(id) != null) {
            settings.remember(g.regionX(), g.regionZ(), g.span(), g.maxFloors(), g.genVersion());
            return;
        }
        RandomSource random = new XoroshiroRandomSource(plan.citySeed() ^ 0x6A09E667F3BCC909L);
        String[] name = CityNames.unique(random, data.cities());
        List<Resident> residents = roster(plots, LCGameplayConfig.CITY.maxResidentsPerCity.get(), random);
        BoundingBox bounds = new BoundingBox(g.originX(), plan.baseY() - 8, g.originZ(), g.maxX(), plan.topY(), g.maxZ());
        long day = GameCalendar.day(server);
        CityRecord city = new CityRecord(id, data.size() + 1, g.regionX(), g.regionZ(), name[0], name[1], plan.style(),
                bounds, plan.baseY(), plan.citySeed(), g.genVersion(), g.maxFloors(), day, plan.center(), g.originX(),
                g.originZ(), g.cells(), CityGeometry.PITCH, CityGeometry.STREET, plan.districts().clone(), plots, residents);
        city.setStaffing(CityStaffing.VERSION);
        data.add(city);
        settings.remember(g.regionX(), g.regionZ(), g.span(), g.maxFloors(), g.genVersion());
        LOGGER.info("Registered city {} ({}) at {} {}: {} plots, {} residents", name[0], id, plan.center().getX(),
                plan.center().getZ(), plots.size(), residents.size());
    }

    // ---------------------------------------------------------------------------------- residents

    private record Home(int plot, int unit, List<BlockPos> beds, BlockPos spawn) {
    }

    /**
     * Creates the resident roster: whole homes (houses and apartments) in random order until the cap, adults for the
     * first two beds of a home, then children or elders; adults get jobs from the work spots in the order of
     * {@link CityStaffing#openings}: shopkeepers first, then every building before a second post anywhere.
     */
    static List<Resident> roster(List<PlotRecord> plots, int cap, RandomSource random) {
        List<Home> homes = new ArrayList<>();
        for (PlotRecord plot : plots) {
            if (plot.type().isHouse() && !plot.beds().isEmpty()) {
                BlockPos spawn = plot.entrances().isEmpty() ? plot.beds().get(0) : plot.entrances().get(0);
                homes.add(new Home(plot.id(), -1, plot.beds(), spawn));
            }
            for (UnitRecord unit : plot.units()) {
                if (unit.type() == UnitType.APARTMENT && !unit.beds().isEmpty()) {
                    homes.add(new Home(plot.id(), unit.id(), unit.beds(), unit.entrance()));
                }
            }
        }
        Random shuffle = new Random(random.nextLong());
        Collections.shuffle(homes, shuffle);
        // Shop counters first, then the other jobs spread over all buildings and floors (see CityStaffing).
        List<CityStaffing.Opening> openings = CityStaffing.openings(plots, shuffle);

        List<Resident> residents = new ArrayList<>();
        int nextJob = 0;
        for (Home home : homes) {
            if (residents.size() + home.beds().size() > cap) {
                continue;
            }
            for (int i = 0; i < home.beds().size(); i++) {
                AgeGroup age;
                if (i < 2) {
                    age = home.beds().size() == 1 && random.nextInt(4) == 0 ? AgeGroup.ELDER : AgeGroup.ADULT;
                } else {
                    age = random.nextInt(4) == 0 ? AgeGroup.ELDER : AgeGroup.CHILD;
                }
                int jobPlot = -1;
                int jobSpot = -1;
                if (age == AgeGroup.ADULT && nextJob < openings.size() && random.nextInt(10) > 0) {
                    CityStaffing.Opening job = openings.get(nextJob++);
                    jobPlot = job.plot();
                    jobSpot = job.spot();
                }
                residents.add(Resident.create(residents.size(), home.plot(), home.unit(), home.beds().get(i), home.spawn(),
                        age, jobPlot, jobSpot));
            }
        }
        return residents;
    }
}
