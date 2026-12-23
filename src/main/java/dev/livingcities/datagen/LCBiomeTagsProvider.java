package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.tags.BiomeTags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/** Biome tags. Cities may start in any overworld biome; the planner rejects oceans, rivers and steep terrain. */
public final class LCBiomeTagsProvider extends BiomeTagsProvider {
    public LCBiomeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                               ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, LivingCities.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(LCWorldgen.HAS_CITY).addTag(BiomeTags.IS_OVERWORLD);
    }
}
