package dev.livingcities.furniture;

import com.mojang.serialization.MapCodec;
import dev.livingcities.content.play.RideEntity;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.furniture.FurnitureType.Form;
import dev.livingcities.furniture.FurnitureType.Mount;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import dev.livingcities.registry.LCSounds;
import net.minecraft.util.StringRepresentable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A furniture block. Its block state properties depend on the {@link FurnitureType.Form} of its type: every piece
 * has {@link #FACING} (the direction its front looks to, which is also where someone sitting on it looks), toggles
 * add {@link #LIT}, curtains and showers {@link #OPEN}, sofas {@link #SHAPE}, tall pieces {@link #HALF} and wide pieces
 * {@link #PART}.
 * <p>
 * Two-block pieces place their second block themselves (by hand or in edit mode) and break as one; only the main
 * block (lower half, foot) drops the item and holds the inventory.
 */
public class FurnitureBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty BLANK = BooleanProperty.create("blank");
    public static final IntegerProperty BOARD_WEATHER = IntegerProperty.create("weather", 0, 2);
    public static final IntegerProperty BOARD_FLYER = IntegerProperty.create("flyer", 0, 7);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<SofaShape> SHAPE = EnumProperty.create("shape", SofaShape.class);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;

    /** How a sofa piece joins its neighbours, seen by someone sitting on it. */
    public enum SofaShape implements StringRepresentable {
        SINGLE,
        /** Left end: arm rest on the left, the sofa continues to the right. */
        LEFT,
        RIGHT,
        MIDDLE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        SofaShape mirrored() {
            return switch (this) {
                case LEFT -> RIGHT;
                case RIGHT -> LEFT;
                default -> this;
            };
        }
    }

    /** The type being constructed: {@link #createBlockStateDefinition} runs inside the super constructor. */
    private static final ThreadLocal<FurnitureType> CONSTRUCTING = new ThreadLocal<>();

    protected final FurnitureType type;
    protected final String variant;
    private final MapCodec<FurnitureBlock> codec;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final Map<SofaShape, Map<Direction, VoxelShape>> sofaShapes;
    private final Map<Direction, VoxelShape> raisedLoad;
    private final Map<Direction, VoxelShape> upperShapes = new EnumMap<>(Direction.class);

    public FurnitureBlock(FurnitureType type, String variant, Properties properties) {
        super(prime(type, properties));
        CONSTRUCTING.remove();
        this.type = type;
        this.variant = variant;
        this.codec = MapCodec.unit(() -> this);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            shapes.put(direction, rotate(type.shape(), direction));
            upperShapes.put(direction, rotate(type.upperShape(), direction));
        }
        raisedLoad = type.id().equals("pallet_jack") ? new EnumMap<>(Direction.class) : Map.of();
        if (type.id().equals("pallet_jack")) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                raisedLoad.put(side, Shapes.or(shapes.get(side), rotate(Block.box(1.5, 12, 4, 14.5, 14, 14.25), side)));
            }
        }
        sofaShapes = type.form() == Form.CONNECT ? buildSofaShapes(type.shape()) : Map.of();
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        switch (type.form()) {
            case TOGGLE -> state = state.setValue(LIT, false);
            case CURTAIN -> state = state.setValue(OPEN, false);
            case CONNECT -> state = state.setValue(SHAPE, SofaShape.SINGLE);
            case TALL -> state = state.setValue(HALF, DoubleBlockHalf.LOWER);
            case LONG -> state = state.setValue(PART, BedPart.FOOT);
            default -> {
            }
        }
        if (type.id().equals("clothes_rack")) state = state.setValue(ClothesRack.SECTION, ClothesRack.Section.SINGLE);
        if (type.use() == FurnitureType.Use.CHALKBOARD) {
            state = state.setValue(BLANK, false);
        }
        if (type.use() == FurnitureType.Use.NOTICE) {
            state = state.setValue(BOARD_WEATHER, 0).setValue(BOARD_FLYER, 0);
        }
        if (type.id().equals("pearl_fountain") || type.id().equals("plan_easel") || type.id().equals("vacancy_kiosk") || FactoryEquipment.tall(type.id()) || type.id().equals("fuel_pump") || type.id().equals("pallet_jack")) state = state.setValue(LIT, false);
        registerDefaultState(state);
    }

    private static Properties prime(FurnitureType type, Properties properties) {
        CONSTRUCTING.set(type);
        return properties;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return codec;
    }

    public FurnitureType type() {
        return type;
    }

    public String variant() {
        return variant;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        FurnitureType constructing = CONSTRUCTING.get();
        builder.add(FACING);
        if (constructing == null) {
            return;
        }
        if (constructing.id().equals("clothes_rack")) builder.add(ClothesRack.SECTION);
        if (constructing.use() == FurnitureType.Use.CHALKBOARD) {
            builder.add(BLANK);
        }
        if (constructing.use() == FurnitureType.Use.NOTICE) {
            builder.add(BOARD_WEATHER, BOARD_FLYER);
        }
        if (constructing.id().equals("pearl_fountain") || constructing.id().equals("plan_easel") || constructing.id().equals("vacancy_kiosk") || FactoryEquipment.tall(constructing.id()) || constructing.id().equals("fuel_pump") || constructing.id().equals("pallet_jack")) builder.add(LIT);
        switch (constructing.form()) {
            case TOGGLE -> builder.add(LIT);
            case CURTAIN -> builder.add(OPEN);
            case CONNECT -> builder.add(SHAPE);
            case TALL -> builder.add(HALF);
            case LONG -> builder.add(PART);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ geometry

    /** Only the exposed ends have an armrest above the seat. Cache all four orientations. */
    private static Map<SofaShape, Map<Direction, VoxelShape>> buildSofaShapes(VoxelShape seat) {
        var result = new EnumMap<SofaShape, Map<Direction, VoxelShape>>(SofaShape.class);
        VoxelShape left = Block.box(0, 8, 1.125, 2.75, 11, 12);
        VoxelShape right = Block.box(13.25, 8, 1.125, 16, 11, 12);
        for (SofaShape section : SofaShape.values()) {
            VoxelShape shape = switch (section) {
                case SINGLE -> Shapes.or(seat, left, right);
                case LEFT -> Shapes.or(seat, left);
                case RIGHT -> Shapes.or(seat, right);
                case MIDDLE -> seat;
            };
            var views = new EnumMap<Direction, VoxelShape>(Direction.class);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                views.put(facing, rotate(shape, facing));
            }
            result.put(section, views);
        }
        return result;
    }

    /** Rotates a north-facing shape clockwise around the block centre. */
    static VoxelShape rotate(VoxelShape shape, Direction to) {
        int turns = Math.floorMod(to.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4);
        VoxelShape result = shape;
        for (int i = 0; i < turns; i++) {
            VoxelShape[] rotated = {Shapes.empty()};
            result.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    rotated[0] = Shapes.or(rotated[0], Shapes.box(1.0D - maxZ, minY, minX, 1.0D - minZ, maxY, maxX)));
            result = rotated[0];
        }
        return result;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (this instanceof BalconyFixtureBlock && state.hasProperty(LIT) && state.getValue(LIT)) return upperShapes.get(facing);
        if (type.id().equals("play_slide") && state.getValue(PART) == BedPart.HEAD) return upperShapes.get(facing);
        if ((state.hasProperty(HALF) && state.getValue(HALF) == DoubleBlockHalf.UPPER)
                || (type.id().equals("garage_wheel") && state.getValue(LIT))) {
            return upperShapes.get(facing);
        }
        if (state.hasProperty(SHAPE)) {
            return sofaShapes.get(state.getValue(SHAPE)).get(facing);
        }
        if (!raisedLoad.isEmpty() && state.getValue(LIT)) return raisedLoad.get(facing);
        return shapes.get(facing);
    }

    /** Mobs and the path finder see the shape raised to fence height (see {@link dev.livingcities.util.MobBlocking}). */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return dev.livingcities.util.MobBlocking.collision(super.getCollisionShape(state, level, pos, context), context);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return super.getCollisionShape(state, level, pos, CollisionContext.empty());
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return this.type.isPassable() || this.type.isWalkable() || this.type.id().equals("rug");
    }

    /** Whether this block of a two-block piece is the one that drops the item and stores things. */
    public static boolean isMain(BlockState state) {
        if (state.hasProperty(HALF)) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        if (state.hasProperty(PART) && state.getBlock() instanceof FurnitureBlock) {
            return state.getValue(PART) == BedPart.FOOT;
        }
        if (state.getBlock() instanceof FurnitureBedBlock) {
            return state.getValue(PART) == BedPart.HEAD;
        }
        return true;
    }

    /** The other block of a two-block piece, or {@code null} for one-block pieces. */
    @Nullable
    public static BlockPos partner(BlockState state, BlockPos pos) {
        if (ClothesRack.compact(state)) return null;
        if (state.getBlock() instanceof FurnitureBedBlock) {
            Direction head = state.getValue(FurnitureBedBlock.FACING);
            return state.getValue(PART) == BedPart.FOOT ? pos.relative(head) : pos.relative(head.getOpposite());
        }
        if (!(state.getBlock() instanceof FurnitureBlock)) {
            return null;
        }
        if (state.hasProperty(HALF)) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        }
        if (state.hasProperty(PART)) {
            Direction facing = state.getValue(FACING);
            return state.getValue(PART) == BedPart.FOOT ? pos.relative(facing.getClockWise()) : pos.relative(facing.getCounterClockWise());
        }
        return null;
    }

    /** The state of the partner block for a main block state, or {@code null} for one-block pieces. */
    @Nullable
    public static BlockState partnerState(BlockState main) {
        if (ClothesRack.compact(main)) return null;
        if (main.getBlock() instanceof FurnitureBedBlock) {
            return main.setValue(PART, main.getValue(PART) == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT);
        }
        if (main.hasProperty(HALF)) {
            return main.setValue(HALF, main.getValue(HALF) == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
        }
        if (main.hasProperty(PART)) {
            return main.setValue(PART, main.getValue(PART) == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT);
        }
        return null;
    }

    /** Position of the main block of the piece at the position. */
    public static BlockPos mainPos(BlockState state, BlockPos pos) {
        BlockPos partner = partner(state, pos);
        return partner == null || isMain(state) ? pos : partner;
    }

    /**
     * The state to place for a piece, facing {@code facing} (its front), with the block at {@code pos} being the one
     * the player aims at: the lower half, the foot of a bathtub or the foot of a bed (whose head then lies behind it).
     */
    public static BlockState placementState(Block block, Direction facing) {
        if (block instanceof FurnitureBedBlock) {
            return block.defaultBlockState().setValue(FurnitureBedBlock.FACING, facing.getOpposite()).setValue(PART, BedPart.FOOT);
        }
        return block.defaultBlockState().setValue(FACING, facing);
    }

    /** Whether a piece fits at the position (both blocks free). */
    public static boolean fits(LevelReader level, BlockPos pos, BlockState state) {
        if (!supported(level, pos, state)) return false;
        if (!level.getBlockState(pos).canBeReplaced() || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        BlockPos partner = partner(state, pos);
        return partner == null || (!level.isOutsideBuildHeight(partner) && level.getBlockState(partner).canBeReplaced());
    }

    /** Places a whole piece (edit mode, world generation helpers). */
    public static void placeFull(Level level, BlockPos pos, BlockState state) {
        BlockState main = ClothesRack.joined(level, pos, state);
        if (main.getBlock() instanceof FurnitureBlock furniture && furniture.type.form() == Form.CONNECT) {
            main = main.setValue(SHAPE, connect(level, pos, main.getValue(FACING)));
        }
        level.setBlock(pos, main, Block.UPDATE_ALL);
        BlockPos partner = partner(main, pos);
        BlockState partnerState = partnerState(main);
        if (partner != null && partnerState != null) {
            level.setBlock(partner, partnerState, Block.UPDATE_ALL);
        }
    }

    /** Removes a whole piece without drops (edit mode). */
    public static void removeFull(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockPos partner = partner(state, pos);
        if (partner != null && level.getBlockState(partner).is(state.getBlock())) {
            level.setBlock(partner, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    // ------------------------------------------------------------------------------------------------ placement

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (type.mount() == Mount.WALL && context.getClickedFace().getAxis().isHorizontal()) {
            facing = context.getClickedFace();
        }
        if (type.id().equals("clothes_rack")) facing = ClothesRack.facing(context, this, facing);
        BlockState state = defaultBlockState().setValue(FACING, facing);
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        BlockPos partner = partner(state, pos);
        if (partner != null && (level.isOutsideBuildHeight(partner) || !level.getBlockState(partner).canBeReplaced(context))) {
            return null;
        }
        if (type.form() == Form.CONNECT) {
            state = state.setValue(SHAPE, connect(level, pos, facing));
        }
        return ClothesRack.joined(level, pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BlockPos partner = partner(state, pos);
        BlockState partnerState = partnerState(state);
        if (!level.isClientSide() && partner != null && partnerState != null) {
            level.setBlock(partner, partnerState, Block.UPDATE_ALL);
        }
    }

    /** Wall fixtures hang by their rear plates, even when placed through home editing. */
    public static boolean supported(LevelReader level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof FurnitureBlock piece)) return true;
        String id = piece.type.id();
        if (!EntryEquipment.wall(id) && !FactoryEquipment.control(id) && !id.equals("tool_board") && !id.equals("quiet_sign")) return true;
        Direction front = state.getValue(FACING);
        BlockPos wall = pos.relative(front.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, front);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return supported(level, pos, state) && super.canSurvive(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockPos partner = partner(state, pos);
        if (direction == state.getValue(FACING).getOpposite() && !supported(level, pos, state)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (partner != null && partner.equals(neighborPos)) {
            BlockState expected = partnerState(state);
            if (!neighborState.is(this) || expected == null || !samePiece(neighborState, expected)) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        if (state.hasProperty(ClothesRack.SECTION)) {
            if (ClothesRack.compact(state)) {
                if (direction == Direction.UP && neighborState.isAir()) level.scheduleTick(pos, this, 1);
                return state;
            }
            // The base owns the joint. Updating it also repairs the upper rail in edit mode.
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
                if (direction == Direction.DOWN) return state.setValue(ClothesRack.SECTION, neighborState.getValue(ClothesRack.SECTION));
                return state;
            }
            if (direction.getAxis().isHorizontal()) return ClothesRack.joined(level, pos, state);
        }
        if (type.form() == Form.CONNECT && direction.getAxis().isHorizontal()) {
            return state.setValue(SHAPE, connect(level, pos, state.getValue(FACING)));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    private static boolean samePiece(BlockState actual, BlockState expected) {
        if (actual.getValue(FACING) != expected.getValue(FACING)) {
            return false;
        }
        if (expected.hasProperty(HALF)) {
            return actual.getValue(HALF) == expected.getValue(HALF);
        }
        return !expected.hasProperty(PART) || actual.getValue(PART) == expected.getValue(PART);
    }

    /** Shape of a sofa piece from its neighbours (sofas facing the same way join). */
    public static SofaShape connect(BlockGetter level, BlockPos pos, Direction facing) {
        boolean left = joins(level.getBlockState(pos.relative(facing.getCounterClockWise())), facing);
        boolean right = joins(level.getBlockState(pos.relative(facing.getClockWise())), facing);
        if (left && right) {
            return SofaShape.MIDDLE;
        }
        if (right) {
            return SofaShape.LEFT;
        }
        return left ? SofaShape.RIGHT : SofaShape.SINGLE;
    }

    private static boolean joins(BlockState state, Direction facing) {
        return state.getBlock() instanceof FurnitureBlock furniture && furniture.type.form() == Form.CONNECT
                && state.getValue(FACING) == facing;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Creative players break the main block through its partner without a drop (as with doors).
        if (!level.isClientSide() && player.isCreative() && !isMain(state)) {
            BlockPos main = partner(state, pos);
            BlockState mainState = main == null ? null : level.getBlockState(main);
            if (mainState != null && mainState.is(this)) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, main, Block.getId(mainState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        BlockState result = state.rotate(mirror.getRotation(state.getValue(FACING)));
        if (result.hasProperty(ClothesRack.SECTION)) {
            result = result.setValue(ClothesRack.SECTION, result.getValue(ClothesRack.SECTION).mirrored());
        }
        // Mirroring swaps left and right: sofa ends and the two blocks of a bathtub trade places.
        if (result.hasProperty(SHAPE)) {
            result = result.setValue(SHAPE, result.getValue(SHAPE).mirrored());
        }
        if (result.hasProperty(PART)) {
            result = result.setValue(PART, result.getValue(PART) == BedPart.FOOT ? BedPart.HEAD : BedPart.FOOT);
        }
        return result;
    }

    // ------------------------------------------------------------------------------------------------ bouncing

    /** Trampolines: no fall damage unless the entity is sneaking (which also stops the bounce). */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (type.isBouncy() && !entity.isSuppressingBounce()) {
            entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
            return;
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!type.id().equals("play_slide") || !(entity instanceof Player player) || player.isShiftKeyDown()
                || player.isPassenger() || player.isSpectator()) return;
        Direction downhill = state.getValue(FACING).getCounterClockWise();
        Vec3 motion = player.getDeltaMovement();
        double speed = motion.x * downhill.getStepX() + motion.z * downhill.getStepZ();
        if (speed < .18 && speed > -.08) {
            double push = Math.min(.09, .18 - speed);
            player.setDeltaMovement(motion.add(downhill.getStepX()*push, 0, downhill.getStepZ()*push));
            if (state.getValue(PART) == BedPart.HEAD && speed < .015 && !level.isClientSide() && !level.getBlockTicks().hasScheduledTick(pos, this)) {
                LCSounds.SLIDE_GLIDE.play(level, pos, .33F);
                level.scheduleTick(pos, this, 20);
            }
        }
    }

    /** Trampolines throw a landing entity back up a little higher than it fell (capped), like a strong slime block. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        if (type.isBouncy() && !entity.isSuppressingBounce()) {
            Vec3 motion = entity.getDeltaMovement();
            if (motion.y < -0.2) {
                entity.setDeltaMovement(motion.x, Math.min(1.4, -motion.y * 1.1), motion.z);
                return;
            }
        }
        super.updateEntityAfterFallOn(level, entity);
    }

    // ------------------------------------------------------------------------------------------------ use

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (EntryEquipment.endpoint(type.id())) {
            if (level instanceof ServerLevel server) EntryEquipment.use(server, pos, state, player, type.id());
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (type.id().equals("play_spinner")) return RideEntity.board(level, pos, player, true);
        if (type.id().equals("pearl_fountain")) {
            if (level instanceof ServerLevel server && !player.isSpectator()) {
                GardenEquipment.switchWater(server, pos, state, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (EstateEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                EstateEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (CivicEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                CivicEquipment.use(server, pos, state, visitor, type.id(), hitResult);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (FactoryEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                FactoryEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (DepotEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                DepotEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (HotelEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                HotelEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (ForecourtEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                ForecourtEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (BankEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                BankEquipment.use(server, pos, state, visitor, type.id());
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (FireEquipment.handles(type.id())) {
            if (level instanceof ServerLevel server) FireEquipment.use(type.id(), server, pos, state, player);
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (type.id().equals("police_terminal")) {
            if (level instanceof ServerLevel server) {
                PoliceEquipment.check(server, pos, state, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (SchoolEquipment.handles(type)) {
            if (level instanceof ServerLevel server) {
                SchoolEquipment.use(type, state, server, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        switch (type.form()) {
            case TOGGLE -> {
                if (!level.isClientSide()) {
                    boolean lit = !state.getValue(LIT);
                    level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
                    FurnitureSounds.power(type.id(), lit).play(level, pos, 0.42F);
                    if (level instanceof ServerLevel server) {
                        if (lit && type.id().equals("patrol_radio") && player instanceof ServerPlayer listener) {
                            PoliceEquipment.dispatch(listener);
                        }
                        FurnitureUses.switched(type, this, server, pos, lit);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            case CURTAIN -> {
                if (!level.isClientSide()) {
                    level.setBlock(pos, state.setValue(OPEN, !state.getValue(OPEN)), Block.UPDATE_ALL);
                    LCSounds.CURTAIN.play(level, pos, 0.43F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            default -> {
            }
        }
        if (type.isSeat() && !player.isShiftKeyDown() && !player.isPassenger()) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            return SeatEntity.sit(level, pos, player) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return FurnitureUses.use(type, this, state, level, pos, player, hitResult);
    }

    /** Held items with a meaning for the piece: raw food on a stove, an empty bucket at a sink (Stage 13). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        var category = EstateEquipment.category(type.id());
        if (category != null && stack.is(net.minecraft.world.item.Items.PAPER)) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                EstateEquipment.print(server, pos, state, visitor, hand, category);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (type.id().equals("office_stamp") && stack.is(net.minecraft.world.item.Items.PAPER)) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer visitor) {
                CivicEquipment.print(server, pos, state, visitor, hand);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        ItemInteractionResult result = FurnitureUses.useItem(type, stack, state, level, pos, player, hand);
        return result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                ? super.useItemOn(stack, state, level, pos, player, hand, hitResult) : result;
    }

    // ------------------------------------------------------------------------------------------------ working pieces

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this) && level instanceof ServerLevel server) {
            if (EntryEquipment.endpoint(type.id()) && state.getValue(LIT)) server.scheduleTick(pos, this, 1);
            if ((EstateEquipment.handles(type.id()) || CivicEquipment.handles(type.id()) || FactoryEquipment.momentary(type.id()) || DepotEquipment.pulse(type.id()) || type.id().equals("hotel_bell") || ForecourtEquipment.momentary(type.id())) && state.getValue(LIT))
                server.scheduleTick(pos, this, 1);
            if (type.id().equals("fire_dispatch")) server.scheduleTick(pos, this, 1);
            if ((FireEquipment.momentary(type.id()) || BankEquipment.handles(type.id())) && state.getValue(LIT)) server.scheduleTick(pos, this, 1);
        }
        if (type.use() == FurnitureType.Use.SCHOOL_BELL && !oldState.is(this) && level instanceof ServerLevel server) {
            server.scheduleTick(pos, this, SchoolEquipment.INTERVAL);
        }
        if (type.use() == FurnitureType.Use.NOTICE && !oldState.is(this) && level instanceof ServerLevel server) {
            server.scheduleTick(pos, this, 1);
        }
        if (!level.isClientSide() && type.hasWarmth() && state.hasProperty(LIT) && state.getValue(LIT)
                && !(oldState.is(this) && oldState.getValue(LIT))) {
            level.scheduleTick(pos, this, FurnitureUses.WARMTH_INTERVAL);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide() && type.use() == FurnitureType.Use.MUSIC && state.hasProperty(LIT) && state.getValue(LIT)
                && !(newState.is(this) && newState.getValue(LIT))) {
            level.levelEvent(net.minecraft.world.level.block.LevelEvent.SOUND_STOP_JUKEBOX_SONG, pos, 0);
        }
        if (type.id().equals("play_spinner") && !level.isClientSide() && !newState.is(this)) RideEntity.release(level, pos);
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (type.id().equals("fire_alarm") && !newState.is(this) && state.getValue(LIT) && level instanceof ServerLevel server) {
            FireEquipment.syncConsoles(server, pos);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ClothesRack.compact(state)) {
            ClothesRack.upgrade(level, pos);
            return;
        }
        if (EntryEquipment.endpoint(type.id())) {
            EntryEquipment.reset(level, pos, state);
            return;
        }
        if (type.id().equals("play_spinner") && state.getValue(LIT)) {
            RideEntity.checkAnchor(level, pos, state);
            return;
        }
        if (type.use() == FurnitureType.Use.SCHOOL_BELL) {
            SchoolEquipment.tick(state, level, pos);
            return;
        }
        if (type.use() == FurnitureType.Use.NOTICE) {
            FurnitureUses.syncNoticeBoard(level, pos, state);
            level.scheduleTick(pos, this, 100);
            return;
        }
        if (type.id().equals("fire_dispatch")) {
            FireEquipment.refresh(level, pos);
        } else if (EstateEquipment.handles(type.id()) || CivicEquipment.handles(type.id()) || FactoryEquipment.momentary(type.id()) || ForecourtEquipment.momentary(type.id())) {
            ForecourtEquipment.reset(level, pos, state);
        } else if (DepotEquipment.pulse(type.id()) || type.id().equals("hotel_bell") || BankEquipment.handles(type.id())) {
            if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        } else if (FireEquipment.momentary(type.id())) {
            FireEquipment.set(level, pos, false);
        } else {
            FurnitureUses.tick(type, this, state, level, pos);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (type.id().equals("pearl_fountain") || type.id().equals("blossom_tree")) {
            GardenEquipment.animate(type.id(), state, level, pos, random);
            return;
        }
        FurnitureUses.animate(type, state, level, pos, random);
    }

    @Override
    public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        return type.enchantPower();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(type.category().translationKey()).withStyle(ChatFormatting.DARK_AQUA));
        if (type.isSeat()) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_SEAT).withStyle(ChatFormatting.GRAY));
        }
        if (type.id().startsWith("engine_")) {
            tooltip.add(Component.translatable("tooltip.livingcities.engine_module").withStyle(ChatFormatting.GRAY));
        }
        if ((this instanceof BalconyFixtureBlock && (type.form() == Form.TOGGLE || type.id().equals("rain_shoe")))
                || EntryEquipment.endpoint(type.id())
                || type.id().equals("play_spinner") || type.id().equals("play_slide") || type.id().equals("pearl_fountain") || EstateEquipment.handles(type.id()) || CivicEquipment.handles(type.id()) || FactoryEquipment.handles(type.id()) || DepotEquipment.handles(type.id()) || HotelEquipment.handles(type.id()) || type.id().equals("hotel_door") || ForecourtEquipment.handles(type.id()) || BankEquipment.handles(type.id()) || FireEquipment.handles(type.id())
                || type.id().equals("police_terminal") || type.id().equals("police_camera") || type.id().equals("patrol_radio")) {
            tooltip.add(Component.translatable("tooltip.livingcities." + type.id()).withStyle(ChatFormatting.GRAY));
        }
        if (type.form() == Form.TOGGLE && !(this instanceof BalconyFixtureBlock) && !EntryEquipment.endpoint(type.id()) && !type.id().equals("play_spinner") && type.use() != FurnitureType.Use.SCHOOL_BELL
                && !EstateEquipment.handles(type.id()) && !CivicEquipment.handles(type.id()) && !FactoryEquipment.handles(type.id()) && !DepotEquipment.handles(type.id()) && !HotelEquipment.handles(type.id()) && !ForecourtEquipment.handles(type.id()) && !BankEquipment.handles(type.id()) && !FireEquipment.handles(type.id()) && !type.id().equals("police_terminal")) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_TOGGLE).withStyle(ChatFormatting.GRAY));
        }
        if (defaultBlockState().hasProperty(OPEN) && !(this instanceof HotelDoorBlock)) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_CURTAIN).withStyle(ChatFormatting.GRAY));
        }
        if (type.hasStorage()) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_STORAGE, type.storageRows() * 9).withStyle(ChatFormatting.GRAY));
        }
        if (type.isBouncy()) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_BOUNCY).withStyle(ChatFormatting.GRAY));
        }
        if (type.light() > 0) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_LIGHT, type.light()).withStyle(ChatFormatting.GRAY));
        }
        FurnitureUses.tooltip(type, tooltip, flag);
    }

    /** Model name suffix of a state, matching the model files ({@code _on}, {@code _upper}, {@code _left}вЂ¦). */
    public static String modelSuffix(BlockState state) {
        StringBuilder suffix = new StringBuilder();
        if (ClothesRack.compact(state)) return "";
        if (state.hasProperty(ClothesRack.SECTION)) {
            suffix.append('_').append(state.getValue(ClothesRack.SECTION).getSerializedName());
        }
        if (state.hasProperty(SHAPE)) {
            suffix.append('_').append(state.getValue(SHAPE).getSerializedName());
        }
        if (state.hasProperty(HALF)) {
            suffix.append(state.getValue(HALF) == DoubleBlockHalf.LOWER ? "_lower" : "_upper");
        }
        if (state.hasProperty(PART)) {
            suffix.append(state.getValue(PART) == BedPart.FOOT ? "_foot" : "_head");
        }
        if (state.hasProperty(LIT) && state.getValue(LIT)) {
            suffix.append("_on");
        }
        if (state.hasProperty(OPEN) && state.getValue(OPEN)) {
            suffix.append("_open");
        }
        if (state.hasProperty(BLANK) && state.getValue(BLANK)) {
            suffix.append("_blank");
        }
        return suffix.toString();
    }
}
