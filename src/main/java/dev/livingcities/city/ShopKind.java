package dev.livingcities.city;

import dev.livingcities.LivingCities;
import net.minecraft.resources.ResourceLocation;

/** Kinds of stores in generated cities and the datapack shop each one's counter sells from. */
public enum ShopKind {
    GROCERY("grocery"),
    GENERAL("general_store"),
    HARDWARE("hardware_store"),
    CLOTHING("clothing_store"),
    PHARMACY("pharmacy"),
    BAKERY("bakery"),
    CAFE("cafe"),
    GAS_STATION("gas_station"),
    /** Stage 8: showroom with real furniture, a decor counter and the catalog stand (orders with delivery). */
    FURNITURE("furniture_store");

    /** Kinds that can appear as an ordinary street shop. */
    public static final ShopKind[] STREET_SHOPS = {GROCERY, GENERAL, HARDWARE, CLOTHING, PHARMACY, BAKERY};

    private final String shop;

    ShopKind(String shop) {
        this.shop = shop;
    }

    /** Id of the shop definition ({@code data/livingcities/livingcities/shop/<id>.json}). */
    public ResourceLocation shopId() {
        return LivingCities.id(shop);
    }

    public static ShopKind byOrdinal(int ordinal) {
        ShopKind[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }
}
