package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;

/** One standing space. The curtain can be drawn from either side without moving the occupant. */
final class FittingBoothBlock extends FurnitureBlock {
    private final EnumMap<Direction,VoxelShape> openFrames = new EnumMap<>(Direction.class);

    FittingBoothBlock(FurnitureType type, String variant, Properties properties) {
        super(type, variant, properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, true));
        VoxelShape frame = Shapes.or(Block.box(0,0,0,1,16,16), Block.box(15,0,0,16,16,16),
                Block.box(1,0,15,15,16,16), Block.box(1,0,0,3,16,1.5));
        for (Direction side : Direction.Plane.HORIZONTAL) openFrames.put(side,rotate(frame,side));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? openFrames.get(state.getValue(FACING)) : super.getShape(state,level,pos,context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Raising the bounding box like a low fence would fill the standing space.
        return getShape(state,level,pos,context);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && !player.isSpectator()) {
            BlockPos foot = mainPos(state,pos);
            BlockState low = server.getBlockState(foot);
            if (low.is(this) && isMain(low) && server.getBlockState(foot.above()) == partnerState(low)
                    && server.mayInteract(player,foot) && server.mayInteract(player,foot.above())) {
                BlockState next = low.cycle(OPEN);
                BlockState high = partnerState(next);
                if (next.getValue(OPEN) || (server.isUnobstructed(next,foot,CollisionContext.empty())
                        && server.isUnobstructed(high,foot.above(),CollisionContext.empty()))) {
                    server.setBlock(foot.above(),high,Block.UPDATE_ALL);
                    server.setBlock(foot,next,Block.UPDATE_ALL);
                    LCSounds.CURTAIN.play(server,foot.above(),.41F);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
