package dev.livingcities.city.gen;

import com.mojang.serialization.MapCodec;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.Optional;

/**
 * The city structure ({@code livingcities:city}). Each structure start is one tile of a city (see
 * {@link CityGeometry}); it holds the tile's ground and streets plus one piece per plot.
 */
public final class CityStructure extends Structure {
    public static final MapCodec<CityStructure> CODEC = simpleCodec(CityStructure::new);

    public CityStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        CityGeometry geometry = CityGeometry.forChunk(context.seed(), chunk.x, chunk.z, CityGenSettings.get());
        if (geometry == null) {
            return Optional.empty();
        }
        int[] tile = geometry.tileAtStartChunk(chunk.x, chunk.z);
        if (tile == null) {
            return Optional.empty();
        }
        Optional<CityPlan> plan = CityPlanner.plan(geometry, context.seed(), context.chunkGenerator(),
                context.randomState(), context.heightAccessor());
        if (plan.isEmpty()) {
            return Optional.empty();
        }
        CityPlan city = plan.get();
        BlockPos position = new BlockPos(chunk.getMiddleBlockX(), city.baseY() + 1, chunk.getMiddleBlockZ());
        return Optional.of(new GenerationStub(position, builder -> addPieces(builder, city, tile[0], tile[1])));
    }

    private static void addPieces(StructurePiecesBuilder builder, CityPlan plan, int tileX, int tileZ) {
        CityGeometry geometry = plan.geometry();
        builder.addPiece(new CityTilePiece(plan, tileX, tileZ));
        int minX = geometry.tileMinX(tileX);
        int maxX = geometry.tileMaxX(tileX);
        int minZ = geometry.tileMinZ(tileZ);
        int maxZ = geometry.tileMaxZ(tileZ);
        for (PlotSpec plot : plan.plots()) {
            int x = plot.centerX();
            int z = plot.centerZ();
            if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) {
                builder.addPiece(new CityPlotPiece(plan, plot));
            }
        }
    }

    @Override
    public StructureType<?> type() {
        return LCWorldgen.CITY_STRUCTURE.get();
    }
}
