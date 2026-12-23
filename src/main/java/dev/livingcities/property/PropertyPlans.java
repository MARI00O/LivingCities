package dev.livingcities.property;

import dev.livingcities.city.data.FurnitureSlot;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.city.gen.build.CorridorBuilder;
import dev.livingcities.network.s2c.PropertyPlanPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * Builds the simple top-down floor plan shown in the Real Estate screen. When the property's chunks are loaded the
 * plan is read from the blocks (walls, windows, doors, beds, furniture, yard); otherwise it is drawn from the city
 * records (outline, entrance, beds and furniture slots).
 */
public final class PropertyPlans {
    public static final byte EMPTY = 0;
    public static final byte FLOOR = 1;
    public static final byte WALL = 2;
    public static final byte DOOR = 3;
    public static final byte BED = 4;
    public static final byte FURNITURE = 5;
    public static final byte WINDOW = 6;
    public static final byte YARD = 7;
    public static final byte MAILBOX = 8;
    /** Largest plan side; bigger lots are sampled. */
    private static final int MAX_SIDE = 64;

    private PropertyPlans() {
    }

    public static PropertyPlanPayload plan(ServerLevel level, PropertyInfo info, int requestedFloor) {
        int floors = Math.max(1, info.floors());
        int floor = Math.floorMod(requestedFloor, floors);
        BoundingBox box = info.unit() != null ? info.unit().bounds() : info.plot().bounds();
        int step = Math.max(1, (Math.max(box.getXSpan(), box.getZSpan()) + MAX_SIDE - 1) / MAX_SIDE);
        int width = (box.getXSpan() + step - 1) / step;
        int depth = (box.getZSpan() + step - 1) / step;
        int y = info.entrance().getY() + floor * CorridorBuilder.FLOOR;
        byte[] cells = new byte[width * depth];
        boolean live = loaded(level, box);
        for (int row = 0; row < depth; row++) {
            for (int col = 0; col < width; col++) {
                int x = box.minX() + col * step;
                int z = box.minZ() + row * step;
                cells[row * width + col] = live ? fromWorld(level, x, y, z) : fromRecords(info, box, x, y, z);
            }
        }
        if (!live && floor == 0) {
            mark(cells, width, depth, box, step, info.entrance(), DOOR);
        }
        return new PropertyPlanPayload(info.id().toString(), floor, floors, width, depth, cells, live);
    }

    private static boolean loaded(ServerLevel level, BoundingBox box) {
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static byte fromWorld(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        if (feet.getBlock() instanceof DoorBlock || feet.getBlock() instanceof FenceGateBlock) {
            return DOOR;
        }
        if (feet.getBlock() instanceof BedBlock) {
            return BED;
        }
        if (feet.getBlock() instanceof MailboxBlock) {
            return MAILBOX;
        }
        if (isWindow(head) || isWindow(feet)) {
            return WINDOW;
        }
        if (feet.isCollisionShapeFullBlock(level, pos) && head.isCollisionShapeFullBlock(level, pos.above())) {
            return WALL;
        }
        if (feet.isCollisionShapeFullBlock(level, pos) || !feet.getCollisionShape(level, pos).isEmpty()) {
            return head.isAir() && feet.is(BlockTags.FENCES) ? WALL : FURNITURE;
        }
        BlockState below = level.getBlockState(pos.below());
        if (below.isAir()) {
            return EMPTY;
        }
        return roofed(level, pos) ? FLOOR : YARD;
    }

    private static boolean isWindow(BlockState state) {
        return state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof StainedGlassBlock
                || state.getBlock() instanceof IronBarsBlock || state.is(BlockTags.IMPERMEABLE);
    }

    /** Whether something solid is overhead within a few blocks (inside a building rather than in the yard). */
    private static boolean roofed(ServerLevel level, BlockPos pos) {
        for (int dy = 1; dy <= CorridorBuilder.FLOOR + 1; dy++) {
            if (!level.getBlockState(pos.above(dy)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static byte fromRecords(PropertyInfo info, BoundingBox box, int x, int y, int z) {
        UnitRecord unit = info.unit();
        List<BlockPos> beds = unit != null ? unit.beds() : info.plot().beds();
        for (BlockPos bed : beds) {
            if (bed.getX() == x && bed.getZ() == z && Math.abs(bed.getY() - y) <= 1) {
                return BED;
            }
        }
        List<FurnitureSlot> furniture = unit != null ? unit.furniture() : info.plot().furniture();
        for (FurnitureSlot slot : furniture) {
            if (slot.pos().getX() == x && slot.pos().getZ() == z && Math.abs(slot.pos().getY() - y) <= 1) {
                return FURNITURE;
            }
        }
        boolean edge = x == box.minX() || x == box.maxX() || z == box.minZ() || z == box.maxZ();
        if (unit != null) {
            return edge ? WALL : FLOOR;
        }
        return edge ? WALL : YARD;
    }

    private static void mark(byte[] cells, int width, int depth, BoundingBox box, int step, BlockPos pos, byte value) {
        int col = (pos.getX() - box.minX()) / step;
        int row = (pos.getZ() - box.minZ()) / step;
        if (col >= 0 && row >= 0 && col < width && row < depth) {
            cells[row * width + col] = value;
        }
    }
}
