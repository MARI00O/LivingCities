package dev.livingcities.city.gen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.Optional;

/** Common part of city pieces: they remember their city's geometry and rebuild the plan when placed. */
abstract class CityPiece extends StructurePiece {
    protected final CityGeometry geometry;

    protected CityPiece(StructurePieceType type, CityGeometry geometry, BoundingBox box) {
        super(type, 0, box);
        this.geometry = geometry;
    }

    protected CityPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
        int[] g = tag.getIntArray("city");
        // Pieces saved before Stage 12 have no generator version: they belong to version 1 cities.
        this.geometry = g.length == 6 ? new CityGeometry(g[0], g[1], g[2], g[3], g[4], g[5], 1)
                : g.length == 7 ? new CityGeometry(g[0], g[1], g[2], g[3], g[4], g[5], g[6]) : null;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putIntArray("city", new int[]{geometry.regionX(), geometry.regionZ(), geometry.originX(),
                geometry.originZ(), geometry.cells(), geometry.maxFloors(), geometry.genVersion()});
    }

    protected Optional<CityPlan> plan(WorldGenLevel level, ChunkGenerator generator) {
        if (geometry == null) {
            return Optional.empty();
        }
        return CityPlanner.plan(geometry, level.getSeed(), generator, level.getLevel().getChunkSource().randomState(), level);
    }
}
