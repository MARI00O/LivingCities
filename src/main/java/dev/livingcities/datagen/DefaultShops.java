package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopOffer;
import dev.livingcities.registry.LCItems;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/**
 * Built-in shop definitions written to {@code data/livingcities/livingcities/shop/}. Datapacks can override
 * them or add new shops with the same JSON format. Prices are in cents.
 */
public final class DefaultShops {
    public static final ResourceKey<ShopDefinition> GENERAL_STORE = key("general_store");
    public static final ResourceKey<ShopDefinition> HARDWARE_STORE = key("hardware_store");
    public static final ResourceKey<ShopDefinition> GROCERY = key("grocery");
    public static final ResourceKey<ShopDefinition> CLOTHING_STORE = key("clothing_store");
    public static final ResourceKey<ShopDefinition> PHARMACY = key("pharmacy");
    public static final ResourceKey<ShopDefinition> BAKERY = key("bakery");
    public static final ResourceKey<ShopDefinition> CAFE = key("cafe");
    public static final ResourceKey<ShopDefinition> GAS_STATION = key("gas_station");
    /** Stage 8: small decor sold over the counter (big pieces are ordered at the catalog stand). */
    public static final ResourceKey<ShopDefinition> FURNITURE_STORE = key("furniture_store");

    private static final int ONE_DAY = 24_000;

    private DefaultShops() {
    }

