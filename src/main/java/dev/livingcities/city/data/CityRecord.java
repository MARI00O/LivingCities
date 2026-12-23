package dev.livingcities.city.data;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.social.CityRef;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A generated city as saved with the world: identity and name, where it is, its street grid and districts, every
 * plot (buildings, apartments, furniture slots, work spots) and its planned residents.
 */
public final class CityRecord {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final ResourceLocation id;
    private final int number;
    private final int regionX;
    private final int regionZ;
    private final String nameEn;
    private final String nameRu;
    private final CityStyle style;
    private final BoundingBox bounds;
    private final int baseY;
    private final long seed;
    private final int genVersion;
    private final int maxFloors;
    private final long createdDay;
    private final BlockPos center;
    private final int gridOriginX;
    private final int gridOriginZ;
    private final int cells;
    private final int pitch;
    private final int streetWidth;
    private final byte[] districts;
    private final List<PlotRecord> plots;
    private final List<Resident> residents;
    /** Version of the job assignment of the residents (see {@code CityStaffing}); 0 = assigned by stage 5. */
    private int staffing;
    /** Plot ids per city cell, built on demand. */
    @Nullable
    private List<int[]> cellPlots;
    @Nullable
    private SavedData owner;

    public CityRecord(ResourceLocation id, int number, int regionX, int regionZ, String nameEn, String nameRu,
                      CityStyle style, BoundingBox bounds, int baseY, long seed, int genVersion, int maxFloors, long createdDay,
                      BlockPos center, int gridOriginX, int gridOriginZ, int cells, int pitch, int streetWidth,
                      byte[] districts, List<PlotRecord> plots, List<Resident> residents) {
        this.id = id;
        this.number = number;
        this.regionX = regionX;
        this.regionZ = regionZ;
        this.nameEn = nameEn;
        this.nameRu = nameRu;
        this.style = style;
        this.bounds = bounds;
        this.baseY = baseY;
        this.seed = seed;
        this.genVersion = genVersion;
        this.maxFloors = maxFloors;
        this.createdDay = createdDay;
        this.center = center;
        this.gridOriginX = gridOriginX;
        this.gridOriginZ = gridOriginZ;
        this.cells = cells;
        this.pitch = pitch;
        this.streetWidth = streetWidth;
        this.districts = districts;
        this.plots = List.copyOf(plots);
        this.residents = new ArrayList<>(residents);
    }

    /** Id used for generated cities: {@code livingcities:city_<regionX>_<regionZ>}. */
    public static ResourceLocation idFor(int regionX, int regionZ) {
        return LivingCities.id(String.format(Locale.ROOT, "city_%d_%d", regionX, regionZ));
    }

    void attach(SavedData owner) {
        this.owner = owner;
    }

    private void changed() {
        if (owner != null) {
            owner.setDirty();
        }
    }

    // ------------------------------------------------------------------------------------------------ identity

    public ResourceLocation id() {
        return id;
    }

    public CityRef ref() {
        return new CityRef(id);
    }

    /** 1-based number in order of discovery, used by commands. */
    public int number() {
        return number;
    }

    public int regionX() {
        return regionX;
    }

    public int regionZ() {
        return regionZ;
    }

    public String nameEn() {
        return nameEn;
    }

    public String nameRu() {
        return nameRu;
    }

    /** The name in a Minecraft language code ({@code ru_ru} and other Russian variants get the Russian name). */
    public String name(String language) {
        return language != null && language.toLowerCase(Locale.ROOT).startsWith("ru") ? nameRu : nameEn;
    }

    public CityStyle style() {
        return style;
    }

    // ------------------------------------------------------------------------------------------------ geometry

    /** Street grid bounds; y spans the ground layer to the tallest roof. */
    public BoundingBox bounds() {
        return bounds;
    }

    public boolean contains(int x, int z) {
        return x >= bounds.minX() && x <= bounds.maxX() && z >= bounds.minZ() && z <= bounds.maxZ();
    }

    /** Height of the city's ground layer (streets and floors stand on it). */
    public int baseY() {
        return baseY;
    }

