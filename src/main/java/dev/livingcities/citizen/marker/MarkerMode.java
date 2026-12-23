package dev.livingcities.citizen.marker;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** What the Citizen Marker assigns when a block is clicked. */
public enum MarkerMode implements StringRepresentable, Translatable {
    HOME,
    WORK;

    public static final Codec<MarkerMode> CODEC = StringRepresentable.fromEnum(MarkerMode::values);
    public static final StreamCodec<ByteBuf, MarkerMode> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(work -> work ? WORK : HOME, mode -> mode == WORK);

    public MarkerMode next() {
        return this == HOME ? WORK : HOME;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "item." + LivingCities.MOD_ID + ".citizen_marker.mode." + getSerializedName();
    }
}
