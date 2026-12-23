package dev.livingcities.citizen.entity;

import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Invisible vehicle placed on a bench or stair so that a citizen or player can sit there. It removes itself as
 * soon as nobody sits on it or the seat block disappears. It is saved with the chunk so a sitting citizen is
 * never lost when the chunk unloads.
 */
public class SeatEntity extends Entity {
    /** Height of the sitting surface above the block's bottom. */
    public static final double SEAT_HEIGHT = 0.5D;
    private static final String TAG_SEAT = "Seat";
    private static final float MAX_TURN = 100.0F;

    @Nullable
    private BlockPos seatBlock;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Seats {@code rider} on the block at {@code pos}, facing the seat's direction.
     *
     * @return whether the rider now sits there
     */
    public static boolean sit(Level level, BlockPos pos, Entity rider) {
        return sit(level, pos, rider, null);
    }

    /**
     * Seats {@code rider} on the block at {@code pos} looking to {@code facing} (e.g. a desk next to an office chair),
     * or to the seat's own direction when {@code null}.
     *
     * @return whether the rider now sits there
     */
    public static boolean sit(Level level, BlockPos pos, Entity rider, @Nullable Direction facingOverride) {
        if (level.isClientSide() || !CitizenPlaces.isFreeSeat(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        Direction facing = facingOverride != null ? facingOverride : CitizenPlaces.seatFacing(state);
        SeatEntity seat = new SeatEntity(LCEntities.SEAT.get(), level);
        seat.seatBlock = pos.immutable();
        seat.moveTo(pos.getX() + 0.5D, pos.getY() + SEAT_HEIGHT, pos.getZ() + 0.5D, facing.toYRot(), 0.0F);
        if (!level.addFreshEntity(seat)) {
            return false;
        }
        if (!rider.startRiding(seat, true)) {
            seat.discard();
            return false;
        }
        if (state.getBlock() instanceof ParkBenchBlock) {
            LCSounds.BENCH_FLEX.play(level, pos, .24F);
        }
        rider.setYRot(facing.toYRot());
        if (rider instanceof LivingEntity living) {
            living.setYBodyRot(facing.toYRot());
            living.setYHeadRot(facing.toYRot());
        }
        return true;
    }

    /** Whether someone already sits on the block. */
    public static boolean isOccupied(Level level, BlockPos pos) {
        List<SeatEntity> seats = level.getEntitiesOfClass(SeatEntity.class, new AABB(pos));
        return seats.stream().anyMatch(seat -> !seat.isRemoved() && seat.isVehicle());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (!isVehicle()) {
            if (tickCount > 2) {
                discard();
            }
            return;
        }
        if (tickCount % 20 == 0 && (seatBlock == null || !CitizenPlaces.isSeat(level().getBlockState(seatBlock)))) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.ZERO;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        clampRotation(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        clampRotation(passenger);
    }

    private void clampRotation(Entity passenger) {
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(getYRot());
        }
        float delta = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(delta, -MAX_TURN, MAX_TURN);
        passenger.yRotO += clamped - delta;
        passenger.setYRot(passenger.getYRot() + clamped - delta);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /**
     * Gets up in front of the seat, otherwise beside or behind it, otherwise at the nearest free spot around: never on
     * top of the bench or chair, where a citizen would be stuck.
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (seatBlock != null) {
            Direction facing = CitizenPlaces.seatFacing(level().getBlockState(seatBlock));
            Direction[] order = {facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()};
            for (Direction direction : order) {
                BlockPos side = seatBlock.relative(direction);
                if (CitizenPlaces.isStandable(level(), side)) {
                    return Vec3.atBottomCenterOf(side);
                }
            }
            BlockPos near = CitizenPlaces.standableNear(level(), seatBlock, 2);
            if (near != null) {
                return Vec3.atBottomCenterOf(near);
            }
            if (CitizenPlaces.isStandable(level(), seatBlock.above())) {
                return Vec3.atBottomCenterOf(seatBlock.above());
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        seatBlock = NbtUtils.readBlockPos(tag, TAG_SEAT).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (seatBlock != null) {
            tag.put(TAG_SEAT, NbtUtils.writeBlockPos(seatBlock));
        }
    }
}
