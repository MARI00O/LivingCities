package dev.livingcities.city.gen;

import dev.livingcities.city.gen.build.Build;
import dev.livingcities.city.gen.build.Canvas;
import dev.livingcities.city.gen.build.PlotBuilders;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One plot of a city (a building or an open space), rebuilt from the plan in every chunk it touches. */
public final class CityPlotPiece extends CityPiece {
    private final int plotId;

    public CityPlotPiece(CityPlan plan, PlotSpec plot) {
        super(LCWorldgen.CITY_PLOT_PIECE.get(), plan.geometry(), new BoundingBox(plot.minX(), plan.baseY() - 4,
                plot.minZ(), plot.maxX(), CityPlanner.topOf(plot, plan.baseY()), plot.maxZ()));
        this.plotId = plot.id();
    }

    public CityPlotPiece(CompoundTag tag) {
        super(LCWorldgen.CITY_PLOT_PIECE.get(), tag);
        this.plotId = tag.getInt("plot");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt("plot", plotId);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        plan(level, generator).ifPresent(plan -> {
            if (plotId >= 0 && plotId < plan.plots().size()) {
                PlotBuilders.build(new Build(new Canvas(level, chunkBox), plan, plan.plots().get(plotId)));
            }
        });
    }
}
