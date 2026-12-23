package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.lang.Translatable;
import dev.livingcities.registry.LCPoiTypes;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

/**
 * Kinds of places citizens can give directions to and quests can point at. Shops, ATMs and benches are found
 * through the POI index; police means the patrol point of the nearest police citizen; home and workplace are the
 * citizen's own (used by quests only).
 */
public enum PlaceKind implements StringRepresentable, Translatable {
    SHOP(true),
    ATM(true),
    BENCH(true),
    POLICE(true),
    HOME(false),
    WORKPLACE(false);

    public static final Codec<PlaceKind> CODEC = StringRepresentable.fromEnum(PlaceKind::values);
    public static final StreamCodec<ByteBuf, PlaceKind> STREAM_CODEC = LCStreamCodecs.ofEnum(values());

    private final boolean directions;

    PlaceKind(boolean directions) {
        this.directions = directions;
    }

    /** Whether players can ask for directions to this kind of place. */
    public boolean offersDirections() {
        return directions;
    }

    /**
     * The nearest place of this kind seen from {@code from}, at least {@code minDistance} and at most {@code radius}
     * blocks away. {@code record} supplies home and workplace.
     */
    public Optional<BlockPos> find(ServerLevel level, @Nullable CitizenRecord record, BlockPos from, int radius, int minDistance) {
        double min = (double) minDistance * minDistance;
        double max = (double) radius * radius;
        return switch (this) {
            case SHOP -> nearestPoi(level, LCPoiTypes.SHOP_COUNTER.getKey(), from, radius, min);
            case ATM -> nearestPoi(level, LCPoiTypes.ATM.getKey(), from, radius, min);
            case BENCH -> nearestPoi(level, LCPoiTypes.PARK_BENCH.getKey(), from, radius, min);
            case POLICE -> {
                BlockPos best = null;
                double bestDistance = Double.MAX_VALUE;
                for (CitizenRecord other : CitizenManager.all(level.getServer())) {
                    if (!other.isPolice() || other.temporary()) {
                        continue;
                    }
                    GlobalPos spot = other.workplace().orElse(other.lastPos());
                    if (spot.dimension() != level.dimension()) {
                        continue;
                    }
                    double distance = spot.pos().distSqr(from);
                    if (distance >= min && distance <= max && distance < bestDistance) {
                        best = spot.pos();
                        bestDistance = distance;
                    }
                }
                yield Optional.ofNullable(best);
            }
            case HOME -> own(level, record == null ? Optional.empty() : record.home(), from, min, max);
            case WORKPLACE -> own(level, record == null ? Optional.empty() : record.workplace(), from, min, max);
        };
    }

    private static Optional<BlockPos> nearestPoi(ServerLevel level, ResourceKey<PoiType> type, BlockPos from, int radius, double min) {
        if (min <= 0.0D) {
            return level.getPoiManager().findClosest((Holder<PoiType> holder) -> holder.is(type), from, radius, PoiManager.Occupancy.ANY);
        }
        return CitizenPlaces.nearby(level, type, from, radius, 16).stream()
                .filter(pos -> pos.distSqr(from) >= min)
                .findFirst();
    }

    private static Optional<BlockPos> own(ServerLevel level, Optional<GlobalPos> place, BlockPos from, double min, double max) {
        return place.filter(pos -> pos.dimension() == level.dimension())
                .map(GlobalPos::pos)
                .filter(pos -> pos.distSqr(from) >= min && pos.distSqr(from) <= max);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "gui." + LivingCities.MOD_ID + ".place." + getSerializedName();
    }
}
