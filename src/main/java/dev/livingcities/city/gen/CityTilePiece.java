package dev.livingcities.city.gen;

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

/**
 * The ground of one city tile: levels the terrain, blends the city edge into the landscape and lays streets with
 * their furniture. The first tile placed also triggers the registration of the city.
 */
public final class CityTilePiece extends CityPiece {
    private final int tileX;
    private final int tileZ;

    public CityTilePiece(CityPlan plan, int tileX, int tileZ) {
        super(LCWorldgen.CITY_TILE_PIECE.get(), plan.geometry(), box(plan, tileX, tileZ));
        this.tileX = tileX;
        this.tileZ = tileZ;
    }

    public CityTilePiece(CompoundTag tag) {
        super(LCWorldgen.CITY_TILE_PIECE.get(), tag);
        this.tileX = tag.getInt("tile_x");
        this.tileZ = tag.getInt("tile_z");
    }

    private static BoundingBox box(CityPlan plan, int tileX, int tileZ) {
        CityGeometry g = plan.geometry();
        int last = g.tiles() - 1;
        int minX = g.tileMinX(tileX) - (tileX == 0 ? CityGeometry.BLEND : 0);
        int minZ = g.tileMinZ(tileZ) - (tileZ == 0 ? CityGeometry.BLEND : 0);
        int maxX = g.tileMaxX(tileX) + (tileX == last ? CityGeometry.BLEND : 0);
        int maxZ = g.tileMaxZ(tileZ) + (tileZ == last ? CityGeometry.BLEND : 0);
        return new BoundingBox(minX, plan.baseY() - 48, minZ, maxX, plan.baseY() + 64, maxZ);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt("tile_x", tileX);
        tag.putInt("tile_z", tileZ);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        plan(level, generator).ifPresent(plan -> {
            CityRegistration.request(level, plan);
            StreetGen.generate(level, plan, chunkBox, boundingBox);
        });
    }
}
