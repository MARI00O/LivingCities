package dev.livingcities.furniture;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Only loaded bells tick. One short window per school boundary, using the same clock as the children. */
public final class SchoolEquipment {
    public static final int INTERVAL = 40;

    private SchoolEquipment() {}

    static boolean handles(FurnitureType type) {
        return type.use() == FurnitureType.Use.SCHOOL_BELL || type.use() == FurnitureType.Use.CHALKBOARD;
    }

    static void use(FurnitureType type, BlockState state, ServerLevel level, BlockPos pos) {
        if (type.use() == FurnitureType.Use.SCHOOL_BELL) {
            if (!state.getValue(FurnitureBlock.LIT)) {
                ring(state, level, pos);
            }
            return;
        }
        BlockPos other = FurnitureBlock.partner(state, pos);
        if (other == null || !level.isLoaded(other)) {
            return;
        }
        BlockState half = level.getBlockState(other);
        if (!half.is(state.getBlock()) || !pos.equals(FurnitureBlock.partner(half, other))
                || half.getValue(FurnitureBlock.FACING) != state.getValue(FurnitureBlock.FACING)) {
            return;
        }
        boolean blank = !state.getValue(FurnitureBlock.BLANK);
        level.setBlock(pos, state.setValue(FurnitureBlock.BLANK, blank), Block.UPDATE_CLIENTS);
        level.setBlock(other, half.setValue(FurnitureBlock.BLANK, blank), Block.UPDATE_CLIENTS);
        (blank ? LCSounds.CHALK_ERASE : LCSounds.CHALK_WRITE).play(level, pos, 0.52F);
    }

    private static void ring(BlockState state, ServerLevel level, BlockPos pos) {
        level.setBlock(pos, state.setValue(FurnitureBlock.LIT, true), Block.UPDATE_CLIENTS);
        // Structure placement may clear the initial tick. The scheduler coalesces duplicates.
        level.scheduleTick(pos, state.getBlock(), INTERVAL);
        LCSounds.SCHOOL_RING.play(level, pos, 0.88F);
    }

    static boolean boundary(long time, double hour) {
        long tick = Math.floorMod(Math.round((hour - 6) * 1000), GameCalendar.TICKS_PER_DAY);
        long elapsed = Math.floorMod(time - tick, GameCalendar.TICKS_PER_DAY);
        return elapsed < INTERVAL && !GameCalendar.isWeekend(GameCalendar.dayOf(time - elapsed));
    }

    static void tick(BlockState state, ServerLevel level, BlockPos pos) {
        long time = level.getServer().overworld().getDayTime();
        var config = LCGameplayConfig.FAMILY;
        boolean due = level.getServer().overworld().getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                && (boundary(time, config.schoolStartHour.get()) || boundary(time, config.schoolEndHour.get()));
        if (due && !state.getValue(FurnitureBlock.LIT)) {
            ring(state, level, pos);
        } else if (!due && state.getValue(FurnitureBlock.LIT)) {
            level.setBlock(pos, state.setValue(FurnitureBlock.LIT, false), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, state.getBlock(), INTERVAL);
    }
}
