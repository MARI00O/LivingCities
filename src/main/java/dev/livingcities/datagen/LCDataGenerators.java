package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Registers all data providers. Run with {@code ./gradlew runData}; output goes to src/generated/resources. */
public final class LCDataGenerators {
    private LCDataGenerators() {
    }

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        ExistingFileHelper files = event.getExistingFileHelper();

        // Client assets
        generator.addProvider(event.includeClient(), new LCLanguageProvider(output, LCLanguageProvider.Language.EN_US));
        generator.addProvider(event.includeClient(), new LCLanguageProvider(output, LCLanguageProvider.Language.RU_RU));
        generator.addProvider(event.includeClient(), new LCBlockStateProvider(output, files));
        generator.addProvider(event.includeClient(), new LCItemModelProvider(output, files));
        generator.addProvider(event.includeClient(), new LCSoundDefinitionsProvider(output, files));

        // Server data
        generator.addProvider(event.includeServer(), new DatapackBuiltinEntriesProvider(output, lookup,
                new RegistrySetBuilder()
                        .add(LCDatapackRegistries.SHOP, DefaultShops::bootstrap)
                        .add(LCDatapackRegistries.NAME_POOL, DefaultNamePools::bootstrap)
                        .add(LCDatapackRegistries.DIALOGUE, DefaultDialogues::bootstrap)
                        .add(LCDatapackRegistries.QUEST, DefaultQuests::bootstrap)
                        .add(LCDatapackRegistries.JOB, DefaultJobs::bootstrap)
                        .add(Registries.STRUCTURE, DefaultWorldgen::structures)
                        .add(Registries.STRUCTURE_SET, DefaultWorldgen::structureSets),
                Set.of(LivingCities.MOD_ID)));
        generator.addProvider(event.includeServer(), new LCBiomeTagsProvider(output, lookup, files));
        LCBlockTagsProvider blockTags = generator.addProvider(event.includeServer(), new LCBlockTagsProvider(output, lookup, files));
        generator.addProvider(event.includeServer(), new LCItemTagsProvider(output, lookup, blockTags.contentsGetter(), files));
        generator.addProvider(event.includeServer(), new LCRecipeProvider(output, lookup));
        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(LCBlockLootProvider::new, LootContextParamSets.BLOCK)),
                lookup));
    }
}
