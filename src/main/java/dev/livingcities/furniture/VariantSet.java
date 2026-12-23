package dev.livingcities.furniture;

import java.util.List;

/**
 * The colour, wood or picture choices of one furniture type. Every variant is its own block; their models differ
 * only in one texture variable ({@link #textureKey}), which points to {@code block/furniture/<prefix><variant>}.
 *
 * @param textureKey    model texture variable swapped per variant (e.g. {@code wood}); unused for single variants
 * @param texturePrefix texture file prefix (e.g. {@code wood_})
 * @param ids           variant ids in catalog order; a single {@code ""} means the type has no variants
 */
public record VariantSet(String textureKey, String texturePrefix, List<String> ids) {
    public static final List<String> WOOD_IDS = List.of("oak", "spruce", "birch", "dark_oak", "cherry", "white");
    public static final List<String> FABRIC_IDS = List.of("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink");

    public static final VariantSet NONE = new VariantSet("", "", List.of(""));
    public static final VariantSet WOOD = new VariantSet("wood", "wood_", WOOD_IDS);
    public static final VariantSet FABRIC = new VariantSet("fabric", "fabric_", FABRIC_IDS);
    public static final VariantSet FINISH = new VariantSet("finish", "finish_", List.of("white", "steel", "black"));
    public static final VariantSet PLANTS = new VariantSet("plant", "plant_",
            List.of("ficus", "monstera", "cactus", "palm", "fern", "flowers"));
    public static final VariantSet PAINTINGS = new VariantSet("art", "painting_",
            List.of("landscape", "sunset", "portrait", "abstract", "sea", "city", "flowers", "mountains"));
    public static final VariantSet WALLPAPER = new VariantSet("all", "wallpaper_",
            List.of("cream_stripes", "blue_damask", "green_floral", "pink_dots", "gray_geometric", "red_classic",
                    "beige_plaid", "teal_waves"));
    public static final VariantSet FLOOR_TILE = new VariantSet("all", "floor_tile_", List.of("white", "checker", "blue", "terracotta", "concrete", "hazard"));
    public static final VariantSet PARQUET = new VariantSet("all", "parquet_", WOOD_IDS);

    public static VariantSet fabric(String... ids) {
        return new VariantSet("fabric", "fabric_", List.of(ids));
    }

    public static VariantSet finish(String... ids) {
        return new VariantSet("finish", "finish_", List.of(ids));
    }

    public boolean single() {
        return ids.size() == 1;
    }

    /** Texture of a variant, relative to {@code textures/block/}. */
    public String texture(String variant) {
        return "furniture/" + texturePrefix + variant;
    }
}
