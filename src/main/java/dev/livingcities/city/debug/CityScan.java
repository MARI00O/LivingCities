package dev.livingcities.city.debug;

import dev.livingcities.city.PlotType;
import dev.livingcities.city.gen.CityPlan;
import dev.livingcities.city.gen.CityPlanner;
import dev.livingcities.city.gen.PlotSpec;
import net.minecraft.server.level.ServerLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Development tool (command {@code /lc city scan}): plans the cities of the regions around the world origin without
 * generating chunks and lists their style, size, waterfront edges and landmark, to find test cities quickly.
 * Whether a planned city really generates also depends on the structure's biome check.
 */
public final class CityScan {
    private CityScan() {
    }

    public record Result(int regions, int cities, Path report) {
    }

    public static Result run(ServerLevel level, int radius) throws IOException {
        List<String> lines = new ArrayList<>();
        int cities = 0;
        int regions = 0;
        for (int rx = -radius; rx <= radius; rx++) {
            for (int rz = -radius; rz <= radius; rz++) {
                regions++;
                Optional<CityPlan> found = CityPlanner.plan(level, rx, rz);
                if (found.isEmpty()) {
                    continue;
                }
                cities++;
                CityPlan plan = found.get();
                String landmark = "-";
                for (PlotSpec plot : plan.plots()) {
                    if (plot.type() == PlotType.PARK && plot.floors() > 0) {
                        landmark = "plot " + plot.id() + " (" + plot.centerX() + " " + plot.centerZ() + ", " + plot.floors() + " levels)";
                    }
                }
                lines.add("region " + rx + " " + rz + ": centre " + plan.center().getX() + " " + plan.center().getY() + " "
                        + plan.center().getZ() + ", " + plan.style() + ", cells " + plan.geometry().cells() + ", genVersion "
                        + plan.geometry().genVersion() + ", water edges " + Integer.toBinaryString(plan.waterEdges())
                        + ", landmark " + landmark);
            }
        }
        Path dir = level.getServer().getServerDirectory().resolve("livingcities-debug");
        Files.createDirectories(dir);
        Path report = dir.resolve("scan.txt");
        Files.write(report, lines, StandardCharsets.UTF_8);
        return new Result(regions, cities, report);
    }
}
