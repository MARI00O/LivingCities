package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.dialogue.DialogueRequest;
import dev.livingcities.dialogue.DialogueService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A choice in the dialogue screen. The server checks that the player really is in a conversation with this
 * citizen and close enough before doing anything.
 *
 * @param arg request-specific argument (place kind, quest button index, farewell flag)
 */
public record DialogueRequestPayload(int entityId, DialogueRequest request, int arg) implements CustomPacketPayload {
    public static final Type<DialogueRequestPayload> TYPE = new Type<>(LivingCities.id("dialogue_request"));

    public static final StreamCodec<ByteBuf, DialogueRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DialogueRequestPayload::entityId,
            DialogueRequest.STREAM_CODEC, DialogueRequestPayload::request,
            ByteBufCodecs.VAR_INT, DialogueRequestPayload::arg,
            DialogueRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DialogueRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            DialogueService.handle(player, payload.entityId(), payload.request(), payload.arg());
        }
    }
}
