package dev.livingcities.social;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Finds the city at a position: a generated city, or {@link CityRef#DEFAULT} outside of all cities. */
public final class CityLookup {
    private CityLookup() {
    }

    public static CityRef cityAt(ServerLevel level, BlockPos pos) {
        return CityRegistry.cityAt(level, pos).map(CityRecord::ref).orElse(CityRef.DEFAULT);
    }

    /** Display name of a city in the given language. */
    public static Component name(MinecraftServer server, CityRef ref, String language) {
        CityRecord city = ref.equals(CityRef.DEFAULT) ? null : CityRegistry.get(server, ref.id());
        return city != null ? Component.literal(city.name(language)) : Component.translatable(ref.nameKey());
    }
}
