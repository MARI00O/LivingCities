package dev.livingcities.furniture;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One kind of furniture (a sofa, a fridge, a painting…). Every {@link VariantSet variant} of a type is its own block.
 * <p>
 * Types are defined in code by {@link FurnitureCatalog}; this class only holds their settings. Shapes are given for a
 * piece facing north (front at the north side) and turned per facing by {@link FurnitureBlock}.
 */
public final class FurnitureType {
    /** How the blocks of a type behave and which block state properties they have. */
    public enum Form {
        /** One block, facing only. */
        SIMPLE,
        /** Can be switched on and off ({@code lit}): TVs, computers, lamps. */
        TOGGLE,
        /** Curtains: {@code open} or closed. */
        CURTAIN,
        /** Sofas: pieces standing side by side join into one long sofa ({@code shape}). */
        CONNECT,
        /** Two blocks high ({@code half}): wardrobes, fridges, showers. */
        TALL,
        /** Two blocks wide ({@code part}): the head stands to the right of the foot, seen from the front. */
        LONG,
        /** A real bed (two blocks long, players and citizens sleep in it). */
        BED,
        /** A full wall or floor block (wallpaper, tiles, parquet) used to renovate rooms. */
        MATERIAL
    }

    /** Where a piece is fixed. */
    public enum Mount {
        FLOOR,
        /** Hangs on a wall; faces away from the wall it was put on. */
        WALL,
        /** Hangs from the ceiling. */
        CEILING
    }

    /** Sound, hardness and best tool. */
    public enum Material {
        WOOD,
        FABRIC,
        METAL,
        STONE,
        GLASS,
        PLANT
    }

    /** What right-clicking a piece does besides sitting, switching and storage (Stage 13). */
    public enum Use {
        NONE,
        /** Opens a crafting grid (workbench). */
        CRAFT,
        /** Opens a loom (sewing machine). */
        LOOM,
        /** Opens a cartography table (drafting table). */
        CARTOGRAPHY,
        /** Cooks the raw food held in the hand (stoves, ovens; grills and fire pits only while lit). */
        COOK,
        /** Fills a held bucket or glass bottle with water. */
        WATER,
        /** A cup of coffee: Speed and Haste for a while. */
        COFFEE,
        /** A cup of tea: a short Regeneration. */
        TEA,
        /** Sells a random snack for the configured price. */
        SNACK,
        /** Sells a gumball (sweet berries) for the configured price. */
        GUMBALL,
        /** While switched on, plays one music disc song after another. */
        MUSIC,
        /** Plays a note of its {@link #instrument()}; the pitch follows where the piece is hit. */
        INSTRUMENT,
        /** Tells the time and the weekday. */
        CLOCK,
        /** Tells the day, the weekday and the days until the weekend. */
        CALENDAR,
        /** One paid arcade game: a score and a chance at an experience prize. */
        ARCADE,
        /** Throws three darts. */
        DARTS,
        /** Training that makes you hungry and gives Speed. */
        CARDIO,
        /** Training that makes you hungry and gives Strength. */
        STRENGTH,
        /** Opens a bin: everything put inside is destroyed when it is closed. */
        TRASH,
        /** Opens the existing shop counter underneath the register. */
        REGISTER,
        CHALKBOARD,
        SCHOOL_BELL,
        NOTICE

    }

    private final String id;
    private final FurnitureCategory category;
    private final VariantSet variants;
    private final Form form;
    private final Material material;
    private final long price;
    private Mount mount = Mount.FLOOR;
    private int storageRows;
    private boolean seat;
    private int light;
    private boolean passable;
    private boolean bouncy;
    private Use use = Use.NONE;
    private net.minecraft.world.level.block.state.properties.NoteBlockInstrument instrument =
            net.minecraft.world.level.block.state.properties.NoteBlockInstrument.HARP;
    private float enchantPower;
    private boolean warmth;
    private boolean walkable;
    private VoxelShape shape = Shapes.block();
    private VoxelShape upperShape = Shapes.block();

    FurnitureType(String id, FurnitureCategory category, VariantSet variants, Form form, Material material, long price) {
        this.id = id;
        this.category = category;
        this.variants = variants;
        this.form = form;
        this.material = material;
        this.price = price;
    }

