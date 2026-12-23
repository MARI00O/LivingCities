package dev.livingcities.datagen;

import dev.livingcities.city.gen.CityPlacement;
import dev.livingcities.city.gen.CityStructure;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.Map;
import java.util.Optional;

/** The city structure and its structure set (Stage 5). Sizes and rarity come from the gameplay config. */
public final class DefaultWorldgen {
    /** Placement salt of the city grid; changing it moves every city of existing seeds. */
    public static final int CITY_SALT = 1597463821;

    private DefaultWorldgen() {
    }

    public static void structures(BootstrapContext<Structure> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        context.register(LCWorldgen.CITY, new CityStructure(new Structure.StructureSettings(
                biomes.getOrThrow(LCWorldgen.HAS_CITY),
                Map.of(),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                TerrainAdjustment.NONE)));
    }

    public static void structureSets(BootstrapContext<StructureSet> context) {
        HolderGetter<Structure> structures = context.lookup(Registries.STRUCTURE);
        context.register(LCWorldgen.CITIES, new StructureSet(structures.getOrThrow(LCWorldgen.CITY),
                new CityPlacement(Vec3i.ZERO, StructurePlacement.FrequencyReductionMethod.DEFAULT, 1.0F, CITY_SALT,
                        Optional.empty())));
    }
}
