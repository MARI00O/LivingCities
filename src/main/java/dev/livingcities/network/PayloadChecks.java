package dev.livingcities.network;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * Validity checks shared by client-to-server payload handlers.
 * <p>
 * LivingCities is single-player focused, so these are not anti-cheat measures. They make sure a stale or
 * malformed request (e.g. a menu that was just closed, a block that was just broken) is ignored instead of
 * corrupting state or crashing. Call on the server thread.
 */
public final class PayloadChecks {
    /** Extra reach (blocks) tolerated on top of the player's block interaction range. */
    private static final double REACH_TOLERANCE = 1.0D;

    private PayloadChecks() {
    }

    /** Whether the player can reach the given block position. */
    public static boolean canReach(ServerPlayer player, BlockPos pos) {
        return player.canInteractWithBlock(pos, REACH_TOLERANCE);
    }
}
