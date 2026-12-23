package dev.livingcities.furniture;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** A two-sided lobby call. Neither end is an access key or a door controller. */
final class EntryEquipment {
    private static final int CALL_TICKS = 160;

    private EntryEquipment() {}

    static boolean endpoint(String id) {
        return id.equals("entry_panel") || id.equals("entry_phone");
    }

    static boolean wall(String id) {
        return endpoint(id) || id.equals("notice_case") || id.equals("porch_light") || id.equals("air_unit");
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("message.livingcities.entry_" + key, args);
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, Player user, String id) {
        if (user.isSpectator()) return;
        if (id.equals("notice_case")) {
            LCSounds.PAPER_TURN.play(level, pos, .24F);
            var building = CityRegistry.cityAt(level, pos).flatMap(city -> city.plotAt(pos.getX(), pos.getZ()))
                    .filter(plot -> plot.type() == PlotType.APARTMENT_BUILDING);
            user.displayClientMessage(building.map(plot -> message("building", plot.floors(), plot.units().size()))
                    .orElseGet(() -> message("notice")), true);
            return;
        }

        boolean panel = id.equals("entry_panel");
        Direction out = state.getValue(FACING);
        BlockPos peer = pos.relative(out.getOpposite(), 2);
        // A wall shared by two streets can be at a chunk edge. Never force-load its other side.
        BlockState other = level.hasChunkAt(peer) ? level.getBlockState(peer) : null;
        boolean paired = other != null && other.is(FurnitureCatalog.of(panel ? "entry_phone" : "entry_panel", "").getBlock())
                && other.getValue(FACING) == out.getOpposite();
        if (!paired) {
            if (panel) LCSounds.ENTRY_KEY.play(level, pos, .32F);
            user.displayClientMessage(message("pair"), true);
            return;
        }

        if (panel) {
            if (state.getValue(LIT) || other.getValue(LIT)) {
                user.displayClientMessage(message(other.getValue(LIT) ? "calling" : "answered"), true);
                return;
            }
            set(level, pos, state, true);
            set(level, peer, other, true);
            level.scheduleTick(pos, state.getBlock(), CALL_TICKS);
            level.scheduleTick(peer, other.getBlock(), CALL_TICKS);
            LCSounds.ENTRY_KEY.play(level, pos, .3F);
            LCSounds.ENTRY_CHIME.play(level, peer, .55F);
            user.displayClientMessage(message("calling"), true);
            return;
        }

        if (!state.getValue(LIT) || !other.getValue(LIT)) {
            user.displayClientMessage(message("quiet"), true);
            return;
        }
        // The panel stays lit until the end of the call window. The handset goes dark on pickup.
        set(level, pos, state, false);
        LCSounds.ENTRY_REPLY.play(level, peer, .48F);
        user.displayClientMessage(message("reply"), true);
        for (Player visitor : level.players()) {
            if (visitor != user && visitor.distanceToSqr(peer.getCenter()) <= 36) {
                visitor.displayClientMessage(message("answered"), true);
            }
        }
    }

    static void reset(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(LIT)) set(level, pos, state, false);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
        level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
    }
}
