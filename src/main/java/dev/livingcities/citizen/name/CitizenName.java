package dev.livingcities.citizen.name;

import com.mojang.serialization.Codec;
import net.minecraft.util.RandomSource;

/**
 * Language-independent name of a citizen: two indices into the lists of a {@link NamePool}.
 * The visible text is resolved per viewer language (see {@link CitizenNames}), so an English-speaking player
 * sees a name from the English pool and a Russian-speaking player one from the Russian pool. Indices wrap around
 * the list sizes, so datapacks may add or remove names at any time.
 */
public record CitizenName(int first, int last) {
    public static final int MAX_INDEX = 0xFFFF;
    public static final Codec<CitizenName> CODEC = Codec.INT.xmap(CitizenName::unpack, CitizenName::pack);

    public CitizenName {
        first &= MAX_INDEX;
        last &= MAX_INDEX;
    }

    public static CitizenName random(RandomSource random) {
        return new CitizenName(random.nextInt(MAX_INDEX + 1), random.nextInt(MAX_INDEX + 1));
    }

    public int pack() {
        return (first << 16) | last;
    }

    public static CitizenName unpack(int packed) {
        return new CitizenName(packed >>> 16, packed & MAX_INDEX);
    }
}