    public long seed() {
        return seed;
    }

    public int genVersion() {
        return genVersion;
    }

    /** Floor limit the city was planned with (it keeps it when the config changes). */
    public int maxFloors() {
        return maxFloors;
    }

    public long createdDay() {
        return createdDay;
    }

    /** A safe standing spot on the central square. */
    public BlockPos center() {
        return center;
    }

    /** Side length of the city's street grid in blocks. */
    public int size() {
        return bounds.getXSpan();
    }

    public int gridOriginX() {
        return gridOriginX;
    }

    public int gridOriginZ() {
        return gridOriginZ;
    }

    public int pitch() {
        return pitch;
    }

    public int streetWidth() {
        return streetWidth;
    }

    public int cells() {
        return cells;
    }

    /** District of the city block at the position, or empty on streets and outside the city. */
    public Optional<District> districtAt(int x, int z) {
        int cell = cellIndex(x, z);
        if (cell < 0) {
            return Optional.empty();
        }
        District[] values = District.values();
        return Optional.of(values[Math.floorMod(districts[cell], values.length)]);
    }

    /** Number of city blocks per district. */
    public int[] districtCounts() {
        int[] counts = new int[District.values().length];
        for (byte value : districts) {
            counts[Math.floorMod(value, counts.length)]++;
        }
        return counts;
    }

    /** Index of the city cell (block between streets) containing the position, or -1 on streets and outside. */
    private int cellIndex(int x, int z) {
        int dx = x - gridOriginX;
        int dz = z - gridOriginZ;
        if (dx < 0 || dz < 0) {
            return -1;
        }
        int cx = dx / pitch;
        int cz = dz / pitch;
        if (cx >= cells || cz >= cells || dx % pitch < streetWidth || dz % pitch < streetWidth) {
            return -1;
        }
        return cz * cells + cx;
    }

    // ------------------------------------------------------------------------------------------------ plots

    public List<PlotRecord> plots() {
        return plots;
    }

    @Nullable
    public PlotRecord plot(int id) {
        return id >= 0 && id < plots.size() ? plots.get(id) : null;
    }

    /** The plot at the position, if any. */
    public Optional<PlotRecord> plotAt(int x, int z) {
        int cell = cellIndex(x, z);
        if (cell < 0) {
            return Optional.empty();
        }
        for (int plotId : cellPlots().get(cell)) {
            PlotRecord plot = plots.get(plotId);
            if (plot.contains(x, z)) {
                return Optional.of(plot);
            }
        }
        return Optional.empty();
    }

    private List<int[]> cellPlots() {
        if (cellPlots == null) {
            List<List<Integer>> lists = new ArrayList<>(cells * cells);
            for (int i = 0; i < cells * cells; i++) {
                lists.add(new ArrayList<>(4));
            }
            for (PlotRecord plot : plots) {
                BlockPos middle = plot.bounds().getCenter();
                int cell = cellIndex(middle.getX(), middle.getZ());
                if (cell >= 0) {
                    lists.get(cell).add(plot.id());
                }
            }
            List<int[]> result = new ArrayList<>(lists.size());
            for (List<Integer> list : lists) {
                result.add(list.stream().mapToInt(Integer::intValue).toArray());
            }
            cellPlots = result;
        }
        return cellPlots;
    }

    // ------------------------------------------------------------------------------------------------ residents

    public List<Resident> residents() {
        return Collections.unmodifiableList(residents);
    }

    @Nullable
    public Resident resident(int index) {
        return index >= 0 && index < residents.size() ? residents.get(index) : null;
    }

    public void assignCitizen(Resident resident, @Nullable CitizenId citizen) {
        resident.setCitizen(citizen);
        resident.setVacantSince(-1L);
        changed();
    }

    /** Version of the residents' job assignment; older cities are re-staffed once (see {@code CityStaffing}). */
    public int staffing() {
        return staffing;
    }

    public void setStaffing(int version) {
        if (staffing != version) {
            staffing = version;
            changed();
        }
    }

