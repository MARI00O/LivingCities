package dev.livingcities.phone;

import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.family.FamilyService;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.property.PropertyId;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.registry.LCItems;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopOffer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The online shop (Stage 11): the assortment of every store in the world plus an Electronics section (phones, cases,
 * chargers), a little dearer than at the counter. Orders are paid from the checking account and arrive after a
 * while: in the mailbox of one of the player's homes, or brought by a courier to wherever the player is.
 */
public final class PhoneShop {
    public static final int MAX_LINES = 16;
    public static final int MAX_LOTS = 64;
    public static final int MAX_ORDERS = 8;

    /** One thing for sale: what one lot is and what it costs online. */
    record Item(ItemStack lot, long price) {
    }

    record Category(Component name, List<Item> items) {
    }

    private PhoneShop() {
    }

    /** The online catalog, in a fixed order (Electronics first, then the stores by id). */
    static List<Category> catalog(MinecraftServer server) {
        List<Category> categories = new ArrayList<>();
        List<Item> electronics = new ArrayList<>();
        electronics.add(new Item(new ItemStack(LCItems.SMARTPHONE_LITE.get()), LCGameplayConfig.PHONE.priceLite.get()));
        electronics.add(new Item(new ItemStack(LCItems.SMARTPHONE_PLUS.get()), LCGameplayConfig.PHONE.pricePlus.get()));
        electronics.add(new Item(new ItemStack(LCItems.SMARTPHONE_PRO.get()), LCGameplayConfig.PHONE.pricePro.get()));
        electronics.add(new Item(new ItemStack(LCItems.PHONE_CHARGER.get()), LCGameplayConfig.PHONE.priceCharger.get()));
        for (var phoneCase : LCItems.phoneCases()) {
            electronics.add(new Item(new ItemStack(phoneCase.get()), LCGameplayConfig.PHONE.priceCase.get()));
        }
        categories.add(new Category(Component.translatable(LCPhoneLang.SHOP_ELECTRONICS), electronics));
        int markup = LCGameplayConfig.PHONE.onlineMarkupPercent.get();
        server.registryAccess().registry(LCDatapackRegistries.SHOP).ifPresent(registry -> {
            List<Map.Entry<ResourceKey<ShopDefinition>, ShopDefinition>> shops = new ArrayList<>(registry.entrySet());
            shops.sort(Comparator.comparing(entry -> entry.getKey().location()));
            for (Map.Entry<ResourceKey<ShopDefinition>, ShopDefinition> entry : shops) {
                List<Item> items = new ArrayList<>();
                for (ShopOffer offer : entry.getValue().offers()) {
                    if (offer.isSold() && !offer.item().isEmpty()) {
                        items.add(new Item(offer.lot(), offer.buyPrice() + offer.buyPrice() * markup / 100L));
                    }
                }
                if (!items.isEmpty()) {
                    categories.add(new Category(entry.getValue().name(), items));
                }
            }
        });
        return categories;
    }

