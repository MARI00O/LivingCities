package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Top-down plan of one floor of a property for the Real Estate screen: {@code width × depth} cells, row by row from
 * north to south, each a {@code PropertyPlans} cell code.
 *
 * @param live whether the plan was read from the world (otherwise it was drawn from the city records)
 */
public record PropertyPlanPayload(String property, int floor, int floors, int width, int depth, byte[] cells, boolean live)
        implements CustomPacketPayload {
    /** Largest plan sent (64 × 64 cells). */
    public static final int MAX_CELLS = 64 * 64;
    public static final Type<PropertyPlanPayload> TYPE = new Type<>(LivingCities.id("property_plan"));

    public static final StreamCodec<ByteBuf, PropertyPlanPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                ByteBufCodecs.stringUtf8(256).encode(buf, payload.property);
                ByteBufCodecs.VAR_INT.encode(buf, payload.floor);
                ByteBufCodecs.VAR_INT.encode(buf, payload.floors);
                ByteBufCodecs.VAR_INT.encode(buf, payload.width);
                ByteBufCodecs.VAR_INT.encode(buf, payload.depth);
                ByteBufCodecs.byteArray(MAX_CELLS).encode(buf, payload.cells);
                ByteBufCodecs.BOOL.encode(buf, payload.live);
            },
            buf -> new PropertyPlanPayload(ByteBufCodecs.stringUtf8(256).decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.byteArray(MAX_CELLS).decode(buf), ByteBufCodecs.BOOL.decode(buf)));

    /** The cell code at column {@code x}, row {@code z}. */
    public int cell(int x, int z) {
        int index = z * width + x;
        return x < 0 || z < 0 || x >= width || z >= depth || index >= cells.length ? 0 : cells[index];
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PropertyPlanPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handlePropertyPlan(payload);
    }
}
