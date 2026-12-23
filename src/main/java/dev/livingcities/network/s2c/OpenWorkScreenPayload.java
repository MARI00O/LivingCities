package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Opens the work screen, e.g. when the player right-clicks a customer waiting at the counter. With
 * {@code closeWhenDone} the screen closes by itself once the current task is finished, so the player sees the
 * customer leave.
 */
public record OpenWorkScreenPayload(boolean closeWhenDone) implements CustomPacketPayload {
    public static final Type<OpenWorkScreenPayload> TYPE = new Type<>(LivingCities.id("open_work_screen"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenWorkScreenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OpenWorkScreenPayload::closeWhenDone,
            OpenWorkScreenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenWorkScreenPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleOpenWorkScreen(payload);
    }
}
