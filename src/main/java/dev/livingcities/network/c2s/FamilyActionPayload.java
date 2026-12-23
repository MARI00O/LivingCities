package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.family.FamilyMenu;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An action of the family screen. The server checks every request (the player's own family, indices in range, money).
 *
 * @param a    index of a member or adoption candidate, or 0/1 for switches
 * @param text player name (invitations), player UUID (forget a friend, join a wedding) or property id (home)
 * @param skin RGB of the player's skin sampled by the client when opening the screen, or -1
 * @param hair RGB of the player's hair sampled by the client, or -1
 */
public record FamilyActionPayload(Action action, int a, String text, int skin, int hair) implements CustomPacketPayload {
    public static final Type<FamilyActionPayload> TYPE = new Type<>(LivingCities.id("family_action"));

    public enum Action {
        /** Open the screen (or refresh it). */
        OPEN,
        /** The screen was closed: stop sending updates. */
        CLOSE,
        SET_HOME,
        AUTO_GROCERIES,
        CHORES,
        BUY_GROCERIES,
        STOCK_PANTRY,
        WAYPOINT,
        ADOPT,
        HAVE_BABY,
        WEDDING_INVITE,
        WEDDING_START,
        WEDDING_CANCEL,
        WEDDING_JOIN,
        INVITE_VISIT,
        FORGET_FRIEND;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, FamilyActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, FamilyActionPayload::action,
            ByteBufCodecs.VAR_INT, FamilyActionPayload::a,
            ByteBufCodecs.stringUtf8(128), FamilyActionPayload::text,
            ByteBufCodecs.INT, FamilyActionPayload::skin,
            ByteBufCodecs.INT, FamilyActionPayload::hair,
            FamilyActionPayload::new);

    public static FamilyActionPayload of(Action action, int a, String text) {
        return new FamilyActionPayload(action, a, text, -1, -1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FamilyActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            FamilyMenu.handleAction(player, payload);
        }
    }
}