    public static void bootstrap(BootstrapContext<ShopDefinition> context) {
        context.register(GENERAL_STORE, new ShopDefinition(Component.translatable(LCLang.SHOP_GENERAL_STORE), ONE_DAY, List.of(
                offer(Items.BREAD, 1, 250, 80, 32, 16),
                offer(Items.APPLE, 1, 150, 50, 32, 16),
                offer(Items.CARROT, 1, 120, 40, 64, 32),
                offer(Items.BAKED_POTATO, 1, 180, 60, 32, 16),
                offer(Items.COOKED_CHICKEN, 1, 450, 150, 16, 8),
                offer(Items.COOKED_BEEF, 1, 600, 200, 16, 8),
                offer(Items.COOKIE, 4, 300, 0, 24, 12),
                offer(Items.PUMPKIN_PIE, 1, 500, 0, 8, 4),
                offer(Items.MILK_BUCKET, 1, 400, 0, 8, 4),
                offer(Items.SUGAR, 1, 80, 30, 32, 16),
                offer(Items.WHEAT, 1, 0, 25, 128, 64))));

        context.register(HARDWARE_STORE, new ShopDefinition(Component.translatable(LCLang.SHOP_HARDWARE_STORE), ONE_DAY, List.of(
                offer(Items.TORCH, 8, 300, 0, 32, 16),
                offer(Items.LANTERN, 1, 1_500, 0, 8, 4),
                offer(Items.OAK_PLANKS, 16, 800, 200, 32, 16),
                offer(Items.STONE_BRICKS, 16, 1_200, 0, 16, 8),
                offer(Items.GLASS, 8, 1_000, 0, 16, 8),
                offer(Items.LADDER, 4, 600, 0, 16, 8),
                offer(Items.COAL, 1, 400, 150, 32, 16),
                offer(Items.IRON_INGOT, 1, 2_500, 1_200, 16, 8),
                offer(Items.BUCKET, 1, 4_000, 1_000, 8, 4),
                offer(Items.SHEARS, 1, 4_500, 0, 4, 2),
                offer(Items.IRON_AXE, 1, 11_000, 0, 4, 1),
                offer(Items.IRON_PICKAXE, 1, 12_000, 0, 4, 1))));

        // Stage 5: the stores of generated cities (ids match dev.livingcities.city.ShopKind)
        context.register(GROCERY, new ShopDefinition(Component.translatable(LCLang.SHOP_GROCERY), ONE_DAY, List.of(
                offer(Items.APPLE, 1, 140, 45, 48, 24),
                offer(Items.CARROT, 1, 110, 35, 64, 32),
                offer(Items.POTATO, 1, 100, 30, 64, 32),
                offer(Items.BEETROOT, 1, 100, 30, 32, 16),
                offer(Items.MELON_SLICE, 2, 120, 0, 32, 16),
                offer(Items.SWEET_BERRIES, 4, 160, 0, 32, 16),
                offer(Items.EGG, 2, 150, 50, 32, 16),
                offer(Items.MILK_BUCKET, 1, 400, 0, 8, 4),
                offer(Items.COOKED_COD, 1, 380, 120, 16, 8),
                offer(Items.COOKED_PORKCHOP, 1, 550, 180, 16, 8),
                offer(Items.MUSHROOM_STEW, 1, 450, 0, 8, 4),
                offer(Items.SUGAR, 1, 80, 30, 32, 16))));

        // Preserve the saved offer indices of older clothing stores.
        List<ShopOffer> clothes = new java.util.ArrayList<>(List.of(
                offer(Items.LEATHER_HELMET, 1, 2_500, 600, 4, 2),
                offer(Items.LEATHER_CHESTPLATE, 1, 4_000, 900, 4, 2),
                offer(Items.LEATHER_LEGGINGS, 1, 3_500, 800, 4, 2),
                offer(Items.LEATHER_BOOTS, 1, 2_200, 500, 4, 2),
                offer(Items.WHITE_WOOL, 4, 600, 120, 32, 16),
                offer(Items.BLACK_WOOL, 4, 700, 0, 16, 8),
                offer(Items.RED_WOOL, 4, 700, 0, 16, 8),
                offer(Items.BLUE_WOOL, 4, 700, 0, 16, 8),
                offer(Items.WHITE_CARPET, 4, 400, 0, 16, 8),
                offer(Items.LEATHER, 1, 500, 200, 16, 8),
                offer(Items.STRING, 4, 300, 100, 32, 16),
                offer(LCItems.ENGAGEMENT_RING.get(), 1, 25_000, 0, 2, 1),
                // Stage 11: phone cases
                offer(LCItems.phoneCase(dev.livingcities.phone.PhoneCase.BLACK).get(), 1, 1_500, 0, 4, 2),
                offer(LCItems.phoneCase(dev.livingcities.phone.PhoneCase.WHITE).get(), 1, 1_500, 0, 4, 2),
                offer(LCItems.phoneCase(dev.livingcities.phone.PhoneCase.RED).get(), 1, 1_500, 0, 4, 2),
                offer(LCItems.phoneCase(dev.livingcities.phone.PhoneCase.BLUE).get(), 1, 1_500, 0, 4, 2),
                offer(LCItems.phoneCase(dev.livingcities.phone.PhoneCase.PINK).get(), 1, 1_800, 0, 2, 1)));
        for (var style : dev.livingcities.furniture.Garment.STYLES) {
            clothes.add(offer(style.item(), 1, style.cents, 0, 4, 2));
        }
        context.register(CLOTHING_STORE, new ShopDefinition(Component.translatable(LCLang.SHOP_CLOTHING_STORE),
                ONE_DAY * 2, List.copyOf(clothes)));

        context.register(PHARMACY, new ShopDefinition(Component.translatable(LCLang.SHOP_PHARMACY), ONE_DAY, List.of(
                offer(Items.HONEY_BOTTLE, 1, 600, 0, 16, 8),
                offer(Items.GLASS_BOTTLE, 3, 300, 60, 32, 16),
                offer(Items.GOLDEN_CARROT, 1, 1_200, 0, 8, 4),
                offer(Items.GLISTERING_MELON_SLICE, 1, 1_800, 0, 4, 2),
                offer(Items.MILK_BUCKET, 1, 450, 0, 8, 4),
                offer(Items.SUSPICIOUS_STEW, 1, 800, 0, 4, 2),
                offer(Items.PAPER, 4, 200, 50, 32, 16),
                offer(Items.SPIDER_EYE, 1, 0, 120, 64, 32),
                offer(LCItems.BANDAGE.get(), 1, 950, 0, 24, 12),
                offer(LCItems.FIRST_AID_KIT.get(), 1, 2400, 0, 8, 4))));

        context.register(BAKERY, new ShopDefinition(Component.translatable(LCLang.SHOP_BAKERY), ONE_DAY, List.of(
                offer(Items.BREAD, 1, 220, 70, 48, 24),
                offer(Items.COOKIE, 4, 280, 0, 32, 16),
                offer(Items.CAKE, 1, 1_500, 0, 4, 2),
                offer(Items.PUMPKIN_PIE, 1, 480, 0, 12, 6),
                offer(Items.WHEAT, 1, 0, 25, 128, 64),
                offer(Items.EGG, 1, 0, 25, 64, 32),
                offer(Items.SUGAR_CANE, 1, 0, 20, 64, 32),
                // Append new lots to preserve saved stock and business price indices.
                offer(LCItems.CROISSANT.get(), 1, 290, 0, 24, 12),
                offer(LCItems.GLAZED_DONUT.get(), 1, 260, 0, 24, 12))));

        context.register(CAFE, new ShopDefinition(Component.translatable(LCLang.SHOP_CAFE), ONE_DAY, List.of(
                offer(Items.COOKIE, 2, 200, 0, 32, 16),
                offer(Items.PUMPKIN_PIE, 1, 520, 0, 12, 6),
                offer(Items.BEETROOT_SOUP, 1, 420, 0, 12, 6),
                offer(Items.MUSHROOM_STEW, 1, 450, 0, 12, 6),
                offer(Items.RABBIT_STEW, 1, 700, 0, 6, 3),
                offer(Items.BAKED_POTATO, 1, 200, 0, 24, 12),
                offer(Items.COOKED_SALMON, 1, 520, 0, 12, 6),
                offer(Items.HONEY_BOTTLE, 1, 650, 0, 8, 4),
                offer(Items.COCOA_BEANS, 1, 0, 60, 64, 32),
                offer(LCItems.CROISSANT.get(), 1, 330, 0, 16, 8),
                offer(LCItems.GLAZED_DONUT.get(), 1, 290, 0, 16, 8),
                offer(LCItems.TAKEAWAY_COFFEE.get(), 1, 350, 0, 32, 16))));

        context.register(GAS_STATION, new ShopDefinition(Component.translatable(LCLang.SHOP_GAS_STATION), ONE_DAY, List.of(
                offer(Items.COAL, 2, 600, 150, 32, 16),
                offer(Items.CHARCOAL, 2, 550, 120, 32, 16),
                offer(Items.MINECART, 1, 6_000, 1_500, 4, 2),
                offer(Items.RAIL, 8, 1_200, 0, 16, 8),
                offer(Items.TORCH, 8, 320, 0, 32, 16),
                offer(Items.BREAD, 1, 280, 0, 16, 8),
                offer(Items.MAP, 1, 1_000, 0, 8, 4),
                offer(Items.COMPASS, 1, 3_000, 0, 4, 2),
                offer(Items.LAVA_BUCKET, 1, 4_500, 0, 2, 1),
                // Stage 11: a phone and a charger at the corner store
                offer(LCItems.SMARTPHONE_LITE.get(), 1, 29_900, 0, 2, 1),
                offer(LCItems.PHONE_CHARGER.get(), 1, 2_500, 0, 4, 2))));

        furnitureStore(context);
    }

