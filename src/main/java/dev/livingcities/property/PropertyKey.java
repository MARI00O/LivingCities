package dev.livingcities.property;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Data component of a house key: the property it opens, the lock number it was cut for (changing the locks makes
 * older keys useless) and a label for the tooltip.
 */
public record PropertyKey(PropertyId property, int lock, Component label) {
    public static final Codec<PropertyKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PropertyId.CODEC.fieldOf("property").forGetter(PropertyKey::property),
            Codec.INT.fieldOf("lock").forGetter(PropertyKey::lock),
            ComponentSerialization.CODEC.fieldOf("label").forGetter(PropertyKey::label)
    ).apply(instance, PropertyKey::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PropertyKey> STREAM_CODEC = StreamCodec.composite(
            PropertyId.STREAM_CODEC.cast(), PropertyKey::property,
            ByteBufCodecs.VAR_INT, PropertyKey::lock,
            ComponentSerialization.STREAM_CODEC, PropertyKey::label,
            PropertyKey::new);
}
