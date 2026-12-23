package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.quest.QuestService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** A button in the quest log. The server checks membership and ownership. */
public record QuestActionPayload(Action action, UUID quest) implements CustomPacketPayload {
    public static final Type<QuestActionPayload> TYPE = new Type<>(LivingCities.id("quest_action"));

    public enum Action {
        TRACK,
        UNTRACK,
        ABANDON,
        SHARE,
        ACCEPT_INVITE,
        DECLINE_INVITE;

        static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, QuestActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, QuestActionPayload::action,
            UUIDUtil.STREAM_CODEC, QuestActionPayload::quest,
            QuestActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(QuestActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            QuestService.handleAction(player, payload.action(), payload.quest());
        }
    }
}
