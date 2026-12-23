package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.furniture.FurnitureService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An action of the home edit mode or the furniture store. The server checks every request: the player is in an edit
 * session of a home they may use, the position is inside that home and in reach, the piece is in storage, the
 * player can pay…
 *
 * @param pos  target block (place, pick up, rotate, variant, material); {@code BlockPos.ZERO} if unused
 * @param arg  facing for {@link Action#PLACE} (2D data value), step (+1/-1) for {@link Action#VARIANT}, clicked face
 *             (3D data value) for {@link Action#MATERIAL}, count for {@link Action#TAKE} and {@link Action#BUY}
 *             ({@code | 0x10000} = pay by card)
 * @param id   furniture or material block id, empty if unused
 * @param home property id the store delivers to ({@link Action#BUY}); empty = take the pieces along
 */
public record FurnitureActionPayload(Action action, BlockPos pos, int arg, String id, String home) implements CustomPacketPayload {
    public static final Type<FurnitureActionPayload> TYPE = new Type<>(LivingCities.id("furniture_action"));

    /** Flag in {@code arg} of {@link Action#BUY}: pay with the debit card instead of cash. */
    public static final int PAY_BY_CARD = 0x10000;

    public enum Action {
        TOGGLE_EDIT,
        PLACE,
        PICK_UP,
        ROTATE,
        VARIANT,
        TAKE,
        STORE_ALL,
        MATERIAL,
        BUY,
        REFRESH;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, FurnitureActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, FurnitureActionPayload::action,
            BlockPos.STREAM_CODEC, FurnitureActionPayload::pos,
            ByteBufCodecs.VAR_INT, FurnitureActionPayload::arg,
            ByteBufCodecs.stringUtf8(256), FurnitureActionPayload::id,
            ByteBufCodecs.stringUtf8(256), FurnitureActionPayload::home,
            FurnitureActionPayload::new);

    public static FurnitureActionPayload of(Action action) {
        return new FurnitureActionPayload(action, BlockPos.ZERO, 0, "", "");
    }

    public static FurnitureActionPayload at(Action action, BlockPos pos, int arg, String id) {
        return new FurnitureActionPayload(action, pos, arg, id, "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FurnitureActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            FurnitureService.handleAction(player, payload);
        }
    }
}
