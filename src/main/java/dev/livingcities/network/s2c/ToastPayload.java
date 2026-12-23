package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Generic notification shown to the player as a toast (or a chat line, depending on client config).
 * Components should be translatable so each client renders them in its own language.
 */
public record ToastPayload(Component title, Component message) implements CustomPacketPayload {
    public static final Type<ToastPayload> TYPE = new Type<>(LivingCities.id("toast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToastPayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, ToastPayload::title,
            ComponentSerialization.TRUSTED_STREAM_CODEC, ToastPayload::message,
            ToastPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToastPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleToast(payload);
    }
}
