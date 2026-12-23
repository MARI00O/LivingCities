package dev.livingcities.property;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Identifies one property of a generated city: a whole plot (private house, business plot) or one unit of a
 * building (apartment, office).
 * <p>
 * Written as {@code <city id>/<plot>/<unit>} with {@code unit = -1} for whole plots, e.g.
 * {@code livingcities:city_3_-2/41/-1}. Plot and unit ids never change for a generated city, so the id stays valid
 * for the lifetime of the world.
 */
public record PropertyId(ResourceLocation city, int plot, int unit) {
    public static final Codec<PropertyId> CODEC = Codec.STRING.comapFlatMap(text -> {
        PropertyId id = parse(text);
        return id == null ? DataResult.error(() -> "Invalid property id " + text) : DataResult.success(id);
    }, PropertyId::toString);

    public static final StreamCodec<ByteBuf, PropertyId> STREAM_CODEC = ByteBufCodecs.stringUtf8(256).map(
            text -> {
                PropertyId id = parse(text);
                return id == null ? new PropertyId(ResourceLocation.withDefaultNamespace("invalid"), -1, -1) : id;
            }, PropertyId::toString);

    /** Whether the property is a whole plot (house or business plot) rather than a unit of a building. */
    public boolean isPlot() {
        return unit < 0;
    }

    @Override
    public String toString() {
        return city + "/" + plot + "/" + unit;
    }

    /** Parses {@link #toString()} output; returns {@code null} for malformed text. */
    @Nullable
    public static PropertyId parse(@Nullable String text) {
        if (text == null) {
            return null;
        }
        int second = text.lastIndexOf('/');
        int first = second > 0 ? text.lastIndexOf('/', second - 1) : -1;
        if (first <= 0) {
            return null;
        }
        ResourceLocation city = ResourceLocation.tryParse(text.substring(0, first));
        if (city == null) {
            return null;
        }
        try {
            int plot = Integer.parseInt(text.substring(first + 1, second));
            int unit = Integer.parseInt(text.substring(second + 1));
            return plot < 0 || unit < -1 ? null : new PropertyId(city, plot, unit);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
