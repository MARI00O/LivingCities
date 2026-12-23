package dev.livingcities.citizen.marker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;
import java.util.UUID;

/**
 * State of a Citizen Marker: its mode and the selected citizen. Name, home and workplace are a snapshot for the
 * tooltip; the citizen record on the server is always authoritative.
 */
public record MarkerData(MarkerMode mode, Optional<UUID> citizen, String citizenName, Optional<GlobalPos> home,
                         Optional<GlobalPos> work) {
    public static final MarkerData EMPTY = new MarkerData(MarkerMode.HOME, Optional.empty(), "", Optional.empty(), Optional.empty());

    public static final Codec<MarkerData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MarkerMode.CODEC.optionalFieldOf("mode", MarkerMode.HOME).forGetter(MarkerData::mode),
            UUIDUtil.CODEC.optionalFieldOf("citizen").forGetter(MarkerData::citizen),
            Codec.STRING.optionalFieldOf("citizen_name", "").forGetter(MarkerData::citizenName),
            GlobalPos.CODEC.optionalFieldOf("home").forGetter(MarkerData::home),
            GlobalPos.CODEC.optionalFieldOf("work").forGetter(MarkerData::work)
    ).apply(instance, MarkerData::new));

    public static final StreamCodec<ByteBuf, MarkerData> STREAM_CODEC = StreamCodec.composite(
            MarkerMode.STREAM_CODEC, MarkerData::mode,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), MarkerData::citizen,
            ByteBufCodecs.stringUtf8(64), MarkerData::citizenName,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC), MarkerData::home,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC), MarkerData::work,
            MarkerData::new);

    public MarkerData withMode(MarkerMode newMode) {
        return new MarkerData(newMode, citizen, citizenName, home, work);
    }

    public MarkerData withCitizen(UUID id, String name, Optional<GlobalPos> newHome, Optional<GlobalPos> newWork) {
        String trimmed = name.length() > 64 ? name.substring(0, 64) : name;
        return new MarkerData(mode, Optional.of(id), trimmed, newHome, newWork);
    }

    public MarkerData withoutCitizen() {
        return new MarkerData(mode, Optional.empty(), "", Optional.empty(), Optional.empty());
    }
}
