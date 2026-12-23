package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds;
import dev.livingcities.util.MobBlocking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Railings guard the full drop. The folding fixtures use LIT for the alternate model only. */
final class BalconyFixtureBlock extends FurnitureBlock {
    private final boolean railing;

    BalconyFixtureBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
        railing = type.id().equals("balcony_rail") || type.id().equals("balcony_glass") || type.id().equals("flower_rail");
    }

    static boolean handles(String id) {
        return switch (id) {
            case "balcony_rail", "balcony_glass", "flower_rail", "striped_awning", "laundry_line",
                    "balcony_window", "rain_shoe" -> true;
            default -> false;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (railing) return MobBlocking.collision(getShape(state, level, pos, context), CollisionContext.empty());
        return super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.hasProperty(LIT)) return super.useWithoutItem(state, level, pos, player, hit);
        if (level instanceof ServerLevel server && !player.isSpectator() && level.mayInteract(player, pos)) {
            BlockState next = state.cycle(LIT);
            if (server.isUnobstructed(next, pos, CollisionContext.empty())) {
                server.setBlock(pos, next, Block.UPDATE_ALL);
                FurnitureSounds.power(type().id(), next.getValue(LIT)).play(server, pos, .39F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!type().id().equals("rain_shoe")) return;
        Direction out = state.getValue(FACING);
        if (!level.isRainingAt(pos.relative(out))) return;
        BlockState pipe = level.getBlockState(pos.above());
        if (!pipe.is(FurnitureCatalog.of("rain_pipe","").getBlock()) || pipe.getValue(FACING)!=out) return;
        double x = pos.getX()+.5+out.getStepX()*.36;
        double z = pos.getZ()+.5+out.getStepZ()*.36;
        for (int i=0; i<3; i++) {
            level.addParticle(ParticleTypes.FALLING_WATER, x+random.nextDouble()*.1-.05,
                    pos.getY()+.25, z+random.nextDouble()*.1-.05, 0, -.05, 0);
        }
        if (random.nextInt(4)==0) {
            level.playLocalSound(x,pos.getY()+.25,z,LCSounds.DRAIN_DRIP.get(),SoundSource.BLOCKS,.24F,1,false);
        }
    }
}
