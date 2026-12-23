package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/** Item tags: what citizens think of gifts ({@code livingcities:gifts/*}). */
public final class LCItemTagsProvider extends ItemTagsProvider {
    public LCItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                              CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper files) {
        super(output, lookup, blockTags, LivingCities.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(LCTags.Items.GIFTS_LOVED).add(Items.CAKE, Items.DIAMOND, Items.EMERALD, Items.GOLDEN_APPLE, Items.PUMPKIN_PIE,
                Items.MUSIC_DISC_CAT, Items.AMETHYST_SHARD, Items.HONEY_BOTTLE);
        tag(LCTags.Items.GIFTS_LIKED).addTag(ItemTags.SMALL_FLOWERS)
                .add(Items.BREAD, Items.APPLE, Items.COOKIE, Items.BAKED_POTATO, Items.COOKED_BEEF, Items.COOKED_CHICKEN,
                        Items.SWEET_BERRIES, Items.GOLD_INGOT, Items.BOOK, Items.MELON_SLICE, Items.GLOW_BERRIES);
        tag(LCTags.Items.GIFTS_DISLIKED).add(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.BONE,
                Items.DIRT, Items.GRAVEL, Items.PUFFERFISH, Items.SLIME_BALL, Items.GUNPOWDER);
        tag(LCTags.Items.GIFTS_CHILD_LOVED).add(Items.COOKIE, Items.CAKE, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE,
                Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE, Items.EGG, Items.SNOWBALL, Items.SLIME_BALL);
    }
}
