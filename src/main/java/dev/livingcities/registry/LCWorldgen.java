package dev.livingcities.registry;

import dev.livingcities.LivingCities;
import dev.livingcities.city.gen.CityPlacement;
import dev.livingcities.city.gen.CityPlotPiece;
import dev.livingcities.city.gen.CityStructure;
import dev.livingcities.city.gen.CityTilePiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** World generation types of the city structure (Stage 5). The structure itself is datapack content. */
public final class LCWorldgen {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, LivingCities.MOD_ID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, LivingCities.MOD_ID);
    public static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, LivingCities.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<CityStructure>> CITY_STRUCTURE =
            STRUCTURE_TYPES.register("city", () -> () -> CityStructure.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<CityPlacement>> CITY_PLACEMENT =
            STRUCTURE_PLACEMENTS.register("city_grid", () -> () -> CityPlacement.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CITY_TILE_PIECE =
            STRUCTURE_PIECES.register("city_tile", () -> (StructurePieceType.ContextlessType) CityTilePiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CITY_PLOT_PIECE =
            STRUCTURE_PIECES.register("city_plot", () -> (StructurePieceType.ContextlessType) CityPlotPiece::new);

    /** The city structure ({@code /locate structure livingcities:city}). */
    public static final ResourceKey<Structure> CITY = ResourceKey.create(Registries.STRUCTURE, LivingCities.id("city"));
    public static final ResourceKey<StructureSet> CITIES = ResourceKey.create(Registries.STRUCTURE_SET, LivingCities.id("cities"));
    /** Biomes cities may stand in. */
    public static final TagKey<Biome> HAS_CITY = TagKey.create(Registries.BIOME, LivingCities.id("has_structure/city"));

    private LCWorldgen() {
    }
}
