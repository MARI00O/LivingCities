package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Data for the phone (Stage 11). {@code channel} names what it is: an app's data ({@code contacts}, {@code thread},
 * {@code map}…), the phone state ({@code home}, {@code badges}), an {@code open} request, a {@code notify} banner, an
 * incoming {@code call}, a taxi {@code ride} or a dead battery ({@code dead}). Texts inside are component JSON in the
 * player's language.
 */
public record PhoneStatePayload(String channel, CompoundTag data) implements CustomPacketPayload {
    public static final Type<PhoneStatePayload> TYPE = new Type<>(LivingCities.id("phone_state"));

    public static final StreamCodec<FriendlyByteBuf, PhoneStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32), PhoneStatePayload::channel,
            ByteBufCodecs.COMPOUND_TAG, PhoneStatePayload::data,
            PhoneStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PhoneStatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handlePhoneState(payload);
    }
}