    public static CompoundTag state(ServerPlayer player) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        CompoundTag tag = new CompoundTag();
        ListTag categories = new ListTag();
        for (Category category : catalog(server)) {
            CompoundTag entry = new CompoundTag();
            PhoneNbt.put(entry, "name", category.name(), server);
            ListTag items = new ListTag();
            for (Item item : category.items()) {
                CompoundTag line = new CompoundTag();
                line.put("stack", item.lot().save(server.registryAccess()));
                line.putLong("price", item.price());
                items.add(line);
            }
            entry.put("items", items);
            categories.add(entry);
        }
        tag.put("categories", categories);
        tag.putLong("fee", LCGameplayConfig.PHONE.deliveryFee.get());
        tag.putInt("minutes", Math.max(1, deliveryTicks(player) / 1200));
        tag.putBoolean("express", PhoneService.tierOf(PhoneService.findPhone(player)).express());
        String language = CitizenNames.languageOf(player);
        ListTag homes = new ListTag();
        for (PropertyInfo home : FamilyService.homesOf(server, player.getUUID())) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", home.id().toString());
            PhoneNbt.put(entry, "label", home.labelWithCity(language), server);
            homes.add(entry);
        }
        tag.put("homes", homes);
        long now = server.overworld().getGameTime();
        ListTag orders = new ListTag();
        for (PhoneProfile.Order order : profile.orders) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("id", order.id);
            entry.putLong("total", order.total);
            entry.putInt("mode", order.mode);
            entry.putInt("seconds", (int) Math.max(0L, (order.due - now) / 20L));
            int count = 0;
            for (ItemStack stack : order.items) {
                count += stack.getCount();
            }
            entry.putInt("count", count);
            if (!order.items.isEmpty()) {
                entry.put("first", order.items.get(0).save(server.registryAccess()));
            }
            orders.add(entry);
        }
        tag.put("orders", orders);
        tag.putLong("balance", BankService.account(player).checking());
        return tag;
    }

    private static int deliveryTicks(ServerPlayer player) {
        int ticks = LCGameplayConfig.PHONE.deliveryTicks.get();
        return PhoneService.tierOf(PhoneService.findPhone(player)).express() ? ticks / 2 : ticks;
    }

    /**
     * Places an order. {@code cart} is {@code "category:item:lots;…"}, {@code mode} {@link PhoneProfile#DELIVERY_MAILBOX}
     * or {@link PhoneProfile#DELIVERY_COURIER}, {@code property} the home for mailbox delivery.
     */
    public static void order(ServerPlayer player, String cart, int mode, String property) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        if (profile.orders.size() >= MAX_ORDERS) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.SHOP_TOO_MANY, MAX_ORDERS), false);
            return;
        }
        List<Category> catalog = catalog(server);
        List<ItemStack> items = new ArrayList<>();
        long total = 0L;
        String[] lines = cart.split(";");
        if (lines.length > MAX_LINES) {
            return;
        }
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(":");
            if (parts.length != 3) {
                return;
            }
            int category;
            int index;
            int lots;
            try {
                category = Integer.parseInt(parts[0]);
                index = Integer.parseInt(parts[1]);
                lots = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                return;
            }
            if (category < 0 || category >= catalog.size() || lots < 1 || lots > MAX_LOTS) {
                return;
            }
            List<Item> offers = catalog.get(category).items();
            if (index < 0 || index >= offers.size()) {
                return;
            }
            Item item = offers.get(index);
            total += item.price() * lots;
            addSplit(items, item.lot(), lots);
        }
        if (items.isEmpty()) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.SHOP_CART_EMPTY), false);
            return;
        }
        String propertyId = "";
        if (mode == PhoneProfile.DELIVERY_MAILBOX) {
            PropertyId id = PropertyId.parse(property);
            PropertyRecord record = id == null ? null : PropertyService.data(server).get(id);
            if (record == null || !record.isMember(player.getUUID())) {
                PhoneService.feedback(player, Component.translatable(LCPhoneLang.SHOP_NO_HOME), false);
                return;
            }
            propertyId = id.toString();
        } else {
            mode = PhoneProfile.DELIVERY_COURIER;
        }
        total += LCGameplayConfig.PHONE.deliveryFee.get();
        long orderId = profile.nextOrderId;
        if (!BankService.charge(player, total, TransactionType.ONLINE_ORDER, Long.toString(orderId))) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.SHOP_NO_MONEY, Money.text(total, player)), false);
            return;
        }
        profile.nextOrderId++;
        long due = server.overworld().getGameTime() + deliveryTicks(player);
        profile.orders.add(new PhoneProfile.Order(orderId, items, mode, propertyId, due, total));
        PhoneService.data(server).setDirty();
        int minutes = Math.max(1, deliveryTicks(player) / 1200);
        PhoneMessages.system(server, player.getUUID(), PhoneMessages.THREAD_SHOP, Component.translatable(
                mode == PhoneProfile.DELIVERY_MAILBOX ? LCPhoneLang.SHOP_PLACED_MAILBOX : LCPhoneLang.SHOP_PLACED_COURIER,
                orderId, Money.text(total, player), minutes));
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.SHOP_ORDERED, orderId, minutes), true);
        PhoneService.send(player, "shop", state(player));
        PhoneService.sendBadges(player);
    }

    private static void addSplit(List<ItemStack> items, ItemStack lot, int lots) {
        int count = lot.getCount() * lots;
        int max = Math.max(1, lot.getMaxStackSize());
        while (count > 0) {
            int part = Math.min(max, count);
            items.add(lot.copyWithCount(part));
            count -= part;
        }
    }

    /** Delivers orders that are due (once a second). Courier orders wait until the player is online. */
    public static void tick(MinecraftServer server, long now) {
        for (PhoneProfile profile : PhoneService.data(server).profiles()) {
            if (profile.orders.isEmpty()) {
                continue;
            }
            for (PhoneProfile.Order order : List.copyOf(profile.orders)) {
                if (now < order.due) {
                    continue;
                }
                if (order.mode == PhoneProfile.DELIVERY_MAILBOX) {
                    profile.orders.remove(order);
                    deliverToMailbox(server, profile, order);
                } else if (!order.courierOut) {
                    ServerPlayer player = server.getPlayerList().getPlayer(profile.owner);
                    if (player != null && !player.isSpectator()) {
                        order.courierOut = true;
                        PhoneHelpers.send(player, PhoneHelpers.Kind.COURIER, (target, courier) -> handOver(target, profile, order));
                    }
                }
            }
        }
    }

    private static void deliverToMailbox(MinecraftServer server, PhoneProfile profile, PhoneProfile.Order order) {
        PropertyId id = PropertyId.parse(order.property);
        PropertyRecord record = id == null ? null : PropertyService.data(server).get(id);
        List<ItemStack> left = new ArrayList<>();
        if (record == null || !record.isMember(profile.owner)) {
            left.addAll(order.items);
        } else {
            for (ItemStack stack : order.items) {
                ItemStack rest = PropertyService.deliverToMailbox(server, id, stack.copy());
                if (!rest.isEmpty()) {
                    left.add(rest);
                }
            }
            PropertyService.data(server).setDirty();
        }
        PhoneService.data(server).setDirty();
        Component label = labelOf(server, profile, id);
        PhoneMessages.system(server, profile.owner, PhoneMessages.THREAD_SHOP,
                Component.translatable(LCPhoneLang.SHOP_DELIVERED_MAILBOX, order.id, label));
        if (!left.isEmpty()) {
            PropertyService.returnItems(server, profile.owner, left, Component.translatable(LCPhoneLang.SHOP_MAILBOX_FULL, order.id));
        }
    }

    private static Component labelOf(MinecraftServer server, PhoneProfile profile, @Nullable PropertyId id) {
        PropertyInfo info = id == null ? null : PropertyCatalog.get(server, id);
        if (info == null) {
            return Component.literal("?");
        }
        ServerPlayer player = server.getPlayerList().getPlayer(profile.owner);
        return info.labelWithCity(player == null ? "en_us" : CitizenNames.languageOf(player));
    }

    private static void handOver(ServerPlayer player, PhoneProfile profile, PhoneProfile.Order order) {
        if (!profile.orders.remove(order)) {
            return;
        }
        for (ItemStack stack : order.items) {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(copy)) {
                player.drop(copy, false);
            }
        }
        PhoneService.data(player.server).setDirty();
        PhoneMessages.system(player.server, profile.owner, PhoneMessages.THREAD_SHOP,
                Component.translatable(LCPhoneLang.SHOP_DELIVERED_COURIER, order.id));
        player.displayClientMessage(Component.translatable(LCPhoneLang.SHOP_COURIER_HERE, order.id), true);
        PhoneService.sendBadges(player);
        PhoneService.refreshIfViewing(player, PhoneApp.SHOP);
    }
}
