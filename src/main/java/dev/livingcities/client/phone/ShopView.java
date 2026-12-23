package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The online shop: catalog by category, the cart, checkout with delivery and the open orders (Stage 11). */
public final class ShopView extends PhoneView {
    private static final int MAX_LINES = 16;
    private static final int MAX_LOTS = 64;
    private int tab;
    private int category;
    private int mode = 1;
    private int home;
    /** "category:index" → lots. */
    private final Map<String, Integer> cart = new LinkedHashMap<>();

    public ShopView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.SHOP;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.SHOP);
        int y = ui.header(Component.translatable(PhoneApp.SHOP.translationKey()), accent);
        CompoundTag data = ClientPhone.channel("shop");
        if (data == null) {
            ui.loading(y);
            return;
        }
        List<CompoundTag> categories = ClientPhone.list(data, "categories");
        int lots = 0;
        for (int count : cart.values()) {
            lots += count;
        }
        int orders = ClientPhone.list(data, "orders").size();
        y = ui.tabs(y + 4, tab, i -> tab = i, accent, Component.translatable(LCPhoneLang.UI_SHOP_CATALOG),
                Component.translatable(LCPhoneLang.UI_SHOP_CART, lots), Component.translatable(LCPhoneLang.UI_SHOP_ORDERS, orders));
        switch (tab) {
            case 0 -> catalog(ui, y, accent, categories);
            case 1 -> cart(ui, y, accent, data, categories);
            default -> orders(ui, y, data);
        }
    }

    private static CompoundTag item(List<CompoundTag> categories, String key) {
        String[] parts = key.split(":");
        int c = Integer.parseInt(parts[0]);
        int i = Integer.parseInt(parts[1]);
        if (c < 0 || c >= categories.size()) {
            return null;
        }
        List<CompoundTag> items = ClientPhone.list(categories.get(c), "items");
        return i >= 0 && i < items.size() ? items.get(i) : null;
    }

    private void catalog(PhoneUi ui, int y, int accent, List<CompoundTag> categories) {
        if (categories.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_SHOP_EMPTY));
            return;
        }
        category = Math.floorMod(category, categories.size());
        CompoundTag current = categories.get(category);
        // Category switcher.
        ui.round(ui.x + 4, y, ui.w - 8, 16, 5, PhoneUi.CARD);
        ui.text("◀", ui.x + 8, y + 4, ui.hover(ui.x + 4, y, 18, 16) ? accent : PhoneUi.SUB);
        ui.hit(ui.x + 4, y, 18, 16, () -> {
            category--;
            resetScroll("items");
        });
        ui.rightText("▶", ui.right() - 8, y + 4, ui.hover(ui.right() - 22, y, 18, 16) ? accent : PhoneUi.SUB);
        ui.hit(ui.right() - 22, y, 18, 16, () -> {
            category++;
            resetScroll("items");
        });
        Component name = ClientPhone.text(current, "name");
        String label = PhoneUi.ellipsize(ui.font, name, ui.w - 50) + "  " + (category + 1) + "/" + categories.size();
        ui.center(label, ui.x + ui.w / 2, y + 4, PhoneUi.TEXT);
        y += 20;
        ui.secondary(ui.x + 4, ui.bottom() - 18, ui.w - 8, Component.translatable(LCPhoneLang.UI_SHOP_FURNITURE),
                () -> ClientPhone.send(PhoneActionPayload.Action.SHOP_FURNITURE));
        int top = ui.beginScroll("items", ui.x, y, ui.w, ui.bottom() - 20 - y);
        int cy = top;
        List<CompoundTag> items = ClientPhone.list(current, "items");
        for (int i = 0; i < items.size(); i++) {
            CompoundTag line = items.get(i);
            ItemStack stack = ClientPhone.stack(line, "stack");
            if (stack.isEmpty()) {
                continue;
            }
            String key = category + ":" + i;
            int inCart = cart.getOrDefault(key, 0);
            ui.fill(ui.x, cy, ui.w, 24, PhoneUi.CARD);
            ui.fill(ui.x + 26, cy + 23, ui.w - 26, 1, PhoneUi.LINE);
            ui.g.renderItem(stack, ui.x + 5, cy + 4);
            ui.g.renderItemDecorations(ui.font, stack, ui.x + 5, cy + 4);
            ui.line(stack.getHoverName(), ui.x + 26, cy + 3, ui.w - 70, PhoneUi.TEXT);
            ui.small(Component.literal(PhoneUi.money(line.getLong("price"))), ui.x + 26, cy + 14, PhoneUi.GOOD);
            int bx = ui.right() - 20;
            ContactsView.roundIcon(ui, bx, cy + 4, accent, "+", () -> add(key, 1));
            if (inCart > 0) {
                ui.center(Integer.toString(inCart), bx - 9, cy + 8, PhoneUi.TEXT);
                ContactsView.roundIcon(ui, bx - 34, cy + 4, 0xFFB0B6C0, "−", () -> add(key, -1));
            }
            cy += 24;
        }
        ui.endScroll(cy);
    }

    private void add(String key, int delta) {
        int lots = cart.getOrDefault(key, 0) + delta;
        if (lots <= 0) {
            cart.remove(key);
        } else if (cart.containsKey(key) || cart.size() < MAX_LINES) {
            cart.put(key, Math.min(MAX_LOTS, lots));
        }
    }

    private void cart(PhoneUi ui, int y, int accent, CompoundTag data, List<CompoundTag> categories) {
        cart.keySet().removeIf(key -> item(categories, key) == null);
        if (cart.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.SHOP_CART_EMPTY));
            return;
        }
        List<CompoundTag> homes = ClientPhone.list(data, "homes");
        long fee = data.getLong("fee");
        int panel = 74;
        int top = ui.beginScroll("cart", ui.x, y, ui.w, ui.bottom() - panel - y);
        int cy = top;
        long total = 0L;
        for (Map.Entry<String, Integer> entry : List.copyOf(cart.entrySet())) {
            CompoundTag line = item(categories, entry.getKey());
            ItemStack stack = ClientPhone.stack(line, "stack");
            long price = line.getLong("price") * entry.getValue();
            total += price;
            ui.fill(ui.x, cy, ui.w, 22, PhoneUi.CARD);
            ui.g.renderItem(stack, ui.x + 5, cy + 3);
            ui.line(Component.literal(entry.getValue() + " × ").append(stack.getHoverName()), ui.x + 26, cy + 3, ui.w - 50, PhoneUi.TEXT);
            ui.small(Component.literal(PhoneUi.money(price)), ui.x + 26, cy + 13, PhoneUi.SUB);
            ContactsView.roundIcon(ui, ui.right() - 20, cy + 3, 0xFFB0B6C0, "−", () -> add(entry.getKey(), -1));
            cy += 22;
        }
        ui.endScroll(cy);
        // Checkout panel.
        int py = ui.bottom() - panel;
        ui.fill(ui.x, py, ui.w, panel, PhoneUi.CARD);
        ui.fill(ui.x, py, ui.w, 1, PhoneUi.LINE);
        int ty = py + 3;
        if (mode == 0 && homes.isEmpty()) {
            mode = 1;
        }
        ui.tabs(ty, mode, i -> mode = i, accent, Component.translatable(LCPhoneLang.UI_SHOP_MAILBOX),
                Component.translatable(LCPhoneLang.UI_SHOP_COURIER));
        ty += 18;
        if (mode == 0) {
            home = Math.floorMod(home, homes.size());
            Component label = ClientPhone.text(homes.get(home), "label");
            ui.line(Component.literal(homes.size() > 1 ? "◀ " : "").append(label).append(homes.size() > 1 ? " ▶" : ""),
                    ui.x + 6, ty, ui.w - 12, PhoneUi.SUB);
            ui.hit(ui.x, ty - 2, ui.w, 11, () -> home++);
        } else {
            ui.line(Component.translatable(LCPhoneLang.UI_SHOP_COURIER_HINT), ui.x + 6, ty, ui.w - 12, PhoneUi.SUB);
        }
        ty += 11;
        long sum = total + (mode == 1 ? fee : 0L);
        Component time = Component.translatable(LCPhoneLang.UI_SHOP_ETA, data.getInt("minutes"))
                .append(data.getBoolean("express") ? " ⚡" : "");
        ui.small(Component.translatable(LCPhoneLang.UI_SHOP_TOTAL, PhoneUi.money(sum)).append(mode == 1 && fee > 0
                ? Component.translatable(LCPhoneLang.UI_SHOP_FEE, PhoneUi.money(fee)) : Component.empty()), ui.x + 6, ty, PhoneUi.TEXT);
        ui.small(time, ui.x + 6, ty + 8, PhoneUi.SUB);
        ty += 18;
        boolean afford = data.getLong("balance") >= sum;
        if (afford) {
            ui.primary(ui.x + 6, ty, ui.w - 12, Component.translatable(LCPhoneLang.UI_SHOP_PLACE), accent, () -> order(homes));
        } else {
            ui.disabled(ui.x + 6, ty, ui.w - 12, Component.translatable(LCPhoneLang.SHOP_NO_MONEY));
        }
    }

    private void order(List<CompoundTag> homes) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            if (!text.isEmpty()) {
                text.append(';');
            }
            text.append(entry.getKey()).append(':').append(entry.getValue());
        }
        String property = mode == 0 && !homes.isEmpty() ? homes.get(Math.floorMod(home, homes.size())).getString("id") : "";
        ClientPhone.send(PhoneActionPayload.Action.SHOP_ORDER, mode, 0L, text.toString(), property);
        cart.clear();
        tab = 2;
    }

    private void orders(PhoneUi ui, int y, CompoundTag data) {
        List<CompoundTag> orders = ClientPhone.list(data, "orders");
        if (orders.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_SHOP_NO_ORDERS));
            return;
        }
        int top = ui.beginScroll("orders", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (CompoundTag order : orders) {
            ui.fill(ui.x, cy, ui.w, 30, PhoneUi.CARD);
            ui.fill(ui.x + 6, cy + 29, ui.w - 12, 1, PhoneUi.LINE);
            ItemStack first = ClientPhone.stack(order, "first");
            if (!first.isEmpty()) {
                ui.g.renderItem(first, ui.x + 5, cy + 7);
            }
            ui.line(Component.translatable(LCPhoneLang.UI_SHOP_ORDER_LINE, order.getLong("id"), order.getInt("count")),
                    ui.x + 26, cy + 3, ui.w - 30, PhoneUi.TEXT);
            int seconds = Math.max(0, order.getInt("seconds") - ClientPhone.age("shop"));
            Component how = Component.translatable(order.getInt("mode") == 0 ? LCPhoneLang.UI_SHOP_MAILBOX : LCPhoneLang.UI_SHOP_COURIER);
            ui.small(how.copy().append(" · " + PhoneUi.money(order.getLong("total"))), ui.x + 26, cy + 13, PhoneUi.SUB);
            ui.small(seconds > 0 ? Component.translatable(LCPhoneLang.UI_SHOP_ARRIVES, PhoneUi.duration(seconds))
                    : Component.translatable(LCPhoneLang.UI_SHOP_ON_WAY), ui.x + 26, cy + 21, PhoneUi.accent(PhoneApp.SHOP));
            cy += 30;
        }
        ui.endScroll(cy);
    }
}
