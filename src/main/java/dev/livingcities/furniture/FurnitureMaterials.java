package dev.livingcities.furniture;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Materials the edit mode can put on walls, floors and ceilings: the LivingCities wallpapers, tiles and parquets
 * followed by a selection of vanilla blocks.
 */
public final class FurnitureMaterials {
    private static List<Block> all;

    private FurnitureMaterials() {
    }

    public static List<Block> all() {
        if (all == null) {
            List<Block> list = new ArrayList<>();
            FurnitureCatalog.entries().stream().filter(entry -> entry.type().form() == FurnitureType.Form.MATERIAL)
                    .forEach(entry -> list.add(entry.getBlock()));
            Collections.addAll(list,
                    Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.CHERRY_PLANKS,
                    Blocks.JUNGLE_PLANKS, Blocks.ACACIA_PLANKS, Blocks.MANGROVE_PLANKS, Blocks.BAMBOO_PLANKS,
                    Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.BLACK_CONCRETE,
                    Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
                    Blocks.GREEN_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.BLUE_CONCRETE,
                    Blocks.PURPLE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.PINK_CONCRETE, Blocks.BROWN_CONCRETE,
                    Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA,
                    Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE,
                    Blocks.POLISHED_DIORITE, Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.SMOOTH_SANDSTONE,
                    Blocks.POLISHED_DEEPSLATE, Blocks.WHITE_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.BROWN_WOOL);
            all = Collections.unmodifiableList(list);
        }
        return all;
    }

    @Nullable
    public static Block byId(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return null;
        }
        Block block = BuiltInRegistries.BLOCK.get(location);
        return all().contains(block) ? block : null;
    }

    public static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
