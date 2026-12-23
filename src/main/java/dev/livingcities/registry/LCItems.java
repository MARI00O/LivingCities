package dev.livingcities.registry;

import dev.livingcities.quest.QuestParcelItem;
import dev.livingcities.citizen.CitizenSpawnEggItem;
import dev.livingcities.citizen.marker.CitizenMarkerItem;
import dev.livingcities.LivingCities;
import dev.livingcities.content.diagnostic.DiagnosticCardItem;
import dev.livingcities.economy.CurrencyItem;
import dev.livingcities.economy.Denomination;
import dev.livingcities.economy.card.DebitCardItem;
import dev.livingcities.shop.ShopCounterItem;
import dev.livingcities.shop.AidItem;
import dev.livingcities.shop.CafeFoodItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** All LivingCities items. Entries are listed in the main creative tab (see {@link LCCreativeTabs}). */
public final class LCItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LivingCities.MOD_ID);

    public static final DeferredItem<DiagnosticCardItem> DIAGNOSTIC_CARD = ITEMS.registerItem(
            "diagnostic_card",
            DiagnosticCardItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> DIAGNOSTIC_TERMINAL = ITEMS.registerSimpleBlockItem(LCBlocks.DIAGNOSTIC_TERMINAL);

    /** Coins and banknotes, one item per {@link Denomination}. */
    private static final Map<Denomination, DeferredItem<CurrencyItem>> CURRENCY = registerCurrency();

    public static final DeferredItem<dev.livingcities.furniture.HotelCardItem> HOTEL_CARD = ITEMS.registerItem(
            "hotel_card", dev.livingcities.furniture.HotelCardItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<DebitCardItem> DEBIT_CARD = ITEMS.registerItem(
            "debit_card",
            DebitCardItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<BlockItem> ATM = ITEMS.registerSimpleBlockItem(LCBlocks.ATM);

    /** Shop Counter; the concrete shop is stored in the {@link LCDataComponents#SHOP_ID} component. */
    public static final DeferredItem<ShopCounterItem> SHOP_COUNTER = ITEMS.registerItem(
            "shop_counter",
            properties -> new ShopCounterItem(LCBlocks.SHOP_COUNTER.get(), properties),
            new Item.Properties());

    public static final DeferredItem<AidItem> BANDAGE = ITEMS.registerItem(
            "bandage", p -> new AidItem(p, 4, 32), new Item.Properties().stacksTo(16));
    public static final DeferredItem<AidItem> FIRST_AID_KIT = ITEMS.registerItem(
            "first_aid_kit", p -> new AidItem(p, 10, 60), new Item.Properties().stacksTo(4));

    public static final DeferredItem<CafeFoodItem> CROISSANT = ITEMS.registerItem(
            "croissant", p -> new CafeFoodItem(p, false),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.5F).build()));
    public static final DeferredItem<CafeFoodItem> GLAZED_DONUT = ITEMS.registerItem(
            "glazed_donut", p -> new CafeFoodItem(p, false),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build()));
    public static final DeferredItem<CafeFoodItem> TAKEAWAY_COFFEE = ITEMS.registerItem(
            "takeaway_coffee", p -> new CafeFoodItem(p, true),
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2F)
                    .alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20), 1.0F).build()));

    /** Park Bench (Stage 3). */
    public static final DeferredItem<BlockItem> PARK_SWING = ITEMS.registerSimpleBlockItem(LCBlocks.PARK_SWING);
    public static final DeferredItem<BlockItem> PARK_BENCH = ITEMS.registerSimpleBlockItem(LCBlocks.PARK_BENCH);
    public static final DeferredItem<BlockItem> CITY_BENCH = ITEMS.registerSimpleBlockItem(LCBlocks.CITY_BENCH);
    public static final DeferredItem<BlockItem> FURNITURE_CATALOG = ITEMS.registerSimpleBlockItem(LCBlocks.FURNITURE_CATALOG);

    // Stage 5: street blocks
    public static final DeferredItem<BlockItem> ASPHALT = ITEMS.registerSimpleBlockItem(LCBlocks.ASPHALT);
    public static final DeferredItem<BlockItem> ROAD_LINE_WHITE = ITEMS.registerSimpleBlockItem(LCBlocks.ROAD_LINE_WHITE);
    public static final DeferredItem<BlockItem> ROAD_LINE_YELLOW = ITEMS.registerSimpleBlockItem(LCBlocks.ROAD_LINE_YELLOW);
    public static final DeferredItem<BlockItem> CROSSWALK = ITEMS.registerSimpleBlockItem(LCBlocks.CROSSWALK);
    public static final DeferredItem<BlockItem> SIDEWALK = ITEMS.registerSimpleBlockItem(LCBlocks.SIDEWALK);
    public static final DeferredItem<BlockItem> CURB = ITEMS.registerSimpleBlockItem(LCBlocks.CURB);
    public static final DeferredItem<BlockItem> LAMP_POST = ITEMS.registerSimpleBlockItem(LCBlocks.LAMP_POST);
    public static final DeferredItem<BlockItem> STREET_LAMP = ITEMS.registerSimpleBlockItem(LCBlocks.STREET_LAMP);
    public static final DeferredItem<BlockItem> TRAFFIC_LIGHT = ITEMS.registerSimpleBlockItem(LCBlocks.TRAFFIC_LIGHT);
    public static final DeferredItem<BlockItem> BUS_STOP_SIGN = ITEMS.registerSimpleBlockItem(LCBlocks.BUS_STOP_SIGN);
    public static final DeferredItem<BlockItem> SHELTER_WINDOW = ITEMS.registerSimpleBlockItem(LCBlocks.SHELTER_WINDOW);
    public static final DeferredItem<BlockItem> SHELTER_END = ITEMS.registerSimpleBlockItem(LCBlocks.SHELTER_END);
    public static final DeferredItem<BlockItem> SHELTER_TIMETABLE = ITEMS.registerSimpleBlockItem(LCBlocks.SHELTER_TIMETABLE);
    public static final DeferredItem<BlockItem> SHELTER_ROOF = ITEMS.registerSimpleBlockItem(LCBlocks.SHELTER_ROOF);
    public static final DeferredItem<BlockItem> TRASH_BIN = ITEMS.registerSimpleBlockItem(LCBlocks.TRASH_BIN);
    public static final DeferredItem<BlockItem> WHEELED_BIN = ITEMS.registerSimpleBlockItem(LCBlocks.WHEELED_BIN);
    public static final DeferredItem<BlockItem> FIRE_HYDRANT = ITEMS.registerSimpleBlockItem(LCBlocks.FIRE_HYDRANT);

    // Stage 6: jobs
    public static final DeferredItem<BlockItem> JOB_BOARD = ITEMS.registerSimpleBlockItem(LCBlocks.JOB_BOARD);
    public static final DeferredItem<BlockItem> LITTER = ITEMS.registerSimpleBlockItem(LCBlocks.LITTER);

    // Stage 7: real estate
    public static final DeferredItem<BlockItem> MAILBOX = ITEMS.registerSimpleBlockItem(LCBlocks.MAILBOX);
    public static final DeferredItem<BlockItem> CITY_MAILBOX = ITEMS.registerSimpleBlockItem(LCBlocks.CITY_MAILBOX);
    public static final DeferredItem<BlockItem> PROPERTY_BOARD = ITEMS.registerSimpleBlockItem(LCBlocks.PROPERTY_BOARD);

    /** House key: opens the doors of one property while its lock version matches. Not in the creative tab. */
    public static final DeferredItem<dev.livingcities.property.PropertyKeyItem> HOUSE_KEY = ITEMS.registerItem(
            "house_key",
            dev.livingcities.property.PropertyKeyItem::new,
            new Item.Properties().stacksTo(1));

    /** Engagement ring for proposing to a partner (Stage 10). */
    public static final DeferredItem<dev.livingcities.family.EngagementRingItem> ENGAGEMENT_RING = ITEMS.registerItem(
            "engagement_ring",
            dev.livingcities.family.EngagementRingItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    /** Citizen spawn egg (respects the total citizen cap). */
    public static final DeferredItem<CitizenSpawnEggItem> CITIZEN_SPAWN_EGG = ITEMS.registerItem(
            "citizen_spawn_egg",
            properties -> new CitizenSpawnEggItem(LCEntities.CITIZEN, 0xC98F5E, 0x3A5BA0, properties),
            new Item.Properties());

    /** Creative tool that assigns a home and a workplace to a citizen. */
    public static final DeferredItem<CitizenMarkerItem> CITIZEN_MARKER = ITEMS.registerItem(
            "citizen_marker",
            CitizenMarkerItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    /** Parcel handed out by delivery quests; vanishes when its quest ends. Not in the creative tab. */
    public static final DeferredItem<QuestParcelItem> QUEST_PARCEL = ITEMS.registerItem(
            "quest_parcel",
            QuestParcelItem::new,
            new Item.Properties().stacksTo(1));

    // Stage 11: smartphones, cases and the charger
    public static final DeferredItem<dev.livingcities.phone.SmartphoneItem> SMARTPHONE_LITE = smartphone(dev.livingcities.phone.PhoneTier.LITE, Rarity.COMMON);
    public static final DeferredItem<dev.livingcities.phone.SmartphoneItem> SMARTPHONE_PLUS = smartphone(dev.livingcities.phone.PhoneTier.PLUS, Rarity.UNCOMMON);
    public static final DeferredItem<dev.livingcities.phone.SmartphoneItem> SMARTPHONE_PRO = smartphone(dev.livingcities.phone.PhoneTier.PRO, Rarity.RARE);
    public static final DeferredItem<BlockItem> PHONE_CHARGER = ITEMS.registerSimpleBlockItem(LCBlocks.PHONE_CHARGER);
    /** One phone case per {@link dev.livingcities.phone.PhoneCase}, in its order. */
    private static final java.util.List<DeferredItem<dev.livingcities.phone.PhoneCaseItem>> PHONE_CASES = registerCases();

    private LCItems() {
    }

    private static DeferredItem<dev.livingcities.phone.SmartphoneItem> smartphone(dev.livingcities.phone.PhoneTier tier, Rarity rarity) {
        return ITEMS.registerItem("smartphone_" + tier.id(),
                properties -> new dev.livingcities.phone.SmartphoneItem(tier, properties),
                new Item.Properties().rarity(rarity));
    }

    private static java.util.List<DeferredItem<dev.livingcities.phone.PhoneCaseItem>> registerCases() {
        java.util.List<DeferredItem<dev.livingcities.phone.PhoneCaseItem>> list = new java.util.ArrayList<>();
        for (dev.livingcities.phone.PhoneCase phoneCase : dev.livingcities.phone.PhoneCase.values()) {
            list.add(ITEMS.registerItem("phone_case_" + phoneCase.id(),
                    properties -> new dev.livingcities.phone.PhoneCaseItem(phoneCase, properties),
                    new Item.Properties()));
        }
        return java.util.List.copyOf(list);
    }

    public static DeferredItem<dev.livingcities.phone.PhoneCaseItem> phoneCase(dev.livingcities.phone.PhoneCase phoneCase) {
        return PHONE_CASES.get(phoneCase.ordinal());
    }

    public static java.util.List<DeferredItem<dev.livingcities.phone.PhoneCaseItem>> phoneCases() {
        return PHONE_CASES;
    }

    public static java.util.List<DeferredItem<dev.livingcities.phone.SmartphoneItem>> smartphones() {
        return java.util.List.of(SMARTPHONE_LITE, SMARTPHONE_PLUS, SMARTPHONE_PRO);
    }

    public static DeferredItem<CurrencyItem> currency(Denomination denomination) {
        return CURRENCY.get(denomination);
    }

    public static Map<Denomination, DeferredItem<CurrencyItem>> allCurrency() {
        return Collections.unmodifiableMap(CURRENCY);
    }

    private static Map<Denomination, DeferredItem<CurrencyItem>> registerCurrency() {
        Map<Denomination, DeferredItem<CurrencyItem>> map = new EnumMap<>(Denomination.class);
        for (Denomination denomination : Denomination.ascending()) {
            map.put(denomination, ITEMS.registerItem(
                    denomination.itemName(),
                    properties -> new CurrencyItem(properties, denomination),
                    new Item.Properties().stacksTo(64)));
        }
        return map;
    }
}
