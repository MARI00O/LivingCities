package dev.livingcities.city;

import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.CitySavedData;
import dev.livingcities.city.gen.CityGenSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

/** Access to the registered cities of the overworld. Server thread only. */
public final class CityRegistry {
    private CityRegistry() {
    }

    public static CitySavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CitySavedData.FACTORY, CitySavedData.NAME);
    }

    @Nullable
    public static CityRecord get(MinecraftServer server, ResourceLocation id) {
        return data(server).get(id);
    }

    /** The registered city whose area contains the position (overworld only). */
    public static Optional<CityRecord> cityAt(ServerLevel level, BlockPos pos) {
        return cityAt(level, pos.getX(), pos.getZ());
    }

    public static Optional<CityRecord> cityAt(ServerLevel level, int x, int z) {
        if (level.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }
        CitySavedData data = data(level.getServer());
        int regionChunks = data.regionChunks() > 0 ? data.regionChunks() : CityGenSettings.get().regionChunks();
        int regionX = Math.floorDiv(x >> 4, regionChunks);
        int regionZ = Math.floorDiv(z >> 4, regionChunks);
        CityRecord city = data.get(CityRecord.idFor(regionX, regionZ));
        return city != null && city.contains(x, z) ? Optional.of(city) : Optional.empty();
    }
}
