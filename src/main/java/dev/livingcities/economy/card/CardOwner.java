package dev.livingcities.economy.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/** Data component: the account a debit card is linked to. */
public record CardOwner(UUID id, String name) {
    public static final Codec<CardOwner> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(CardOwner::id),
            Codec.STRING.fieldOf("name").forGetter(CardOwner::name)
    ).apply(instance, CardOwner::new));

    public static final StreamCodec<ByteBuf, CardOwner> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, CardOwner::id,
            ByteBufCodecs.stringUtf8(16), CardOwner::name,
            CardOwner::new);
}
