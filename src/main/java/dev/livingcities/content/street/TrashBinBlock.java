package dev.livingcities.content.street;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import dev.livingcities.registry.LCSounds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The street trash bin. {@link #FILL} shows how full it is: 0 empty, 1 half full, 2 overflowing. Bins are placed
 * with a random fill, slowly fill up on their own (random ticks) and are emptied by a player's right click.
 */
public class TrashBinBlock extends StreetFurnitureBlock {
    public static final MapCodec<TrashBinBlock> CODEC = simpleCodec(TrashBinBlock::new);
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 2);
    public static final int EMPTY = 0;
    public static final int HALF = 1;
    public static final int FULL = 2;
    /** One random tick in this many fills the bin by one step (about a quarter of an hour per step). */
    private static final int FILL_CHANCE = 12;

    public TrashBinBlock(Properties properties) {
        super(Kind.TRASH_BIN, properties);
        registerDefaultState(defaultBlockState().setValue(FILL, HALF));
    }

    /** A fill level for a generated bin, taken from the position: about a third empty, a third half, a third full. */
    public static int generatedFill(int x, int y, int z) {
        long seed = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        seed = seed * seed * 42317861L + seed * 11L;
        int roll = (int) Math.floorMod(seed >>> 16, 100L);
        return roll < 35 ? EMPTY : roll < 72 ? HALF : FULL;
    }

    /** The given bin state with the fill chosen for that position. */
    public static BlockState generated(BlockState state, int x, int y, int z) {
        return state.hasProperty(FILL) ? state.setValue(FILL, generatedFill(x, y, z)) : state;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FILL);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(FILL) < FULL;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(FILL) < FULL && random.nextInt(FILL_CHANCE) == 0) {
            level.setBlock(pos, state.setValue(FILL, state.getValue(FILL) + 1), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(FILL) == EMPTY) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(FILL, EMPTY), Block.UPDATE_CLIENTS);
            LCSounds.BIN_EMPTY.play(level, pos, 0.46F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
