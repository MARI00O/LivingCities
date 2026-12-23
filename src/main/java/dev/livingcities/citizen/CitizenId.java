package dev.livingcities.citizen;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;

import java.util.Locale;
import java.util.UUID;

/**
 * Stable identity of a citizen. It links the {@link CitizenRecord} in world saved data to the entity that
 * currently represents it (the entity's own UUID may change, e.g. after a dimension change).
 */
public record CitizenId(UUID uuid) {
    public static final Codec<CitizenId> CODEC = UUIDUtil.CODEC.xmap(CitizenId::new, CitizenId::uuid);
    public static final StreamCodec<ByteBuf, CitizenId> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(CitizenId::new, CitizenId::uuid);

    public static CitizenId random() {
        return new CitizenId(UUID.randomUUID());
    }

    /** First eight hexadecimal digits, used by commands to refer to a citizen. */
    public String shortId() {
        return uuid.toString().substring(0, 8).toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return uuid.toString();
    }
}
