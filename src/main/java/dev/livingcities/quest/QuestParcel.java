package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Data component of a quest parcel.
 *
 * @param quest     id of the delivery {@link QuestInstance}
 * @param label     what the parcel contains (shown as the item name)
 * @param recipient the recipient's name, for the tooltip
 */
public record QuestParcel(UUID quest, Component label, String recipient) {
    public static final Codec<QuestParcel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("quest").forGetter(QuestParcel::quest),
            ComponentSerialization.CODEC.fieldOf("label").forGetter(QuestParcel::label),
            Codec.STRING.fieldOf("recipient").forGetter(QuestParcel::recipient)
    ).apply(instance, QuestParcel::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuestParcel> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, QuestParcel::quest,
            ComponentSerialization.STREAM_CODEC, QuestParcel::label,
            ByteBufCodecs.stringUtf8(128), QuestParcel::recipient,
            QuestParcel::new);
}
