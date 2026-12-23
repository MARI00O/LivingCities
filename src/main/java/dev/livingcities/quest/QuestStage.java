package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Progress stage of an active quest. Finished or failed quests are removed from the save. */
public enum QuestStage implements StringRepresentable {
    /** Working on the objective. */
    ACTIVE,
    /** The objective is done; report back to the giver (lost pets). */
    RETURN;

    public static final Codec<QuestStage> CODEC = StringRepresentable.fromEnum(QuestStage::values);
    public static final StreamCodec<ByteBuf, QuestStage> STREAM_CODEC = LCStreamCodecs.ofEnum(values());

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
