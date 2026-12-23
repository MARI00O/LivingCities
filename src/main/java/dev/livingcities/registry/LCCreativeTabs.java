package dev.livingcities.registry;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.LCLang;
import dev.livingcities.shop.ShopCounterItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * LivingCities creative tabs. The main tab lists every registered LivingCities item in registration order,
 * except the unconfigured Shop Counter: instead, one pre-configured counter per loaded shop definition is shown.
 */
public final class LCCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LivingCities.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable(LCLang.CREATIVE_TAB_MAIN))
            .icon(() -> new ItemStack(LCItems.ATM.get()))
            .displayItems((parameters, output) -> {
                LCItems.ITEMS.getEntries().forEach(entry -> {
                    if (entry.get() != LCItems.SHOP_COUNTER.get() && entry.get() != LCItems.QUEST_PARCEL.get()
                            && entry.get() != LCItems.HOUSE_KEY.get()
                            && dev.livingcities.furniture.FurnitureCatalog.byItem(entry.get()).isEmpty()) {
                        output.accept(entry.get());
                    }
                });
                parameters.holders().lookup(LCDatapackRegistries.SHOP).ifPresent(shops -> shops.listElements()
                        .sorted((a, b) -> a.key().location().compareTo(b.key().location()))
                        .forEach(shop -> output.accept(ShopCounterItem.forShop(shop.key().location()))));
            })
            .build());

    /** Every furniture piece and renovation material (Stage 8), by catalog category. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FURNITURE = TABS.register("furniture", () -> CreativeModeTab.builder()
            .title(Component.translatable(LCLang.CREATIVE_TAB_FURNITURE))
            .icon(() -> new ItemStack(dev.livingcities.furniture.FurnitureCatalog.of("sofa", "red").getItem()))
            .withTabsBefore(MAIN.getKey())
            .displayItems((parameters, output) -> {
                output.accept(LCItems.FURNITURE_CATALOG.get());
                for (dev.livingcities.furniture.FurnitureCategory category : dev.livingcities.furniture.FurnitureCategory.values()) {
                    dev.livingcities.furniture.FurnitureCatalog.entries().stream()
                            .filter(entry -> entry.type().category() == category)
                            .forEach(entry -> output.accept(entry.getItem()));
                }
            })
            .build());

    private LCCreativeTabs() {
    }
}
