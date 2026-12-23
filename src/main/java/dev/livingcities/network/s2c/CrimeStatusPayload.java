package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Whether the police is chasing the player right now, and the unpaid fine in cents. Drives the HUD warning. */
public record CrimeStatusPayload(boolean chased, long fine) implements CustomPacketPayload {
    public static final Type<CrimeStatusPayload> TYPE = new Type<>(LivingCities.id("crime_status"));

    public static final StreamCodec<ByteBuf, CrimeStatusPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CrimeStatusPayload::chased,
            ByteBufCodecs.VAR_LONG, CrimeStatusPayload::fine,
            CrimeStatusPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CrimeStatusPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleCrimeStatus(payload);
    }
}
