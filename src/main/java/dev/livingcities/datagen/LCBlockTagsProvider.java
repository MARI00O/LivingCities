package dev.livingcities.datagen;

import dev.livingcities.registry.LCTags;
import net.minecraft.world.level.block.Blocks;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/** Block tags (tool requirements and later gameplay tags). */
public final class LCBlockTagsProvider extends BlockTagsProvider {
    public LCBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                               ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, LivingCities.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LCBlocks.DIAGNOSTIC_TERMINAL.get(), LCBlocks.ATM.get(), LCBlocks.MAILBOX.get(),
                LCBlocks.CITY_MAILBOX.get(), LCBlocks.PARK_SWING.get(), LCBlocks.CITY_BENCH.get(), LCBlocks.PHONE_CHARGER.get());
        LCBlocks.streetBlocks().forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block));
        tag(BlockTags.NEEDS_IRON_TOOL).add(LCBlocks.ATM.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(LCBlocks.SHOP_COUNTER.get(), LCBlocks.PARK_BENCH.get(), LCBlocks.JOB_BOARD.get(),
                LCBlocks.PROPERTY_BOARD.get(), LCBlocks.MAILBOX.get());

        // Citizens sit on these (bottom stairs and slabs only, see CitizenPlaces.isSeat).
        tag(LCTags.Blocks.CITIZEN_SEATS).addTag(BlockTags.STAIRS).add(LCBlocks.PARK_BENCH.get(), LCBlocks.CITY_BENCH.get());
        // Citizens avoid walking on these when a path or pavement is available.
        tag(LCTags.Blocks.CITIZEN_OFF_ROAD)
                .addTag(BlockTags.DIRT)
                .addTag(BlockTags.SAND)
                .add(Blocks.FARMLAND, Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW, Blocks.GRAVEL, Blocks.CLAY, Blocks.SOUL_SAND,
                        Blocks.SOUL_SOIL, Blocks.HAY_BLOCK)
                // City roads: citizens keep to the sidewalks and cross at crosswalks only when they must.
                .add(LCBlocks.ASPHALT.get(), LCBlocks.ROAD_LINE_WHITE.get(), LCBlocks.ROAD_LINE_YELLOW.get());
        // Breaking these is vandalism when citizens see it (Stage 5 adds generated city buildings).
        tag(LCTags.Blocks.CITY_BLOCKS).add(LCBlocks.ATM.get(), LCBlocks.SHOP_COUNTER.get(), LCBlocks.PARK_BENCH.get(),
                LCBlocks.CITY_BENCH.get(), LCBlocks.JOB_BOARD.get(), LCBlocks.PROPERTY_BOARD.get());
        LCBlocks.streetBlocks().forEach(block -> tag(LCTags.Blocks.CITY_BLOCKS).add(block));

        // Stage 8 furniture.
        tag(BlockTags.MINEABLE_WITH_AXE).add(LCBlocks.FURNITURE_CATALOG.get());
        tag(LCTags.Blocks.CITY_BLOCKS).add(LCBlocks.FURNITURE_CATALOG.get());
        for (dev.livingcities.furniture.FurnitureCatalog.Entry entry : dev.livingcities.furniture.FurnitureCatalog.entries()) {
            net.minecraft.world.level.block.Block block = entry.block().get();
            switch (entry.type().material()) {
                case WOOD, FABRIC, PLANT -> tag(BlockTags.MINEABLE_WITH_AXE).add(block);
                case METAL, STONE, GLASS -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block);
            }
            if (entry.type().isSeat()) {
                tag(LCTags.Blocks.CITIZEN_SEATS).add(block);
            }
            if (entry.type().form() == dev.livingcities.furniture.FurnitureType.Form.BED) {
                tag(BlockTags.BEDS).add(block);
            }
        }
    }
}
