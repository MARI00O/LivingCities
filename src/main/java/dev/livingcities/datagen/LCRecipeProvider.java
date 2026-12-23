package dev.livingcities.datagen;

import dev.livingcities.registry.LCItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/** Crafting recipes. */
public final class LCRecipeProvider extends RecipeProvider {
    public LCRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, LCItems.DIAGNOSTIC_CARD.get())
                .requires(Items.PAPER)
                .requires(Items.GOLD_NUGGET)
                .requires(Items.REDSTONE)
                .unlockedBy("has_redstone", has(Items.REDSTONE))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, LCItems.DIAGNOSTIC_TERMINAL.get())
                .pattern("III")
                .pattern("IGI")
                .pattern("IRI")
                .define('I', Items.IRON_INGOT)
                .define('G', Items.GLASS_PANE)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, LCItems.DEBIT_CARD.get())
                .requires(Items.PAPER)
                .requires(Items.GOLD_NUGGET)
                .requires(Items.IRON_NUGGET)
                .unlockedBy("has_gold_nugget", has(Items.GOLD_NUGGET))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.ATM.get())
                .pattern("III")
                .pattern("IGI")
                .pattern("IDI")
                .define('I', Items.IRON_INGOT)
                .define('G', Items.GLASS_PANE)
                .define('D', Items.GOLD_INGOT)
                .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.JOB_BOARD.get())
                .pattern("PPP")
                .pattern("PBP")
                .pattern(" S ")
                .define('P', ItemTags.PLANKS)
                .define('B', Items.PAPER)
                .define('S', Items.STICK)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.PROPERTY_BOARD.get())
                .pattern("PPP")
                .pattern("PBP")
                .pattern(" S ")
                .define('P', ItemTags.PLANKS)
                .define('B', Items.MAP)
                .define('S', Items.STICK)
                .unlockedBy("has_map", has(Items.MAP))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.MAILBOX.get())
                .pattern("III")
                .pattern("ICI")
                .pattern(" F ")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.CHEST)
                .define('F', ItemTags.WOODEN_FENCES)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.CITY_MAILBOX.get())
                .pattern("IBI")
                .pattern("ICI")
                .pattern(" R ")
                .define('I', Items.IRON_INGOT)
                .define('B', Items.BLUE_DYE)
                .define('C', Items.CHEST)
                .define('R', Items.IRON_BARS)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.PARK_SWING.get())
                .pattern("III").pattern("C C").pattern("ISI")
                .define('I', Items.IRON_INGOT).define('C', Items.CHAIN).define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_chain", has(Items.CHAIN)).save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.PARK_BENCH.get(), 2)
                .pattern("SSS")
                .pattern("I I")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.CITY_BENCH.get(), 2)
                .pattern("SSS")
                .pattern("III")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.TRASH_BIN.get())
                .pattern("I I").pattern("B B").pattern(" I ")
                .define('I', Items.IRON_INGOT).define('B', Items.IRON_BARS)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT)).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, LCItems.WHEELED_BIN.get())
                .requires(LCItems.TRASH_BIN.get()).requires(Items.STONE_BUTTON, 2).requires(Items.BLACK_DYE)
                .unlockedBy("has_trash_bin", has(LCItems.TRASH_BIN.get())).save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.SHELTER_WINDOW.get(), 3)
                .pattern("IGI").pattern("IGI")
                .define('I', Items.IRON_NUGGET).define('G', Items.GLASS_PANE)
                .unlockedBy("has_pane", has(Items.GLASS_PANE)).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, LCItems.SHELTER_END.get())
                .requires(LCItems.SHELTER_WINDOW.get(), 2).requires(Items.IRON_INGOT)
                .unlockedBy("has_window", has(LCItems.SHELTER_WINDOW.get())).save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, LCItems.SHELTER_TIMETABLE.get())
                .requires(LCItems.SHELTER_END.get()).requires(Items.PAPER).requires(Items.CYAN_DYE)
                .unlockedBy("has_panel", has(LCItems.SHELTER_END.get())).save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.SHELTER_ROOF.get(), 5)
                .pattern("III").pattern("NGN")
                .define('I', Items.IRON_INGOT).define('N', Items.IRON_NUGGET).define('G', Items.GLOWSTONE_DUST)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT)).save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, LCItems.ENGAGEMENT_RING.get())
                .pattern(" D ")
                .pattern("G G")
                .pattern(" G ")
                .define('D', Items.DIAMOND)
                .define('G', Items.GOLD_INGOT)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(output);

        // Stage 11: smartphones, upgrades, the charger and cases
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, LCItems.SMARTPHONE_LITE.get())
                .pattern("IGI")
                .pattern("ICI")
                .pattern("IRI")
                .define('I', Items.IRON_NUGGET)
                .define('G', Items.GLASS_PANE)
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, LCItems.SMARTPHONE_PLUS.get())
                .requires(LCItems.SMARTPHONE_LITE.get())
                .requires(Items.GOLD_INGOT)
                .requires(Items.GOLD_INGOT)
                .requires(Items.AMETHYST_SHARD)
                .unlockedBy("has_smartphone_lite", has(LCItems.SMARTPHONE_LITE.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, LCItems.SMARTPHONE_PRO.get())
                .requires(LCItems.SMARTPHONE_PLUS.get())
                .requires(Items.DIAMOND)
                .requires(Items.DIAMOND)
                .requires(Items.ENDER_PEARL)
                .unlockedBy("has_smartphone_plus", has(LCItems.SMARTPHONE_PLUS.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, LCItems.PHONE_CHARGER.get())
                .pattern(" R ")
                .pattern("SCS")
                .define('R', Items.REDSTONE)
                .define('S', Items.SMOOTH_STONE_SLAB)
                .define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
                .save(output);
        for (dev.livingcities.phone.PhoneCase phoneCase : dev.livingcities.phone.PhoneCase.values()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, LCItems.phoneCase(phoneCase).get())
                    .requires(Items.LEATHER)
                    .requires(net.minecraft.world.item.DyeItem.byColor(net.minecraft.world.item.DyeColor.valueOf(phoneCase.name())))
                    .unlockedBy("has_leather", has(Items.LEATHER))
                    .save(output);
        }
    }
}
