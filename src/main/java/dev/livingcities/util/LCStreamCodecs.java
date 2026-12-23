package dev.livingcities.util;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Shared network codecs. */
public final class LCStreamCodecs {
    private LCStreamCodecs() {
    }

    /** Encodes an enum by ordinal and rejects unknown ids instead of silently mapping them. */
    public static <E extends Enum<E>> StreamCodec<ByteBuf, E> ofEnum(E[] values) {
        E[] copy = values.clone();
        return ByteBufCodecs.VAR_INT.map(id -> {
            if (id < 0 || id >= copy.length) {
                throw new DecoderException("Unknown enum id " + id + " for " + copy.getClass().getComponentType().getSimpleName());
            }
            return copy[id];
        }, Enum::ordinal);
    }
}
