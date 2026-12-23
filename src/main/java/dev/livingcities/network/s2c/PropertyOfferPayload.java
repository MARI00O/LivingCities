package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Another player offers to sell a property to the receiver; the client asks for confirmation. */
public record PropertyOfferPayload(String property, Component label, String seller, long price) implements CustomPacketPayload {
    public static final Type<PropertyOfferPayload> TYPE = new Type<>(LivingCities.id("property_offer"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PropertyOfferPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), PropertyOfferPayload::property,
            ComponentSerialization.TRUSTED_STREAM_CODEC, PropertyOfferPayload::label,
            ByteBufCodecs.stringUtf8(64), PropertyOfferPayload::seller,
            ByteBufCodecs.VAR_LONG, PropertyOfferPayload::price,
            PropertyOfferPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PropertyOfferPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handlePropertyOffer(payload);
    }
}
