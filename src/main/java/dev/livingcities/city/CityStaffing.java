package dev.livingcities.city;

import com.mojang.logging.LogUtils;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.WorkSpot;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * Who works where in a city. A city has more job positions (every office desk, every counter) than working
 * residents, so the order in which positions are filled decides which workplaces are staffed:
 * <ol>
 *     <li>every Shop Counter first, so no shop is without a seller;</li>
 *     <li>then the other positions round-robin over the buildings: the first position of every building, then the
 *     second, and so on, so every agency, bank, office or school has somebody;</li>
 *     <li>inside a building the positions alternate between floors (ground floor first), so e.g. an agency has an
 *     agent downstairs and somebody at a computer upstairs.</li>
 * </ol>
 * Cities registered before this order existed ({@link CityRecord#staffing()} below {@link #VERSION}) are re-staffed
 * once: residents keep their job if it is among the positions to fill, the others move to the unfilled ones.
 */
public final class CityStaffing {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Version of the staffing order; cities with a lower {@link CityRecord#staffing()} are re-staffed once. */
    public static final int VERSION = 1;

    /** A job position: work spot {@code spot} of plot {@code plot}. */
    public record Opening(int plot, int spot) {
    }

    private CityStaffing() {
    }

    /** All job positions of the plots in the order they are filled (see the class description). */
    public static List<Opening> openings(List<PlotRecord> plots, Random shuffle) {
        List<Opening> keepers = new ArrayList<>();
        List<List<Opening>> buildings = new ArrayList<>();
        for (PlotRecord plot : plots) {
            TreeMap<Integer, ArrayDeque<Opening>> floors = new TreeMap<>();
            for (int i = 0; i < plot.workSpots().size(); i++) {
                WorkSpot spot = plot.workSpots().get(i);
                Opening opening = new Opening(plot.id(), i);
                if (spot.role() == JobRole.SHOPKEEPER) {
                    keepers.add(opening);
                } else {
                    floors.computeIfAbsent(spot.pos().getY(), y -> new ArrayDeque<>()).add(opening);
                }
            }
            List<Opening> order = new ArrayList<>();
            while (!floors.isEmpty()) {
                Iterator<Map.Entry<Integer, ArrayDeque<Opening>>> it = floors.entrySet().iterator();
                while (it.hasNext()) {
                    ArrayDeque<Opening> floor = it.next().getValue();
                    order.add(floor.poll());
                    if (floor.isEmpty()) {
                        it.remove();
                    }
                }
            }
            if (!order.isEmpty()) {
                buildings.add(order);
            }
        }
        Collections.shuffle(keepers, shuffle);
        Collections.shuffle(buildings, shuffle);
        List<Opening> result = new ArrayList<>(keepers);
        for (int round = 0; ; round++) {
            boolean any = false;
            for (List<Opening> building : buildings) {
                if (round < building.size()) {
                    result.add(building.get(round));
                    any = true;
                }
            }
            if (!any) {
                return result;
            }
        }
    }

    /** Re-staffs a city registered before the current staffing order (once; cheap afterwards). */
    public static void update(MinecraftServer server, CityRecord city) {
        if (city.staffing() >= VERSION) {
            return;
        }
        List<Opening> openings = openings(city.plots(), new Random(city.seed() ^ 0x5DEECE66DL));
        List<Resident> employed = new ArrayList<>();
        for (Resident resident : city.residents()) {
            if (resident.hasJob()) {
                employed.add(resident);
            }
        }
        Set<Opening> wanted = new LinkedHashSet<>(openings.subList(0, Math.min(employed.size(), openings.size())));
        List<Resident> movers = new ArrayList<>();
        for (Resident resident : employed) {
            if (!wanted.remove(new Opening(resident.jobPlot(), resident.jobSpot()))) {
                movers.add(resident);
            }
        }
        Iterator<Opening> free = wanted.iterator();
        int moved = 0;
        for (Resident resident : movers) {
            if (!free.hasNext()) {
                break;
            }
            move(server, city, resident, free.next());
            moved++;
        }
        city.setStaffing(VERSION);
        LOGGER.info("Re-staffed city {}: {} of {} working residents moved to unstaffed workplaces", city.nameEn(), moved,
                employed.size());
    }

    private static void move(MinecraftServer server, CityRecord city, Resident resident, Opening opening) {
        WorkSpot old = spot(city, resident.jobPlot(), resident.jobSpot());
        WorkSpot next = spot(city, opening.plot(), opening.spot());
        city.assignJob(resident, opening.plot(), opening.spot());
        if (resident.citizen() == null || next == null) {
            return;
        }
        CitizenRecord record = CitizenManager.get(server, resident.citizen()).orElse(null);
        // Only when the citizen still works at its planned spot: a player may have given it another job.
        if (record != null && (old == null || record.workplace().map(GlobalPos::pos).filter(old.pos()::equals).isPresent())) {
            CitizenManager.setWork(server, record, GlobalPos.of(Level.OVERWORLD, next.pos()), next.role().occupation());
        }
    }

    @Nullable
    public static WorkSpot spot(CityRecord city, int plotId, int spot) {
        PlotRecord plot = city.plot(plotId);
        return plot != null && spot >= 0 && spot < plot.workSpots().size() ? plot.workSpots().get(spot) : null;
    }

    /** Number of job positions in the city. */
    public static int positions(CityRecord city) {
        int count = 0;
        for (PlotRecord plot : city.plots()) {
            count += plot.workSpots().size();
        }
        return count;
    }

    /** Number of buildings with job positions, and how many of them have no worker at all: {@code {total, empty}}. */
    public static int[] buildings(CityRecord city) {
        java.util.Set<Integer> staffedPlots = new java.util.HashSet<>();
        for (Resident resident : city.residents()) {
            if (resident.hasJob()) {
                staffedPlots.add(resident.jobPlot());
            }
        }
        int total = 0;
        int empty = 0;
        for (PlotRecord plot : city.plots()) {
            if (!plot.workSpots().isEmpty()) {
                total++;
                if (!staffedPlots.contains(plot.id())) {
                    empty++;
                }
            }
        }
        return new int[]{total, empty};
    }

    /** Number of residents with a job. */
    public static int staffed(CityRecord city) {
        int count = 0;
        for (Resident resident : city.residents()) {
            if (resident.hasJob()) {
                count++;
            }
        }
        return count;
    }
}
