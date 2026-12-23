package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.content.diagnostic.DiagnosticTerminalMenu;
import dev.livingcities.network.PayloadChecks;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client asks the server to perform an action on the Diagnostic Terminal menu it has open.
 *
 * @param containerId id of the open menu; must match the player's current menu
 * @param action      requested action
 */
public record DiagnosticTerminalActionPayload(int containerId, Action action) implements CustomPacketPayload {
    public static final Type<DiagnosticTerminalActionPayload> TYPE = new Type<>(LivingCities.id("diagnostic_terminal_action"));

    public static final StreamCodec<ByteBuf, DiagnosticTerminalActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DiagnosticTerminalActionPayload::containerId,
            Action.STREAM_CODEC, DiagnosticTerminalActionPayload::action,
            DiagnosticTerminalActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DiagnosticTerminalActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof DiagnosticTerminalMenu menu) || menu.containerId != payload.containerId()) {
            return;
        }
        // Ignore stale requests: the block may have been broken or the player may have walked away.
        if (!menu.stillValid(player) || !PayloadChecks.canReach(player, menu.pos())) {
            return;
        }
        menu.performAction(player, payload.action());
    }

    public enum Action {
        INCREMENT,
        RESET;

        private static final Action[] VALUES = values();

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Action::byId, Action::ordinal);

        private static Action byId(int id) {
            if (id < 0 || id >= VALUES.length) {
                throw new DecoderException("Unknown diagnostic terminal action id: " + id);
            }
            return VALUES[id];
        }
    }
}
