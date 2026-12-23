package dev.livingcities.property;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.UnitType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Every property of every generated city, derived from the saved city plans (houses, apartments, business plots and
 * offices), with prices and lookups by position. Built lazily per city and cached; plot and unit layouts never change
 * after generation. Server thread only.
 */
public final class PropertyCatalog {
    /** Blocks below the plot's ground layer that still belong to the plot (cellars). */
    public static final int DEPTH_BELOW = 8;
    /** Blocks above the roof that still belong to the plot (roof terraces, extra storeys). */
    public static final int HEIGHT_ABOVE = 16;

    private static final Map<ResourceLocation, CityCatalog> CACHE = new HashMap<>();

    private PropertyCatalog() {
    }

    /** The properties of one city. */
    public static final class CityCatalog {
        private final CityRecord city;
        private final List<PropertyInfo> all;
        private final Map<PropertyId, PropertyInfo> byId = new HashMap<>();
        private final Map<Integer, List<PropertyInfo>> byPlot = new HashMap<>();

        private CityCatalog(CityRecord city, List<PropertyInfo> all) {
            this.city = city;
            this.all = List.copyOf(all);
            for (PropertyInfo info : all) {
                byId.put(info.id(), info);
                byPlot.computeIfAbsent(info.plot().id(), id -> new ArrayList<>()).add(info);
            }
        }

        public CityRecord city() {
            return city;
        }

        public List<PropertyInfo> all() {
            return all;
        }

        @Nullable
        public PropertyInfo get(PropertyId id) {
            return byId.get(id);
        }

        /** Properties on one plot: the plot itself, or the apartments and offices of its building. */
        public List<PropertyInfo> onPlot(int plot) {
            return byPlot.getOrDefault(plot, List.of());
        }
    }

    /** Forgets cached catalogs (server stop). */
    public static void clear() {
        CACHE.clear();
    }

    public static CityCatalog of(CityRecord city) {
        CityCatalog cached = CACHE.get(city.id());
        if (cached != null && cached.city == city) {
            return cached;
        }
        CityCatalog built = build(city);
        CACHE.put(city.id(), built);
        return built;
    }

    @Nullable
    public static PropertyInfo get(MinecraftServer server, PropertyId id) {
        CityRecord city = CityRegistry.get(server, id.city());
        return city == null ? null : of(city).get(id);
    }

    /** The property containing the position: an apartment or office there, else the house or business plot. */
    public static Optional<PropertyInfo> at(ServerLevel level, BlockPos pos) {
        Optional<CityRecord> city = CityRegistry.cityAt(level, pos);
        if (city.isEmpty()) {
            return Optional.empty();
        }
        Optional<PlotRecord> plot = city.get().plotAt(pos.getX(), pos.getZ());
        if (plot.isEmpty()) {
            return Optional.empty();
        }
        for (PropertyInfo info : of(city.get()).onPlot(plot.get().id())) {
            if (info.area().isInside(pos)) {
                return Optional.of(info);
            }
        }
        return Optional.empty();
    }

    /** The city building (a plot with a building, not an open space) at the position, if any. */
    public static Optional<PlotRecord> buildingAt(ServerLevel level, BlockPos pos) {
        Optional<CityRecord> city = CityRegistry.cityAt(level, pos);
        if (city.isEmpty()) {
            return Optional.empty();
        }
        return city.get().plotAt(pos.getX(), pos.getZ())
                .filter(plot -> plot.type().isBuilding())
                .filter(plot -> pos.getY() >= plot.bounds().minY() - DEPTH_BELOW
                        && pos.getY() <= plot.bounds().maxY() + HEIGHT_ABOVE);
    }

    // ------------------------------------------------------------------------------------------------ prices

    /** Purchase price in cents, rounded to whole $50. */
    public static long price(PropertyInfo info) {
        LCGameplayConfig.Property config = LCGameplayConfig.PROPERTY;
        long perBlock = switch (info.kind()) {
            case HOUSE -> config.housePricePerBlock.get();
            case APARTMENT -> config.apartmentPricePerBlock.get();
            case BUSINESS -> config.businessPricePerBlock.get();
        };
        double floors = 1.0D + Math.max(0, info.floors() - 1) * config.extraFloorPercent.get() / 100.0D;
        double value = (double) perBlock * Math.max(1, info.size()) * floors * districtMultiplier(info.district())
                * config.priceMultiplier.get();
        long rounded = Math.round(value / 5_000.0D) * 5_000L;
        return Math.max(10_000L, Math.min(rounded, 1_000_000_000_000L));
    }

