package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.phone.PhoneService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An action of the phone screen (Stage 11). The server checks every request: the player carries a charged phone,
 * contacts, messages and indices exist, amounts are in range.
 *
 * @param a      small number: app, option or message index, minutes, wallpaper…
 * @param amount money in cents, or a second number
 * @param text   contact or conversation key, player name, cart, coordinates…
 * @param extra  message text, label, property id or flags
 */
public record PhoneActionPayload(Action action, int a, long amount, String text, String extra) implements CustomPacketPayload {
    public static final Type<PhoneActionPayload> TYPE = new Type<>(LivingCities.id("phone_action"));

    public enum Action {
        /** Open the phone (key P). */
        OPEN,
        /** The phone screen was closed. */
        CLOSE,
        /** An app was opened ({@code a} = {@code PhoneApp} ordinal): send its data. */
        APP,
        CALL,
        CALL_OPTION,
        CALL_ACCEPT,
        CALL_DECLINE,
        CALL_END,
        CALL_SAY,
        THREAD,
        MSG_SEND,
        MSG_ANSWER,
        MSG_ROUTE,
        MSG_SHARE_LOCATION,
        MSG_INVITE_HOME,
        THREAD_DELETE,
        CONTACT_HIDE,
        CONTACT_UNHIDE_ALL,
        BANK_TRANSFER,
        BANK_SAVINGS_IN,
        BANK_SAVINGS_OUT,
        BANK_LOAN,
        BANK_REPAY,
        BANK_PAY_FINE,
        SHOP_ORDER,
        SHOP_FURNITURE,
        PROPERTY,
        JOBS_CENTER,
        JOBS_ROUTE,
        BUSINESS,
        ROUTE,
        PIN_ADD,
        PIN_REMOVE,
        SHARE,
        NEWS_POST,
        SETTINGS,
        CASE_ON,
        CASE_OFF;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, PhoneActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, PhoneActionPayload::action,
            ByteBufCodecs.VAR_INT, PhoneActionPayload::a,
            ByteBufCodecs.VAR_LONG, PhoneActionPayload::amount,
            ByteBufCodecs.stringUtf8(1024), PhoneActionPayload::text,
            ByteBufCodecs.stringUtf8(512), PhoneActionPayload::extra,
            PhoneActionPayload::new);

    public static PhoneActionPayload of(Action action) {
        return new PhoneActionPayload(action, 0, 0L, "", "");
    }

    public static PhoneActionPayload of(Action action, int a) {
        return new PhoneActionPayload(action, a, 0L, "", "");
    }

    public static PhoneActionPayload of(Action action, String text) {
        return new PhoneActionPayload(action, 0, 0L, text, "");
    }

    public static PhoneActionPayload of(Action action, String text, String extra) {
        return new PhoneActionPayload(action, 0, 0L, text, extra);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PhoneActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            PhoneService.handleAction(player, payload);
        }
    }
}