    // ------------------------------------------------------------------------------------------------ setup

    FurnitureType mount(Mount mount) {
        this.mount = mount;
        return this;
    }

    /** Gives the piece a chest-like inventory with the given rows of 9 slots. */
    FurnitureType storage(int rows) {
        this.storageRows = rows;
        return this;
    }

    /** Players (empty hand) and citizens can sit on it. */
    FurnitureType seat() {
        this.seat = true;
        return this;
    }

    /** Light level; for {@link Form#TOGGLE} only while switched on. */
    FurnitureType light(int light) {
        this.light = light;
        return this;
    }

    /** No collision (curtains). */
    FurnitureType passable() {
        this.passable = true;
        return this;
    }

    /** Entities landing on it bounce back up and take no fall damage (trampolines). */
    FurnitureType bouncy() {
        this.bouncy = true;
        return this;
    }

    /** What the piece does when used (Stage 13). */
    FurnitureType use(Use use) {
        this.use = use;
        return this;
    }

    /** An {@link Use#INSTRUMENT} with the sound of a note block instrument. */
    FurnitureType instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument instrument) {
        this.use = Use.INSTRUMENT;
        this.instrument = instrument;
        return this;
    }

    /** Powers a nearby enchanting table like a bookshelf (per block of the piece). */
    FurnitureType enchantPower(float power) {
        this.enchantPower = power;
        return this;
    }

    /** While switched on, warms players nearby: thaws freezing and heals slowly (fireplaces, fire pits). */
    FurnitureType warmth() {
        this.warmth = true;
        return this;
    }

    /** Flat piece citizens walk over (rugs and mats). */
    FurnitureType walkable() {
        this.walkable = true;
        return this;
    }

    /** Shape of a north-facing piece from boxes in pixels ({@code x1, y1, z1, x2, y2, z2, ...}). */
    FurnitureType shape(double... boxes) {
        this.shape = boxes(boxes);
        return this;
    }

    /** Shape of the upper block of a {@link Form#TALL} piece (pixels relative to that block). */
    FurnitureType upper(double... boxes) {
        this.upperShape = boxes(boxes);
        return this;
    }

    private static VoxelShape boxes(double... values) {
        if (values.length % 6 != 0) {
            throw new IllegalArgumentException("Shape needs 6 values per box");
        }
        VoxelShape result = Shapes.empty();
        for (int i = 0; i < values.length; i += 6) {
            result = Shapes.or(result, Block.box(values[i], values[i + 1], values[i + 2], values[i + 3], values[i + 4], values[i + 5]));
        }
        return result;
    }

    // ------------------------------------------------------------------------------------------------ queries

    public String id() {
        return id;
    }

    public FurnitureCategory category() {
        return category;
    }

    public VariantSet variants() {
        return variants;
    }

    public Form form() {
        return form;
    }

    public Mount mount() {
        return mount;
    }

    public Material material() {
        return material;
    }

    /** Store price of one piece, in cents (before the configured multiplier). */
    public long price() {
        return price;
    }

    public int storageRows() {
        return storageRows;
    }

    public boolean hasStorage() {
        return storageRows > 0;
    }

    public boolean isSeat() {
        return seat;
    }

    public int light() {
        return light;
    }

    public boolean isPassable() {
        return passable;
    }

    public boolean isBouncy() {
        return bouncy;
    }

    public Use use() {
        return use;
    }

    public net.minecraft.world.level.block.state.properties.NoteBlockInstrument instrument() {
        return instrument;
    }

    public float enchantPower() {
        return enchantPower;
    }

    public boolean hasWarmth() {
        return warmth;
    }

    public boolean isWalkable() {
        return walkable;
    }

    public VoxelShape shape() {
        return shape;
    }

    public VoxelShape upperShape() {
        return upperShape;
    }

    /** Takes two blocks (tall, long or a bed). */
    public boolean multiBlock() {
        return form == Form.TALL || form == Form.LONG || form == Form.BED;
    }

    /** Block id of a variant: the type id, or {@code <type>_<variant>} for types with several variants. */
    public String blockId(String variant) {
        return variants.single() ? id : id + "_" + variant;
    }

    /** Translation key of the type name (the variant adjective is added separately). */
    public String nameKey() {
        return "furniture.livingcities.type." + id;
    }
}
