package dev.livingcities.datagen;

import dev.livingcities.registry.LCDataComponents;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import dev.livingcities.economy.atm.AtmBlock;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/** Block loot tables. Every LivingCities block must be covered, or datagen fails. */
public final class LCBlockLootProvider extends BlockLootSubProvider {
    public LCBlockLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(LCBlocks.DIAGNOSTIC_TERMINAL.get());
        // Only the lower half of the two-block ATM drops the item.
        add(LCBlocks.ATM.get(), createSinglePropConditionTable(LCBlocks.ATM.get(), AtmBlock.HALF, DoubleBlockHalf.LOWER));
        dropSelf(LCBlocks.PARK_SWING.get());
        dropSelf(LCBlocks.PARK_BENCH.get());
        dropSelf(LCBlocks.CITY_BENCH.get());
        dropSelf(LCBlocks.JOB_BOARD.get());
        dropSelf(LCBlocks.PROPERTY_BOARD.get());
        dropSelf(LCBlocks.MAILBOX.get());
        dropSelf(LCBlocks.CITY_MAILBOX.get());
        dropSelf(LCBlocks.PHONE_CHARGER.get());
        add(LCBlocks.LITTER.get(), noDrop());
        // Stage 8 furniture: two-block pieces drop from their main block only.
        dropSelf(LCBlocks.FURNITURE_CATALOG.get());
        for (dev.livingcities.furniture.FurnitureCatalog.Entry entry : dev.livingcities.furniture.FurnitureCatalog.entries()) {
            Block block = entry.block().get();
            switch (entry.type().form()) {
                case TALL -> add(block, createSinglePropConditionTable(block, dev.livingcities.furniture.FurnitureBlock.HALF, DoubleBlockHalf.LOWER));
                case LONG -> add(block, createSinglePropConditionTable(block, dev.livingcities.furniture.FurnitureBlock.PART,
                        net.minecraft.world.level.block.state.properties.BedPart.FOOT));
                case BED -> add(block, createSinglePropConditionTable(block, dev.livingcities.furniture.FurnitureBlock.PART,
                        net.minecraft.world.level.block.state.properties.BedPart.HEAD));
                default -> dropSelf(block);
            }
        }
        LCBlocks.streetBlocks().forEach(this::dropSelf);
        // The counter keeps its shop assignment when broken (stock is reset).
        add(LCBlocks.SHOP_COUNTER.get(), block -> LootTable.lootTable().withPool(applyExplosionCondition(block,
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(block)
                                .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                        .include(LCDataComponents.SHOP_ID.get()))))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return LCBlocks.BLOCKS.getEntries().stream().<Block>map(holder -> holder.get()).toList();
    }
}
