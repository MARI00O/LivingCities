package dev.livingcities.social;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * How well a citizen knows one player. The first four levels follow from the friendship points of the pair
 * (see {@link RelationshipData#level()}); {@link #PARTNER} is reached by asking a close friend out and
 * {@link #SPOUSE} is reserved for the family stage (Stage 10).
 */
public enum Relationship implements StringRepresentable, Translatable {
    STRANGER,
    ACQUAINTANCE,
    FRIEND,
    CLOSE_FRIEND,
    PARTNER,
    SPOUSE;

    public static final Codec<Relationship> CODEC = StringRepresentable.fromEnum(Relationship::values);
    public static final StreamCodec<ByteBuf, Relationship> STREAM_CODEC = LCStreamCodecs.ofEnum(values());

    /** Whether this level is at least {@code other}. */
    public boolean atLeast(Relationship other) {
        return ordinal() >= other.ordinal();
    }

    /** Partner or spouse: set explicitly, never derived from points. */
    public boolean isRomantic() {
        return this == PARTNER || this == SPOUSE;
    }

    @Nullable
    public static Relationship byName(String name) {
        for (Relationship value : values()) {
            if (value.getSerializedName().equals(name)) {
                return value;
            }
        }
        return null;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "social." + LivingCities.MOD_ID + ".relationship." + getSerializedName();
    }
}
