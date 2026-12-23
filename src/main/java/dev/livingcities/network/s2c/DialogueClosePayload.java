package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The server ended the conversation with the given citizen entity (walked away, citizen gone, trade opened…). */
public record DialogueClosePayload(int entityId) implements CustomPacketPayload {
    public static final Type<DialogueClosePayload> TYPE = new Type<>(LivingCities.id("dialogue_close"));

    public static final StreamCodec<ByteBuf, DialogueClosePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(DialogueClosePayload::new, DialogueClosePayload::entityId);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DialogueClosePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleDialogueClose(payload);
    }
}
