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

import java.util.List;

/**
 * State of the player's home edit mode: whether it is on, which home it edits, the furniture stored there and
 * the current renovation prices. Sent when the mode starts or ends and whenever the home's storage changes (to every
 * player editing the same home).
 *
 * @param areaMin      lowest corner of the home's area (pieces must stay inside)
 * @param areaMax      highest corner of the home's area
 * @param materialCost price of repainting one block, in cents
 * @param variantPercent price of changing a piece's variant, in percent of its store price
 * @param deliveries   store orders still on their way to this home
 */
public record FurnitureEditStatePayload(boolean active, String home, Component label, BlockPos areaMin, BlockPos areaMax,
                                        List<Stored> stored, long materialCost, int variantPercent, int deliveries) implements CustomPacketPayload {
    public static final Type<FurnitureEditStatePayload> TYPE = new Type<>(LivingCities.id("furniture_edit_state"));

    /** Stored pieces of one block id. */
    public record Stored(String id, int count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Stored> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(128), Stored::id,
                ByteBufCodecs.VAR_INT, Stored::count,
                Stored::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FurnitureEditStatePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public FurnitureEditStatePayload decode(RegistryFriendlyByteBuf buf) {
            boolean active = buf.readBoolean();
            String home = buf.readUtf(256);
            Component label = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
            BlockPos areaMin = buf.readBlockPos();
            BlockPos areaMax = buf.readBlockPos();
            List<Stored> stored = Stored.STREAM_CODEC.apply(ByteBufCodecs.list(1024)).decode(buf);
            long materialCost = buf.readVarLong();
            int variantPercent = buf.readVarInt();
            int deliveries = buf.readVarInt();
            return new FurnitureEditStatePayload(active, home, label, areaMin, areaMax, stored, materialCost, variantPercent, deliveries);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, FurnitureEditStatePayload payload) {
            buf.writeBoolean(payload.active);
            buf.writeUtf(payload.home, 256);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, payload.label);
            buf.writeBlockPos(payload.areaMin);
            buf.writeBlockPos(payload.areaMax);
            Stored.STREAM_CODEC.apply(ByteBufCodecs.list(1024)).encode(buf, payload.stored);
            buf.writeVarLong(payload.materialCost);
            buf.writeVarInt(payload.variantPercent);
            buf.writeVarInt(payload.deliveries);
        }
    };

    public static FurnitureEditStatePayload inactive() {
        return new FurnitureEditStatePayload(false, "", Component.empty(), BlockPos.ZERO, BlockPos.ZERO, List.of(), 0L, 0, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FurnitureEditStatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleFurnitureEditState(payload);
    }
}
