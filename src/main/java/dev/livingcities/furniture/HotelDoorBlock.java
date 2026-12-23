package dev.livingcities.furniture;

import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;

import static dev.livingcities.furniture.HotelEquipment.tell;

/** A pair of pocket panels. FACING points from the room towards the public hallway. */
public final class HotelDoorBlock extends FurnitureBlock {
    private final EnumMap<Direction, VoxelShape> frames = new EnumMap<>(Direction.class);

    HotelDoorBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
        var frame = Shapes.or(Block.box(0, 0, 6, 2, 16, 10), Block.box(14, 0, 6, 16, 16, 10));
        for (Direction side : Direction.Plane.HORIZONTAL) frames.put(side, rotate(frame, side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? frames.get(state.getValue(FACING)) : super.getShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN) && type == PathComputationType.LAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer user && !user.isSpectator()
                && server.mayInteract(user, pos) && !state.getValue(OPEN)) {
            BlockPos door = mainPos(state, pos);
            BlockState lower = server.getBlockState(door);
            if (lower.is(this) && server.getBlockState(door.above()).equals(partnerState(lower))
                    && admitted(server, door, lower.getValue(FACING), user)) {
                move(server, door, lower, true);
                server.scheduleTick(door, this, 60);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private boolean admitted(ServerLevel level, BlockPos door, Direction out, ServerPlayer player) {
        double side = (player.getX() - door.getX() - .5) * out.getStepX()
                + (player.getZ() - door.getZ() - .5) * out.getStepZ();
        if (side < 0) return true;
        var stays = HotelStays.get(level);
        var guest = stays.guest(door);
        ItemStack card = player.getMainHandItem();
        if (!card.is(LCItems.HOTEL_CARD.get())) card = player.getOffhandItem();
        if (!card.is(LCItems.HOTEL_CARD.get())) {
            if (guest == null) tell(player, "vacant");
            else if (guest.equals(player.getUUID())) tell(player, "use");
            else if (HotelEquipment.quiet(level, door, out, false)) tell(player, "quiet");
            else {
                tell(player, "busy");
                LCSounds.GUEST_CALL.play(level, door, .38F);
            }
            return false;
        }
        var component = LCDataComponents.HOTEL_ROOM.get();
        var address = GlobalPos.of(level.dimension(), door);
        if (guest == null && !card.has(component)) {
            if (!stays.checkIn(door, player.getUUID())) {
                tell(player, "busy_elsewhere");
                return false;
            }
            card.set(component, address);
            HotelEquipment.quiet(level, door, out, true);
            tell(player, "in");
        } else if (!player.getUUID().equals(guest) || !address.equals(card.get(component))) {
            tell(player, "other");
            LCSounds.LOCK_DENY.play(level, door, .25F);
            return false;
        }
        LCSounds.LOCK_ACCEPT.play(level, door, .31F);
        return true;
    }

    private void move(ServerLevel level, BlockPos door, BlockState lower, boolean open) {
        BlockState next = lower.setValue(OPEN, open);
        level.setBlock(door.above(), partnerState(next), Block.UPDATE_ALL);
        level.setBlock(door, next, Block.UPDATE_ALL);
        (open ? LCSounds.DOOR_GLIDE : LCSounds.DOOR_SEAL).play(level, door, .42F);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this) && isMain(state) && state.getValue(OPEN) && level instanceof ServerLevel server) {
            server.scheduleTick(pos, this, 60);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isMain(state) || !state.getValue(OPEN) || !level.getBlockState(pos.above()).is(this)) return;
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).expandTowards(0, 1, 0)).isEmpty()) {
            level.scheduleTick(pos, this, 10);
        } else {
            move(level, pos, state, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && isMain(state) && level instanceof ServerLevel server) {
            HotelStays.get(server).release(pos);
            HotelEquipment.quiet(server, pos, state.getValue(FACING), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