    /** Rent per in-game day in cents, rounded to whole dollars. */
    public static long dailyRent(PropertyInfo info) {
        double value = price(info) * LCGameplayConfig.PROPERTY.dailyRentPercent.get() / 100.0D;
        return Math.max(100L, Math.round(value / 100.0D) * 100L);
    }

    /** What the city pays back for a property bought for {@code paid} cents. */
    public static long sellBackPrice(long paid) {
        return Math.round(paid * LCGameplayConfig.PROPERTY.sellBackPercent.get() / 100.0D);
    }

    public static double districtMultiplier(District district) {
        LCGameplayConfig.Property config = LCGameplayConfig.PROPERTY;
        return switch (district) {
            case DOWNTOWN -> config.downtownMultiplier.get();
            case COMMERCIAL -> config.commercialMultiplier.get();
            case RESIDENTIAL -> config.residentialMultiplier.get();
            case INDUSTRIAL -> config.industrialMultiplier.get();
            case PUBLIC -> config.publicMultiplier.get();
        };
    }

    // ------------------------------------------------------------------------------------------------ building

    /** Whole-plot business types (their shop keeps working with its city staff). */
    public static boolean isBusinessPlot(PlotType type) {
        return type == PlotType.SHOP || type == PlotType.CAFE || type == PlotType.GAS_STATION;
    }

    private static CityCatalog build(CityRecord city) {
        Set<Long> homes = new HashSet<>();
        for (Resident resident : city.residents()) {
            homes.add(homeKey(resident.homePlot(), resident.homeUnit()));
        }
        List<PropertyInfo> list = new ArrayList<>();
        for (PlotRecord plot : city.plots()) {
            if (!plot.type().isBuilding()) {
                continue;
            }
            BoundingBox b = plot.bounds();
            BoundingBox plotArea = new BoundingBox(b.minX(), b.minY() - DEPTH_BELOW, b.minZ(), b.maxX(), b.maxY() + HEIGHT_ABOVE, b.maxZ());
            BlockPos plotEntrance = plot.entrances().isEmpty() ? b.getCenter() : plot.entrances().get(0);
            int lot = b.getXSpan() * b.getZSpan();
            if (plot.type().isHouse()) {
                list.add(new PropertyInfo(new PropertyId(city.id(), plot.id(), -1), PropertyKind.HOUSE, city, plot, null,
                        plotArea, plotEntrance, Math.max(1, plot.floors()), 0, lot, plot.beds().size(),
                        homes.contains(homeKey(plot.id(), -1))));
                continue;
            }
            if (isBusinessPlot(plot.type())) {
                list.add(new PropertyInfo(new PropertyId(city.id(), plot.id(), -1), PropertyKind.BUSINESS, city, plot, null,
                        plotArea, plotEntrance, Math.max(1, plot.floors()), 0, lot, plot.beds().size(), false));
                continue;
            }
            for (UnitRecord unit : plot.units()) {
                PropertyKind kind = unit.type() == UnitType.APARTMENT ? PropertyKind.APARTMENT
                        : unit.type() == UnitType.OFFICE ? PropertyKind.BUSINESS : null;
                if (kind == null) {
                    continue;
                }
                BoundingBox u = unit.bounds();
                int size = Math.max(1, (u.getXSpan() - 2) * (u.getZSpan() - 2));
                list.add(new PropertyInfo(new PropertyId(city.id(), plot.id(), unit.id()), kind, city, plot, unit, u,
                        unit.entrance(), 1, unit.floor(), size, unit.beds().size(),
                        kind == PropertyKind.APARTMENT && homes.contains(homeKey(plot.id(), unit.id()))));
            }
        }
        return new CityCatalog(city, list);
    }

    private static long homeKey(int plot, int unit) {
        return ((long) plot << 32) | (unit & 0xFFFFFFFFL);
    }
}
