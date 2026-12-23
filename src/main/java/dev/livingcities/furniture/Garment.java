package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Everyday apparel uses the chest or leg slot. No protection or equipment bonuses. */
public enum Garment {
    CAMEL_TRENCH("Camel Trench Coat", "Песочный тренч", 6400),
    INDIGO_DENIM("Indigo Denim Jacket", "Синяя джинсовая куртка", 4200),
    BRETON_KNIT("Breton Sweater", "Полосатый джемпер", 2800),
    OXBLOOD_COAT("Burgundy Overcoat", "Бордовое пальто", 7100),
    OLIVE_FIELD("Olive Field Jacket", "Оливковая полевая куртка", 4800),
    FLANNEL_SHIRT("Checked Flannel Shirt", "Фланелевая рубашка в клетку", 2600),
    NAVY_HOODIE("Navy Hoodie", "Тёмно-синее худи", 3300),
    CREAM_CABLE("Cable Knit Sweater", "Свитер крупной вязки", 3500),
    LEATHER_BOMBER("Leather Bomber", "Кожаный бомбер", 6800),
    OCHRE_PARKA("Ochre Parka", "Охристая парка", 5900),
    SKY_SHIRT("Pinstripe Shirt", "Голубая рубашка в полоску", 2500),
    GRAPHITE_BLAZER("Graphite Blazer", "Графитовый пиджак", 5600),
    DARK_JEANS("Dark Jeans", "Тёмные джинсы", 3200, true),
    SAND_CHINOS("Sand Chinos", "Бежевые чиносы", 3000, true),
    GREEN_CARGO("Cargo Trousers", "Брюки карго", 3700, true),
    CHARCOAL_PANTS("Tailored Trousers", "Классические брюки", 3900, true);

    public static final List<Garment> STYLES = List.of(values());
    public final String en, ru;
    public final int cents;
    public final boolean trousers;
    private DeferredItem<Clothing> registered;

    Garment(String en, String ru, int cents) {
        this(en, ru, cents, false);
    }

    Garment(String en, String ru, int cents, boolean trousers) {
        this.en = en;
        this.ru = ru;
        this.cents = cents;
        this.trousers = trousers;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Clothing item() { return registered.get(); }

    public static void register(IEventBus bus) {
        DeferredRegister<ArmorMaterial> materials = DeferredRegister.create(Registries.ARMOR_MATERIAL, LivingCities.MOD_ID);
        for (Garment style : STYLES) {
            var cloth = materials.register(style.id(), () -> new ArmorMaterial(Map.of(), 0, LCSounds.FABRIC_RUSTLE.event(),
                    () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(LivingCities.id(style.id()))), 0F, 0F));
            style.registered = LCItems.ITEMS.registerItem(style.id(), p -> new Clothing(style, cloth, p),
                    new Item.Properties().stacksTo(1));
        }
        materials.register(bus);
    }

    public static final class Clothing extends ArmorItem {
        public final Garment style;
        private Clothing(Garment style, net.minecraft.core.Holder<ArmorMaterial> material, Item.Properties properties) {
            super(material, style.trousers ? Type.LEGGINGS : Type.CHESTPLATE, properties);
            this.style = style;
        }
    }
    public static int styleDiscountPercent(boolean hasTop, boolean hasBottom) {
        if (hasTop && hasBottom) {
            return 10;
        }
        else if (hasTop || hasBottom) {
            return 5;
        }
        return 0;
    }
    public static int styleDiscountPercent(Player player) {
        boolean hasTop = player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Clothing;
        boolean hasBottom = player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof Clothing;
        return styleDiscountPercent(hasTop, hasBottom);

    }
    public static long applyStyleDiscount(long price, long minSafePrice, Player player) {
        int discount = styleDiscountPercent(player);
        if (discount <= 0) {
            return price;
        }
        long discounted = price - (price * discount / 100L);
        if (minSafePrice > 0 && discounted < minSafePrice) {
            discounted = minSafePrice;
        }
        return Math.max(1L, Math.min(price, discounted));
    }
}
