package dev.livingcities.content.street;

import com.mojang.serialization.Codec;
import dev.livingcities.furniture.FireEquipment;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import java.util.List;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Directional street furniture and modular shelter panels.
 * {@link #FACING} points to the front (towards the player who placed it).
 */
public class StreetFurnitureBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<StreetFurnitureBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Kind.CODEC.fieldOf("kind").forGetter(block -> block.kind),
            propertiesCodec()
    ).apply(instance, StreetFurnitureBlock::new));

    /** Shapes of the furniture kinds when facing north. */
    public enum Kind implements StringRepresentable {
        LAMP_POST(Block.box(6, 0, 6, 10, 16, 10)),
        STREET_LAMP(Shapes.or(Block.box(6, 0, 6, 10, 4, 10), Block.box(3, 4, 3, 13, 12, 13), Block.box(4, 12, 4, 12, 14, 12))),
        BUS_STOP_SIGN(Shapes.or(Block.box(7, 0, 7, 9, 16, 9), Block.box(2, 9, 8.5, 14, 16, 9.5))),
        SHELTER_WINDOW(Block.box(0, 0, 14, 16, 16, 16)),
        SHELTER_END(Shapes.or(Block.box(0, 0, 14, 16, 16, 16), Block.box(7, 0, 1, 9, 16, 14))),
        SHELTER_TIMETABLE(Shapes.or(Block.box(0, 0, 14, 16, 16, 16), Block.box(7, 0, 1, 9, 16, 14),
                Block.box(1, 0.5, 0, 15, 15.5, 1))),
        SHELTER_ROOF(Block.box(0, 0, 0, 16, 3, 16)),
        TRASH_BIN(Block.box(2.5, 0, 2.5, 13.5, 15, 13.5)),
        FIRE_HYDRANT(Shapes.or(Block.box(4, 0, 4, 12, 2, 12), Block.box(5, 2, 5, 11, 14, 11), Block.box(3, 6, 6, 13, 10, 10), Block.box(6, 6, 3, 10, 10, 5)));

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        Kind(VoxelShape north) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                shapes.put(direction, rotate(north, direction));
            }
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Kind kind;

    public StreetFurnitureBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind != Kind.FIRE_HYDRANT) return super.useWithoutItem(state, level, pos, player, hit);
        if (level instanceof ServerLevel server) FireEquipment.hydrant(server, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (kind == Kind.FIRE_HYDRANT) tooltip.add(Component.translatable("tooltip.livingcities.fire_hydrant"));
    }

    public Kind kind() {
        return kind;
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
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.shapes.get(state.getValue(FACING));
    }

    /** Mobs and the path finder see the shape raised to fence height (see {@link dev.livingcities.util.MobBlocking}). */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = super.getCollisionShape(state, level, pos, context);
        // Keep the canopy thin, including for pathfinding above it.
        return kind == Kind.SHELTER_ROOF ? shape : dev.livingcities.util.MobBlocking.collision(shape, context);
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
        return false;
    }
}