    /** Called from {@link #bootstrap}: decor of the furniture store counter. */
    private static void furnitureStore(BootstrapContext<ShopDefinition> context) {
        context.register(FURNITURE_STORE, new ShopDefinition(Component.translatable(LCLang.SHOP_FURNITURE_STORE), ONE_DAY, List.of(
                decor("plant", "ficus", 8), decor("plant", "monstera", 8), decor("plant", "cactus", 8),
                decor("painting", "landscape", 4), decor("painting", "sea", 4), decor("painting", "city", 4),
                decor("table_lamp", "beige", 6), decor("wall_clock", "", 4), decor("rug", "beige", 6), decor("rug", "red", 6),
                decor("curtains", "beige", 6), decor("wallpaper", "cream_stripes", 64), decor("parquet", "oak", 64),
                decor("floor_tile", "white", 64), decor("door_mat", "", 6), decor("storage_jar", "oak", 8),
                decor("cutting_board", "oak", 6), decor("towel_rack", "blue", 6),
                // Stage 13 (appended, so the stock of the older lines keeps its index)
                decor("candle_holder", "", 6), decor("vase", "blue", 4), decor("photo_frames", "oak", 6),
                decor("book_stack", "", 6), decor("wall_calendar", "", 6), decor("kettle", "white", 4),
                decor("fruit_bowl", "", 6), decor("toilet_paper", "", 8), decor("spice_rack", "oak", 4),
                decor("garden_gnome", "", 4), decor("bath_mat", "blue", 6))));
    }

    private static ShopOffer decor(String type, String variant, int maxStock) {
        dev.livingcities.furniture.FurnitureCatalog.Entry entry = dev.livingcities.furniture.FurnitureCatalog.of(type, variant);
        return new ShopOffer(new ItemStack(entry.getItem(), 1), entry.type().price(), entry.type().price() / 2, maxStock,
                Math.max(1, maxStock / 2));
    }

    private static ShopOffer offer(ItemLike item, int count, long buyCents, long sellCents, int maxStock, int restock) {
        return new ShopOffer(new ItemStack(item, count), buyCents, sellCents, maxStock, restock);
    }

    private static ResourceKey<ShopDefinition> key(String name) {
        return ResourceKey.create(LCDatapackRegistries.SHOP, LivingCities.id(name));
    }
}
