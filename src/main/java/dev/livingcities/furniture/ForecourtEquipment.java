package dev.livingcities.furniture;

import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** The pump runs a dry display test. The tire remembers its pressure until somebody opens the valve. */
final class ForecourtEquipment {
    private ForecourtEquipment() {}

    static boolean momentary(String id) {
        return id.equals("fuel_pump") || id.equals("air_compressor");
    }

    static boolean handles(String id) {
        return momentary(id) || id.equals("garage_wheel");
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id) {
        if (player.isSpectator() || !level.mayInteract(player, pos)) return;
        if (id.equals("garage_wheel")) {
            if (state.getValue(LIT)) {
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
                LCSounds.TIRE_VENT.play(level, pos, .4F);
            }
            tell(player, "wheel_flat");
            return;
        }
        BlockPos base = FurnitureBlock.mainPos(state, pos);
        BlockState main = level.getBlockState(base);
        if (!main.is(state.getBlock()) || main.getValue(LIT) || !level.mayInteract(player, base)) return;
        if (id.equals("fuel_pump")) {
            if (!level.getBlockState(base.above()).equals(FurnitureBlock.partnerState(main))) return;
            level.setBlock(base.above(), FurnitureBlock.partnerState(main.setValue(LIT, true)), Block.UPDATE_ALL);
            LCSounds.PUMP_TEST.play(level, base, .4F);
            tell(player, "pump_test");
        } else {
            if (!inflate(level, base, player)) return;
            LCSounds.COMPRESSOR_RUN.play(level, base, .48F);
            tell(player, "wheel_full");
        }
        level.setBlock(base, main.setValue(LIT, true), Block.UPDATE_ALL);
        level.scheduleTick(base, main.getBlock(), 40);
    }

    private static boolean inflate(ServerLevel level, BlockPos base, ServerPlayer player) {
        boolean found = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = base.relative(side);
            if (!level.getChunkSource().hasChunk(neighbor.getX() >> 4, neighbor.getZ() >> 4) || !level.mayInteract(player, neighbor)) continue;
            BlockState wheel = level.getBlockState(neighbor);
            if (wheel.getBlock() instanceof FurnitureBlock piece && piece.type().id().equals("garage_wheel")) {
                found = true;
                if (!wheel.getValue(LIT)) return level.setBlock(neighbor, wheel.setValue(LIT, true), Block.UPDATE_ALL);
            }
        }
        tell(player, found ? "wheel_ready" : "wheel_needed");
        return false;
    }

    static void reset(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(LIT)) return;
        BlockPos other = FurnitureBlock.partner(state, pos);
        if (other != null && level.getBlockState(other).equals(FurnitureBlock.partnerState(state))) {
            level.setBlock(other, FurnitureBlock.partnerState(state.setValue(LIT, false)), Block.UPDATE_ALL);
        }
        level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.livingcities." + key), true);
    }
}

