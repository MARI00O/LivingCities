package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** The pump state is stored in the two halves. Only nearby clients create water and leaf effects. */
final class GardenEquipment {
    private GardenEquipment() {}

    static void switchWater(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        BlockPos base = FurnitureBlock.mainPos(state, pos);
        BlockState lower = level.getBlockState(base);
        if (!lower.is(state.getBlock()) || !FurnitureBlock.isMain(lower) || !level.mayInteract(player, base)
                || !level.mayInteract(player, base.above())) return;
        BlockState upper = level.getBlockState(base.above());
        if (!upper.is(lower.getBlock()) || upper.setValue(LIT, lower.getValue(LIT)) != FurnitureBlock.partnerState(lower)) return;
        boolean on = !lower.getValue(LIT);
        level.setBlock(base.above(), upper.setValue(LIT, on), Block.UPDATE_ALL);
        level.setBlock(base, lower.setValue(LIT, on), Block.UPDATE_ALL);
        (on ? LCSounds.FOUNTAIN_START : LCSounds.FOUNTAIN_STOP).play(level, base, .5F);
    }

    static void animate(String id, BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (FurnitureBlock.isMain(state)) return;
        double x = pos.getX() + .5;
        double y = pos.getY();
        double z = pos.getZ() + .5;
        if (id.equals("blossom_tree")) {
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.CHERRY_LEAVES, x + random.nextDouble() - .5, y + .16,
                        z + random.nextDouble() - .5, 0, 0, 0);
            }
            return;
        }
        if (!state.getValue(LIT)) return;
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        for (int i = 0; i < 3; i++) {
            double r = .32 + .065 * random.nextDouble();
            level.addParticle(ParticleTypes.SPLASH, x + r * side.getStepX(), y - .41, z + r * side.getStepZ(),
                    0, .04, 0);
        }
        level.addParticle(ParticleTypes.SPLASH, x, y + .96, z, 0, .08, 0);
        if (random.nextInt(3) == 0) {
            level.playLocalSound(x, y, z, LCSounds.FOUNTAIN_RIPPLE.get(), SoundSource.BLOCKS, .23F, 1, false);
        }
    }
}
