package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A temporary HUD marker, e.g. after asking a citizen for directions. */
public record WaypointPayload(BlockPos pos, Component label, int ticks) implements CustomPacketPayload {
    public static final Type<WaypointPayload> TYPE = new Type<>(LivingCities.id("waypoint"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WaypointPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WaypointPayload::pos,
            ComponentSerialization.TRUSTED_STREAM_CODEC, WaypointPayload::label,
            ByteBufCodecs.VAR_INT, WaypointPayload::ticks,
            WaypointPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WaypointPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleWaypoint(payload);
    }
}
