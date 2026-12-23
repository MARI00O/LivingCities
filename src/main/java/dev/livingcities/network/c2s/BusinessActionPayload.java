package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.business.BusinessService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An action of the business screen. The server checks every request: the business exists, the player's role allows the
 * action, indices and amounts are in range, the account can pay…
 *
 * @param business property id of the business ({@code PropertyId#toString}); empty = the first business of the player
 * @param a        index of an offer, staff member or candidate; a percent; a role; or 0/1 for switches
 * @param amount   price percent, wage or amount of money in cents
 * @param target   player name (invite) or UUID (wage, remove), empty if unused
 */
public record BusinessActionPayload(Action action, String business, int a, long amount, String target) implements CustomPacketPayload {
    public static final Type<BusinessActionPayload> TYPE = new Type<>(LivingCities.id("business_action"));

    public enum Action {
        /** Open the screen (or refresh it) showing the given business. */
        OPEN,
        /** The screen was closed: stop sending updates. */
        CLOSE,
        HIRE,
        FIRE,
        SET_PRICE,
        SET_ALL_PRICES,
        ORDER,
        AUTO_RESTOCK,
        DEPOSIT,
        WITHDRAW,
        PAYOUT_PERCENT,
        INVITE,
        SET_WAGE,
        REMOVE_PERSON,
        LEAVE,
        ACCEPT,
        DECLINE;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, BusinessActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, BusinessActionPayload::action,
            ByteBufCodecs.stringUtf8(128), BusinessActionPayload::business,
            ByteBufCodecs.VAR_INT, BusinessActionPayload::a,
            ByteBufCodecs.VAR_LONG, BusinessActionPayload::amount,
            ByteBufCodecs.stringUtf8(64), BusinessActionPayload::target,
            BusinessActionPayload::new);

    public static BusinessActionPayload of(Action action, String business) {
        return new BusinessActionPayload(action, business, 0, 0L, "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BusinessActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            BusinessService.handleAction(player, payload);
        }
    }
}
