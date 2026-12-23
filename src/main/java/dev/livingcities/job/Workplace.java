package dev.livingcities.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.lang.LCLang;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Optional;

/**
 * Where a job is done: a building of a generated city or an open area around the job board or employer that hired
 * the player outside a city.
 *
 * @param anchor the entrance of the building (or the hiring point): route starts and waypoints point here
 * @param area   the region that counts as being at work
 * @param city   the generated city, if any
 * @param plot   the plot id inside the city, or -1
 * @param type   the building type, if the workplace is a city building
 */
public record Workplace(ResourceKey<Level> dimension, BlockPos anchor, BoundingBox area, Optional<ResourceLocation> city,
                        int plot, Optional<PlotType> type) {
    public static final Codec<Workplace> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Workplace::dimension),
            BlockPos.CODEC.fieldOf("anchor").forGetter(Workplace::anchor),
            BoundingBox.CODEC.fieldOf("area").forGetter(Workplace::area),
            ResourceLocation.CODEC.optionalFieldOf("city").forGetter(Workplace::city),
            Codec.INT.optionalFieldOf("plot", -1).forGetter(Workplace::plot),
            PlotType.CODEC.optionalFieldOf("type").forGetter(Workplace::type)
    ).apply(instance, Workplace::new));

    /** A building of a generated city; the area is the plot plus {@code margin} blocks around it. */
    public static Workplace ofPlot(CityRecord city, PlotRecord plot, int margin) {
        BoundingBox b = plot.bounds();
        BoundingBox area = new BoundingBox(b.minX() - margin, b.minY() - Math.max(2, margin), b.minZ() - margin,
                b.maxX() + margin, b.maxY() + margin, b.maxZ() + margin);
        BlockPos anchor = plot.entrances().isEmpty()
                ? new BlockPos((b.minX() + b.maxX()) / 2, b.minY() + 1, (b.minZ() + b.maxZ()) / 2)
                : plot.entrances().getFirst();
        return new Workplace(Level.OVERWORLD, anchor, area, Optional.of(city.id()), plot.id(), Optional.of(plot.type()));
    }

    /** An open workplace around a point (outside generated cities). */
    public static Workplace open(ResourceKey<Level> dimension, BlockPos center, int radius) {
        BoundingBox area = new BoundingBox(center.getX() - radius, center.getY() - 16, center.getZ() - radius,
                center.getX() + radius, center.getY() + 24, center.getZ() + radius);
        return new Workplace(dimension, center.immutable(), area, Optional.empty(), -1, Optional.empty());
    }

    /** Identifies the workplace for teams: everyone with the same job and key works together. */
    public String key() {
        return dimension.location() + "@" + city.map(ResourceLocation::toString).orElse("-") + "#" + plot + "@"
                + (plot >= 0 ? "" : Long.toString(anchor.asLong()));
    }

    public boolean sameAs(Workplace other) {
        return key().equals(other.key());
    }

    public boolean contains(ServerPlayer player) {
        return player.level().dimension() == dimension && area.isInside(player.blockPosition());
    }

    /** The area grown by {@code extra} blocks horizontally (fields around a farm). */
    public boolean containsWithin(ResourceKey<Level> dim, BlockPos pos, int extra) {
        return dim == dimension && pos.getX() >= area.minX() - extra && pos.getX() <= area.maxX() + extra
                && pos.getZ() >= area.minZ() - extra && pos.getZ() <= area.maxZ() + extra
                && pos.getY() >= area.minY() - 8 && pos.getY() <= area.maxY() + 8;
    }

    /** "Cafe, Riverton" or "Workplace at 120, 64, -30". */
    public Component label(MinecraftServer server, String language) {
        if (city.isPresent() && type.isPresent()) {
            CityRecord record = CityRegistry.get(server, city.get());
            Component cityName = record == null ? Component.literal(city.get().getPath()) : Component.literal(record.name(language));
            return Component.translatable(LCLang.JOB_WORKPLACE_CITY, type.get().component(), cityName);
        }
        return Component.translatable(LCLang.JOB_WORKPLACE_OPEN, anchor.getX(), anchor.getY(), anchor.getZ());
    }
}
