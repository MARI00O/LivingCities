package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.property.PropertyService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An action from the Real Estate screen or a sale confirmation. The server checks every request (the property
 * exists, the player holds it, the agency is in reach, the price is in range…).
 *
 * @param property property id ({@code PropertyId} text), empty for actions that need none
 * @param arg      packed listing filter for {@link Action#FILTER}, floor for {@link Action#PLAN}
 * @param amount   price in cents for {@link Action#OFFER}
 * @param target   another player's UUID for roommate and sale actions, empty otherwise
 */
public record PropertyActionPayload(Action action, String property, int arg, long amount, String target)
        implements CustomPacketPayload {
    public static final Type<PropertyActionPayload> TYPE = new Type<>(LivingCities.id("property_action"));

    public enum Action {
        /** Re-list with a new filter ({@code arg}). */
        FILTER,
        /** Request the floor plan of a property ({@code arg} = floor). */
        PLAN,
        BUY,
        RENT,
        SELL_TO_CITY,
        END_LEASE,
        MOVE_OUT,
        MAKE_KEY,
        CHANGE_LOCKS,
        PAY_DEBT,
        ADD_ROOMMATE,
        REMOVE_ROOMMATE,
        OFFER,
        CANCEL_OFFER,
        ACCEPT_OFFER,
        DECLINE_OFFER,
        WAYPOINT;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, PropertyActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, PropertyActionPayload::action,
            ByteBufCodecs.stringUtf8(256), PropertyActionPayload::property,
            ByteBufCodecs.VAR_INT, PropertyActionPayload::arg,
            ByteBufCodecs.VAR_LONG, PropertyActionPayload::amount,
            ByteBufCodecs.stringUtf8(64), PropertyActionPayload::target,
            PropertyActionPayload::new);

    public static PropertyActionPayload of(Action action, String property) {
        return new PropertyActionPayload(action, property, 0, 0L, "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PropertyActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            PropertyService.handleAction(player, payload);
        }
    }
}
