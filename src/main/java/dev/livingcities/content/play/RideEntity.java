package dev.livingcities.content.play;

import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A stationary vehicle anchor. The seat, chains and passenger all use the same server angle. */
public final class RideEntity extends Entity {
    public static final double LENGTH = 2.0;
    public static final double HEIGHT = .625;
    public static final float LIMIT = .56F;
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(RideEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Direction> FRONT = SynchedEntityData.defineId(RideEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Boolean> ROUND = SynchedEntityData.defineId(RideEntity.class, EntityDataSerializers.BOOLEAN);
    private float velocity;
    private float lastAngle;
    private float clientAngle;
    private int soundDelay;

    public RideEntity(EntityType<? extends RideEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ANGLE, 0F);
        builder.define(FRONT, Direction.NORTH);
        builder.define(ROUND, false);
    }

    public boolean round() { return entityData.get(ROUND); }
    public Direction front() { return entityData.get(FRONT); }
    public float angle() { return entityData.get(ANGLE); }

    public float renderAngle(float partial) {
        return Mth.lerp(partial, lastAngle, clientAngle);
    }

    public static Vec3 offset(Direction forward, double radians) {
        double advance = LENGTH * Math.sin(radians);
        return new Vec3(advance * forward.getStepX(), LENGTH * (1 - Math.cos(radians)), advance * forward.getStepZ());
    }

    static boolean clear(Level level, BlockPos origin, Direction facing) {
        // A 32 degree arc plus the rider's width and the raised arc at its ends.
        double x = facing.getAxis() == Direction.Axis.X ? 1.48 : .49;
        double z = facing.getAxis() == Direction.Axis.Z ? 1.48 : .49;
        Vec3 c = Vec3.atBottomCenterOf(origin);
        AABB path = new AABB(c.x-x, c.y+.01, c.z-z, c.x+x, c.y+2.42, c.z+z);
        return !level.getBlockCollisions(null, path).iterator().hasNext();
    }

    @Nullable
    public static RideEntity find(Level level, BlockPos origin) {
        for (RideEntity ride : level.getEntitiesOfClass(RideEntity.class, new AABB(origin))) {
            if (!ride.isRemoved() && ride.blockPosition().equals(origin)) return ride;
        }
        return null;
    }

    public static InteractionResult board(Level level, BlockPos origin, Player player, boolean round) {
        if (player.isPassenger() || player.isShiftKeyDown() || player.isSpectator()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockState state = level.getBlockState(origin);
        if (!state.is(round ? FurnitureCatalog.of("play_spinner", "").getBlock() : LCBlocks.PARK_SWING.get()))
            return InteractionResult.FAIL;
        Direction facing = state.getValue(SwingBlock.FACING);
        RideEntity ride = find(level, origin);
        if (ride != null && ride.isVehicle()) {
            player.displayClientMessage(Component.translatable("message.livingcities.ride_taken"), true);
            return InteractionResult.CONSUME;
        }
        if (round ? !level.getBlockState(origin.above()).getCollisionShape(level, origin.above()).isEmpty()
                : !SwingBlock.complete(level, origin, facing) || !clear(level, origin, facing)) {
            player.displayClientMessage(Component.translatable("message.livingcities.ride_blocked"), true);
            return InteractionResult.CONSUME;
        }
        boolean fresh = ride == null;
        if (fresh) {
            ride = new RideEntity(LCEntities.PARK_RIDE.get(), level);
            ride.entityData.set(FRONT, facing);
            ride.entityData.set(ROUND, round);
            ride.moveTo(origin.getX()+.5, origin.getY()+HEIGHT, origin.getZ()+.5, facing.toYRot(), 0);
            if (!level.addFreshEntity(ride)) return InteractionResult.FAIL;
        }
        // ServerPlayer sends its mount teleport inside startRiding. Face the seat before that packet.
        float previousYaw = player.getYRot();
        player.setYRot(facing.toYRot() + (round ? ride.angle() * Mth.RAD_TO_DEG : 0));
        if (!player.startRiding(ride, true)) {
            player.setYRot(previousYaw);
            if (fresh) ride.discard();
            return InteractionResult.FAIL;
        }
        if (round) {
            level.setBlock(origin, state.setValue(FurnitureBlock.LIT, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(origin, state.getBlock(), 40);
        } else {
            SwingBlock.moving(level, origin, facing, true);
        }
        if (fresh) ride.velocity = round ? .075F : .035F;
        player.setYBodyRot(player.getYRot());
        player.setYHeadRot(player.getYRot());
        player.displayClientMessage(Component.translatable("message.livingcities.ride_keys"), true);
        (round ? LCSounds.ROUND_ROLL : LCSounds.SWING_LOCK).play(level, origin, .4F);
        return InteractionResult.CONSUME;
    }

    public static void release(Level level, BlockPos origin) {
        RideEntity ride = find(level, origin);
        if (ride != null) {
            ride.ejectPassengers();
            ride.discard();
        }
    }

    /** Reconcile an unloaded vehicle or interrupted session without ticking idle playgrounds. */
    public static void checkAnchor(ServerLevel level, BlockPos origin, BlockState state) {
        if (find(level, origin) == null) {
            if (state.is(LCBlocks.PARK_SWING.get())) {
                SwingBlock.moving(level, origin, state.getValue(SwingBlock.FACING), false);
            } else {
                level.setBlock(origin, state.setValue(FurnitureBlock.LIT, false), Block.UPDATE_CLIENTS);
            }
        } else {
            level.scheduleTick(origin, state.getBlock(), 40);
        }
    }

    private void stop() {
        BlockPos at = blockPosition();
        ejectPassengers();
        if (round()) {
            BlockState state = level().getBlockState(at);
            if (state.is(FurnitureCatalog.of("play_spinner", "").getBlock()))
                level().setBlock(at, state.setValue(FurnitureBlock.LIT, false), Block.UPDATE_CLIENTS);
        } else {
            SwingBlock.moving(level(), at, front(), false);
        }
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            lastAngle = clientAngle;
            clientAngle = angle();
            if (round()) {
                if (lastAngle - clientAngle > Mth.PI) lastAngle -= Mth.TWO_PI;
                // Keep the rider's view relative to the chair even at the 360 degree seam.
                if (tickCount > 1 && getFirstPassenger() instanceof Player p && p.isLocalPlayer()) {
                    p.setYRot(p.getYRot() + (clientAngle - lastAngle) * Mth.RAD_TO_DEG);
                }
            }
            return;
        }
        BlockPos origin = blockPosition();
        if (round() ? !level().getBlockState(origin).is(FurnitureCatalog.of("play_spinner", "").getBlock())
                || !level().getBlockState(origin.above()).getCollisionShape(level(), origin.above()).isEmpty()
                : !SwingBlock.complete(level(), origin, front()) || !clear(level(), origin, front())) {
            stop();
            return;
        }
        float input = getFirstPassenger() instanceof Player p ? p.zza : 0;
        float a = angle();
        if (soundDelay > 0) soundDelay--;
        if (round()) {
            velocity = Math.min(.13F, velocity * (!isVehicle() ? .94F : input < -.1F ? .78F : .994F)
                    + (input > .1F ? .004F : 0));
            if (velocity < .001F) velocity = 0;
            a += velocity;
            if (a >= Mth.TWO_PI) {
                a -= Mth.TWO_PI;
                if (velocity > .025F) LCSounds.ROUND_ROLL.play(level(), origin, .28F);
            }
        } else {
            // Semi-implicit pendulum at 20 Hz. Pump in phase, with the most leverage at the bottom.
            float old = velocity;
            velocity -= (float)(9.81 / (LENGTH * 400)) * Mth.sin(a);
            velocity *= !isVehicle() ? .932F : input < -.1F ? .82F : .987F;
            if (input > .1F) {
                float drive = Math.max(0, 1 - (a*a + velocity*velocity/.01226F) / (LIMIT*LIMIT));
                velocity += Math.copySign(.0032F * drive, velocity);
            }
            a += velocity;
            if (Math.abs(a) > LIMIT) {
                a = Math.copySign(LIMIT, a);
                velocity = 0;
            }
            if (old * velocity <= 0 && Math.abs(a) > .14F && soundDelay == 0) {
                LCSounds.SWING_CREAK.play(level(), origin, .22F + Math.abs(a)*.23F);
                soundDelay = 14;
            }
            if (Math.abs(a) < .004F && Math.abs(velocity) < .00055F) a = velocity = 0;
        }
        entityData.set(ANGLE, a);
        if (!isVehicle() && velocity == 0 && (round() || a == 0)) stop();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float scale) {
        return round() ? Vec3.ZERO : offset(front(), level().isClientSide() ? clientAngle : angle());
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        if (passenger instanceof LivingEntity living) {
            float heading = front().toYRot() + (round() ? angle() * Mth.RAD_TO_DEG : 0);
            living.setYBodyRot(heading);
            float turn = Mth.wrapDegrees(passenger.getYRot() - heading);
            float change = Mth.clamp(turn, -85F, 85F) - turn;
            passenger.yRotO += change;
            passenger.setYRot(passenger.getYRot() + change);
            passenger.setYHeadRot(passenger.getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (int step : new int[]{2, -2, 1, -1}) {
            BlockPos pos = blockPosition().relative(front(), step);
            if (CitizenPlaces.isStandable(level(), pos)) return Vec3.atBottomCenterOf(pos);
        }
        BlockPos nearby = CitizenPlaces.standableNear(level(), blockPosition(), 3);
        return nearby != null ? Vec3.atBottomCenterOf(nearby) : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(blockPosition()).inflate(1.6, 2, 1.6);
    }

    @Override
    public boolean isPickable() { return !isVehicle() && !isRemoved(); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return board(level(), blockPosition(), player, round());
    }

    @Override
    public boolean shouldRiderSit() { return true; }

    @Override
    protected void readAdditionalSaveData(CompoundTag data) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag data) {}
}
