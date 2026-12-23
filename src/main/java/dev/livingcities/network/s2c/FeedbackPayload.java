package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Result of a GUI action. Shown in the status line of the open LivingCities screen, or above the hotbar
 * if no such screen is open.
 */
public record FeedbackPayload(Component message, boolean success) implements CustomPacketPayload {
    public static final Type<FeedbackPayload> TYPE = new Type<>(LivingCities.id("feedback"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FeedbackPayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, FeedbackPayload::message,
            ByteBufCodecs.BOOL, FeedbackPayload::success,
            FeedbackPayload::new);

    public static FeedbackPayload of(OperationResult result) {
        return new FeedbackPayload(result.message(), result.success());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FeedbackPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleFeedback(payload);
    }
}
