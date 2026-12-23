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

import java.util.List;

/**
 * Opens the furniture store screen.
 *
 * @param homes            homes the player can have furniture delivered to
 * @param priceMultiplier  configured multiplier on all furniture prices
 * @param deliveryMinutes  real minutes a delivery takes
 */
public record FurnitureStorePayload(List<Home> homes, double priceMultiplier, int deliveryMinutes) implements CustomPacketPayload {
    public static final Type<FurnitureStorePayload> TYPE = new Type<>(LivingCities.id("furniture_store"));

    public record Home(String id, Component label) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Home> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Home::id,
                ComponentSerialization.TRUSTED_STREAM_CODEC, Home::label,
                Home::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FurnitureStorePayload> STREAM_CODEC = StreamCodec.composite(
            Home.STREAM_CODEC.apply(ByteBufCodecs.list(64)), FurnitureStorePayload::homes,
            ByteBufCodecs.DOUBLE, FurnitureStorePayload::priceMultiplier,
            ByteBufCodecs.VAR_INT, FurnitureStorePayload::deliveryMinutes,
            FurnitureStorePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FurnitureStorePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleFurnitureStore(payload);
    }
}