    /** Gives the resident another job position ({@code -1, -1} = none). */
    public void assignJob(Resident resident, int plot, int spot) {
        resident.setJob(plot, spot);
        changed();
    }

    /** The resident's citizen is gone (died or was removed); the home stays empty for a while. */
    public void vacate(Resident resident, long day) {
        resident.setCitizen(null);
        resident.setVacantSince(day);
        changed();
    }

    // ------------------------------------------------------------------------------------------------ saving

    private static final Codec<List<PlotRecord>> PLOTS_CODEC = PlotRecord.CODEC.listOf();
    private static final Codec<List<Resident>> RESIDENTS_CODEC = Resident.CODEC.listOf();

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putInt("number", number);
        tag.putInt("region_x", regionX);
        tag.putInt("region_z", regionZ);
        tag.putString("name_en", nameEn);
        tag.putString("name_ru", nameRu);
        tag.putString("style", style.getSerializedName());
        tag.putIntArray("bounds", new int[]{bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ()});
        tag.putInt("base_y", baseY);
        tag.putLong("seed", seed);
        tag.putInt("gen_version", genVersion);
        tag.putInt("max_floors", maxFloors);
        tag.putLong("created_day", createdDay);
        tag.putIntArray("center", new int[]{center.getX(), center.getY(), center.getZ()});
        tag.putIntArray("grid", new int[]{gridOriginX, gridOriginZ, cells, pitch, streetWidth});
        tag.putByteArray("districts", districts);
        PLOTS_CODEC.encodeStart(NbtOps.INSTANCE, plots)
                .resultOrPartial(error -> LOGGER.error("Cannot save plots of city {}: {}", id, error))
                .ifPresent(plotsTag -> tag.put("plots", plotsTag));
        RESIDENTS_CODEC.encodeStart(NbtOps.INSTANCE, residents)
                .resultOrPartial(error -> LOGGER.error("Cannot save residents of city {}: {}", id, error))
                .ifPresent(residentsTag -> tag.put("residents", residentsTag));
        tag.putInt("staffing", staffing);
        return tag;
    }

    @Nullable
    static CityRecord load(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        int[] b = tag.getIntArray("bounds");
        int[] c = tag.getIntArray("center");
        int[] grid = tag.getIntArray("grid");
        if (id == null || b.length != 6 || c.length != 3 || grid.length != 5) {
            LOGGER.error("Skipping unreadable city entry {}", tag.getString("id"));
            return null;
        }
        CityStyle style = CityStyle.byName(tag.getString("style"));
        List<PlotRecord> plots = tag.contains("plots", Tag.TAG_LIST)
                ? PLOTS_CODEC.parse(NbtOps.INSTANCE, tag.get("plots"))
                .resultOrPartial(error -> LOGGER.error("Unreadable plots in city {}: {}", id, error)).orElse(List.of())
                : List.of();
        List<Resident> residents = tag.contains("residents", Tag.TAG_LIST)
                ? RESIDENTS_CODEC.parse(NbtOps.INSTANCE, tag.get("residents"))
                .resultOrPartial(error -> LOGGER.error("Unreadable residents in city {}: {}", id, error)).orElse(List.of())
                : List.of();
        int cells = Math.max(1, grid[2]);
        byte[] districts = tag.getByteArray("districts");
        if (districts.length != cells * cells) {
            districts = new byte[cells * cells];
        }
        CityRecord city = new CityRecord(id, tag.getInt("number"), tag.getInt("region_x"), tag.getInt("region_z"),
                tag.getString("name_en"), tag.getString("name_ru"), style,
                new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]), tag.getInt("base_y"), tag.getLong("seed"),
                tag.getInt("gen_version"), tag.getInt("max_floors"), tag.getLong("created_day"), new BlockPos(c[0], c[1], c[2]),
                grid[0], grid[1], cells, Math.max(1, grid[3]), grid[4], districts, plots, residents);
        // Missing in saves before schema 2: the jobs were assigned by the stage 5 roster.
        city.staffing = tag.getInt("staffing");
        return city;
    }
}
