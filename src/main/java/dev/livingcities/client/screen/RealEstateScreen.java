package dev.livingcities.client.screen;

import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.client.ClientBankCache;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.PropertyActionPayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.PropertyPlanPayload;
import dev.livingcities.network.s2c.RealEstatePayload;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyMapStatus;
import dev.livingcities.property.PropertyPlans;
import dev.livingcities.property.PropertyService;
import dev.livingcities.property.Tenure;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * Real Estate Agency screen with three tabs: the market of the city (filters, list, details and a simple floor
 * plan), the player's own property (keys, locks, roommates, rent debt, selling to a friend or to the city, incoming
 * offers) and an ownership map of the city. Every button only sends a request; the server checks and answers with a
 * fresh {@link RealEstatePayload} and a feedback line.
 */
public class RealEstateScreen extends Screen implements FeedbackReceiver {
    private static final int COLOR_FRAME = 0xFF4F6B5A;
    private static final int COLOR_BODY = 0xFF1F2A25;
    private static final int COLOR_PANEL = 0xFF151D19;
    private static final int COLOR_SELECTED = 0xFF2F4239;
    private static final int COLOR_HOVER = 0xFF24322B;
    private static final int COLOR_TITLE = 0xFFE6F2EA;
    private static final int COLOR_LABEL = 0xFFA9C2B4;
    private static final int COLOR_MUTED = 0xFF6F8579;
    private static final int COLOR_TEXT = 0xFFE3EDE7;
    private static final int COLOR_GOLD = 0xFFE8C15A;
    private static final int COLOR_GOOD = 0xFF6FCF7F;
    private static final int COLOR_ERROR = 0xFFFF7070;

    private static final int WIDTH = 420;
    private static final int HEIGHT = 262;
    private static final int TAB_Y = 18;
    private static final int CONTENT_TOP = 38;
    private static final int PANEL_BOTTOM = HEIGHT - 44;
    private static final int LIST_WIDTH = 150;
    private static final int ROW_HEIGHT = 20;
    private static final int BUTTON_HEIGHT = 18;
    private static final int SMALL_BUTTON = 16;
    private static final int PLAN_BOX = 112;
    private static final int LEGEND_WIDTH = 112;

    private static final int TAB_LISTINGS = 0;
    private static final int TAB_MINE = 1;
    private static final int TAB_MAP = 2;

    private static final String[] SORT_KEYS = {LCLang.PROPERTY_SORT_CHEAP, LCLang.PROPERTY_SORT_EXPENSIVE,
            LCLang.PROPERTY_SORT_NEAR, LCLang.PROPERTY_SORT_LARGE};

    private RealEstatePayload data;
    private int tab;
    @Nullable
    private String selectedListing;
    @Nullable
    private String selectedHolding;
    @Nullable
    private PropertyPlanPayload plan;
    private int planFloor;
    private int listScroll;
    private double detailScroll;
    private int contentHeight;
    private int playerIndex;
    private String priceText = "";
    @Nullable
    private EditBox priceBox;
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;

    public RealEstateScreen(RealEstatePayload data) {
        super(data.title());
        this.data = data;
        this.tab = Mth.clamp(data.focus(), TAB_LISTINGS, TAB_MAP);
    }

    /** Fresh data from the server; {@code focus} -1 keeps the current tab. */
    public void update(RealEstatePayload payload) {
        this.data = payload;
        if (payload.focus() >= 0) {
            tab = Mth.clamp(payload.focus(), TAB_LISTINGS, TAB_MAP);
        }
        rebuildWidgets();
    }

    /** A floor plan answer; ignored when the player has selected another property meanwhile. */
    public void updatePlan(PropertyPlanPayload payload) {
        if (payload.property().equals(selectedListing)) {
            plan = payload;
            planFloor = payload.floor();
            rebuildWidgets();
        }
    }

    @Override
    public Component getTitle() {
        return data.title();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        feedback = message;
        feedbackSuccess = success;
    }

    // ---------------------------------------------------------------- selection helpers

    @Nullable
    private RealEstatePayload.Listing listing() {
        for (RealEstatePayload.Listing listing : data.listings()) {
            if (listing.id().equals(selectedListing)) {
                return listing;
            }
        }
        return null;
    }

    /** Rows of the "My property" tab: incoming offers first, then holdings. */
    private List<Object> mineRows() {
        List<Object> rows = new ArrayList<>(data.offers());
        rows.addAll(data.holdings());
        return rows;
    }

    private static String rowId(Object row) {
        return row instanceof RealEstatePayload.IncomingOffer offer ? "offer:" + offer.id()
                : ((RealEstatePayload.Holding) row).id();
    }

    @Nullable
    private Object mineSelection() {
        for (Object row : mineRows()) {
            if (rowId(row).equals(selectedHolding)) {
                return row;
            }
        }
        return null;
    }

    private int rowCount() {
        return switch (tab) {
            case TAB_LISTINGS -> data.listings().size();
            case TAB_MINE -> mineRows().size();
            default -> 0;
        };
    }

    private void select(String id) {
        if (tab == TAB_LISTINGS) {
            selectListing(id);
        } else {
            selectedHolding = id;
            playerIndex = 0;
        }
        detailScroll = 0;
        rebuildWidgets();
    }

    /** Selects a listing and asks the server for its ground floor plan. */
    private void selectListing(String id) {
        if (!id.equals(selectedListing)) {
            selectedListing = id;
            plan = null;
            planFloor = 0;
            LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.PLAN, id, 0, 0L, ""));
        }
    }

    /** Players the owner can pick for roommates and sales: online players, then roommates who are offline. */
    private List<RealEstatePayload.PlayerRef> candidates(RealEstatePayload.Holding holding) {
        Map<UUID, RealEstatePayload.PlayerRef> map = new LinkedHashMap<>();
        data.players().forEach(player -> map.put(player.id(), player));
        holding.roommates().forEach(mate -> map.putIfAbsent(mate.id(), mate));
        return new ArrayList<>(map.values());
    }

    @Nullable
    private RealEstatePayload.PlayerRef pickedPlayer(RealEstatePayload.Holding holding) {
        List<RealEstatePayload.PlayerRef> list = candidates(holding);
        return list.isEmpty() ? null : list.get(Math.floorMod(playerIndex, list.size()));
    }

    private static boolean isRoommate(RealEstatePayload.Holding holding, UUID id) {
        return holding.roommates().stream().anyMatch(mate -> mate.id().equals(id));
    }

    private static void send(PropertyActionPayload.Action action, String property) {
        LCNetwork.sendToServer(PropertyActionPayload.of(action, property));
    }

    // ---------------------------------------------------------------- widgets

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        priceBox = null;
        if (tab == TAB_LISTINGS && listing() == null && !data.listings().isEmpty()) {
            selectListing(data.listings().get(0).id());
        }
        if (tab == TAB_MINE && mineSelection() == null) {
            List<Object> rows = mineRows();
            selectedHolding = rows.isEmpty() ? null : rowId(rows.get(0));
        }
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, rowCount() - visibleRows()));

        String[] tabKeys = {LCLang.PROPERTY_TAB_LISTINGS, LCLang.PROPERTY_TAB_MINE, LCLang.PROPERTY_TAB_MAP};
        for (int i = 0; i < tabKeys.length; i++) {
            int index = i;
            Component label = Component.translatable(tabKeys[i]);
            if (i == TAB_MINE && !data.offers().isEmpty()) {
                label = Component.translatable(LCLang.PROPERTY_TAB_MINE_OFFERS, data.offers().size());
            }
            Button button = Button.builder(label, b -> {
                tab = index;
                listScroll = 0;
                detailScroll = 0;
                rebuildWidgets();
            }).bounds(left + 8 + i * 104, top + TAB_Y, 100, SMALL_BUTTON).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 56, top + HEIGHT - 26, 56, BUTTON_HEIGHT).build());

        switch (tab) {
            case TAB_LISTINGS -> initListings();
            case TAB_MINE -> initMine();
            default -> {
            }
        }
    }

    private int listTop() {
        return tab == TAB_LISTINGS ? CONTENT_TOP + 20 : CONTENT_TOP;
    }

    private void initListings() {
        int y = top + CONTENT_TOP;
        int w = (WIDTH - 16 - 6) / 4;
        PropertyService.Filter filter = currentFilter();
        Component kind = filter.kind() < 0 ? Component.translatable(LCLang.PROPERTY_FILTER_ALL)
                : PropertyKind.byOrdinal(filter.kind()).component();
        Component district = filter.district() < 0 ? Component.translatable(LCLang.PROPERTY_FILTER_ALL)
                : District.values()[Math.floorMod(filter.district(), District.values().length)].component();
        Component price = filter.maxPrice() <= 0 ? Component.translatable(LCLang.PROPERTY_FILTER_ANY)
                : Component.literal(Money.format(filter.maxPrice() * 100L, Money.localStyle()));
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_FILTER_KIND, kind), b -> sendFilter(new PropertyService.Filter(
                cycle(filter.kind(), PropertyKind.values().length), filter.district(), filter.sort(), filter.maxPrice())))
                .bounds(left + 8, y, w, SMALL_BUTTON).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_FILTER_DISTRICT, district), b -> sendFilter(new PropertyService.Filter(
                filter.kind(), cycle(filter.district(), District.values().length), filter.sort(), filter.maxPrice())))
                .bounds(left + 8 + (w + 2), y, w, SMALL_BUTTON).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_FILTER_SORT,
                Component.translatable(SORT_KEYS[Mth.clamp(filter.sort(), 0, SORT_KEYS.length - 1)])), b -> sendFilter(new PropertyService.Filter(
                filter.kind(), filter.district(), (filter.sort() + 1) % SORT_KEYS.length, filter.maxPrice())))
                .bounds(left + 8 + 2 * (w + 2), y, w, SMALL_BUTTON).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_FILTER_PRICE, price), b -> sendFilter(new PropertyService.Filter(
                filter.kind(), filter.district(), filter.sort(), nextPriceStep(filter.maxPrice()))))
                .bounds(left + 8 + 3 * (w + 2), y, w, SMALL_BUTTON).build());

        RealEstatePayload.Listing listing = listing();
        int buttonY = top + HEIGHT - 26;
        int x = left + LIST_WIDTH + 14;
        if (listing == null) {
            return;
        }
        Button buy = Button.builder(Component.translatable(LCLang.PROPERTY_BUY), b -> send(PropertyActionPayload.Action.BUY, listing.id()))
                .bounds(x, buttonY, 64, BUTTON_HEIGHT).build();
        Button rent = Button.builder(Component.translatable(LCLang.PROPERTY_RENT), b -> send(PropertyActionPayload.Action.RENT, listing.id()))
                .bounds(x + 66, buttonY, 64, BUTTON_HEIGHT).build();
        buy.active = data.atAgency();
        rent.active = data.atAgency();
        addRenderableWidget(buy);
        addRenderableWidget(rent);
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_WAY), b -> send(PropertyActionPayload.Action.WAYPOINT, listing.id()))
                .bounds(x + 132, buttonY, 56, BUTTON_HEIGHT).build());
        if (plan != null && plan.floors() > 1) {
            int planX = left + WIDTH - 8 - 6 - PLAN_BOX;
            int planY = top + listTop() + 4 + PLAN_BOX + 2;
            addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_PLAN_FLOOR, planFloor + 1, plan.floors()), b -> {
                int next = (planFloor + 1) % plan.floors();
                LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.PLAN, listing.id(), next, 0L, ""));
            }).bounds(planX, planY, PLAN_BOX, SMALL_BUTTON).build());
        }
    }

    private void initMine() {
        Object selection = mineSelection();
        int x = left + LIST_WIDTH + 14;
        int buttonY = top + HEIGHT - 26;
        if (selection instanceof RealEstatePayload.IncomingOffer offer) {
            addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_ACCEPT), b -> send(PropertyActionPayload.Action.ACCEPT_OFFER, offer.id()))
                    .bounds(x, buttonY, 80, BUTTON_HEIGHT).build());
            addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_DECLINE), b -> send(PropertyActionPayload.Action.DECLINE_OFFER, offer.id()))
                    .bounds(x + 82, buttonY, 80, BUTTON_HEIGHT).build());
            return;
        }
        if (!(selection instanceof RealEstatePayload.Holding holding)) {
            return;
        }
        String id = holding.id();
        if (!holding.owner()) {
            addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_MOVE_OUT), b -> send(PropertyActionPayload.Action.MOVE_OUT, id))
                    .bounds(x, buttonY, 66, BUTTON_HEIGHT).build());
            Button pay = Button.builder(Component.translatable(LCLang.PROPERTY_PAY_DEBT), b -> send(PropertyActionPayload.Action.PAY_DEBT, id))
                    .bounds(x + 68, buttonY, 66, BUTTON_HEIGHT).build();
            pay.active = holding.debt() > 0;
            addRenderableWidget(pay);
            addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_WAY), b -> send(PropertyActionPayload.Action.WAYPOINT, id))
                    .bounds(x + 136, buttonY, 52, BUTTON_HEIGHT).build());
            return;
        }
        boolean owned = holding.tenure() == Tenure.OWNED.ordinal();
        int panelWidth = WIDTH - LIST_WIDTH - 22 - 12;
        int third = (panelWidth - 4) / 3;
        int bx = x + 6;
        int rowY = top + PANEL_BOTTOM - 4 - (owned ? 3 : 2) * (SMALL_BUTTON + 2);

        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_MAKE_KEY), b -> send(PropertyActionPayload.Action.MAKE_KEY, id)).bounds(bx, rowY, third, SMALL_BUTTON).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_CHANGE_LOCKS), b -> send(PropertyActionPayload.Action.CHANGE_LOCKS, id)).bounds(bx + third + 2, rowY, third, SMALL_BUTTON).build());
        Button pay = Button.builder(Component.translatable(LCLang.PROPERTY_PAY_DEBT), b -> send(PropertyActionPayload.Action.PAY_DEBT, id))
                .bounds(bx + 2 * (third + 2), rowY, third, SMALL_BUTTON).build();
        pay.active = holding.debt() > 0;
        addRenderableWidget(pay);

        rowY += SMALL_BUTTON + 2;
        RealEstatePayload.PlayerRef picked = pickedPlayer(holding);
        int count = candidates(holding).size();
        Button player = Button.builder(picked == null ? Component.translatable(LCLang.PROPERTY_NO_PLAYERS)
                : Component.translatable(LCLang.PROPERTY_PLAYER, picked.name()), b -> {
            playerIndex++;
            rebuildWidgets();
        }).bounds(bx, rowY, third, SMALL_BUTTON).build();
        player.active = count > 1;
        addRenderableWidget(player);
        Button add = Button.builder(Component.translatable(LCLang.PROPERTY_ADD_ROOMMATE), b -> {
            if (picked != null) {
                LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.ADD_ROOMMATE, id, 0, 0L, picked.id().toString()));
            }
        }).bounds(bx + third + 2, rowY, third, SMALL_BUTTON).build();
        add.active = picked != null && !isRoommate(holding, picked.id());
        addRenderableWidget(add);
        Button remove = Button.builder(Component.translatable(LCLang.PROPERTY_REMOVE_ROOMMATE), b -> {
            if (picked != null) {
                LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.REMOVE_ROOMMATE, id, 0, 0L, picked.id().toString()));
            }
        }).bounds(bx + 2 * (third + 2), rowY, third, SMALL_BUTTON).build();
        remove.active = picked != null && isRoommate(holding, picked.id());
        addRenderableWidget(remove);

        if (owned) {
            rowY += SMALL_BUTTON + 2;
            if (holding.offerTo().isEmpty()) {
                priceBox = new EditBox(font, bx + 1, rowY + 1, third - 2, SMALL_BUTTON - 2, Component.translatable(LCLang.PROPERTY_PRICE_HINT));
                priceBox.setMaxLength(14);
                priceBox.setHint(Component.translatable(LCLang.PROPERTY_PRICE_HINT));
                priceBox.setValue(priceText);
                priceBox.setResponder(value -> priceText = value);
                addRenderableWidget(priceBox);
                Button offer = Button.builder(Component.translatable(LCLang.PROPERTY_OFFER), b -> {
                    OptionalLong amount = Money.parse(priceText);
                    if (amount.isEmpty() || amount.getAsLong() <= 0) {
                        showFeedback(Component.translatable(LCLang.PROPERTY_INVALID_PRICE), false);
                    } else if (picked != null) {
                        LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.OFFER, id, 0, amount.getAsLong(),
                                picked.id().toString()));
                    }
                }).bounds(bx + third + 2, rowY, 2 * third + 2, SMALL_BUTTON).build();
                offer.active = picked != null && data.players().stream().anyMatch(p -> p.id().equals(picked.id()));
                addRenderableWidget(offer);
            } else {
                addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_CANCEL_OFFER),
                        b -> send(PropertyActionPayload.Action.CANCEL_OFFER, id)).bounds(bx, rowY, panelWidth, SMALL_BUTTON).build());
            }
        }

        Button release = Button.builder(Component.translatable(owned ? LCLang.PROPERTY_SELL_CITY : LCLang.PROPERTY_END_LEASE),
                b -> send(owned ? PropertyActionPayload.Action.SELL_TO_CITY : PropertyActionPayload.Action.END_LEASE, id))
                .bounds(x, buttonY, 110, BUTTON_HEIGHT).build();
        release.active = data.atAgency();
        addRenderableWidget(release);
        addRenderableWidget(Button.builder(Component.translatable(LCLang.PROPERTY_WAY), b -> send(PropertyActionPayload.Action.WAYPOINT, id))
                .bounds(x + 112, buttonY, 56, BUTTON_HEIGHT).build());
    }

    private PropertyService.Filter currentFilter() {
        return new PropertyService.Filter(data.kind(), data.district(), data.sort(), (int) (data.maxPrice() / 100L));
    }

    private static int cycle(int value, int count) {
        return value + 1 >= count ? -1 : value + 1;
    }

    private static int nextPriceStep(int dollars) {
        int[] steps = PropertyService.Filter.PRICE_STEPS;
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] == dollars) {
                return steps[(i + 1) % steps.length];
            }
        }
        return steps[0];
    }

    private void sendFilter(PropertyService.Filter filter) {
        LCNetwork.sendToServer(new PropertyActionPayload(PropertyActionPayload.Action.FILTER, "", filter.pack(), 0L, ""));
    }

    // ---------------------------------------------------------------- input

    private int visibleRows() {
        return (PANEL_BOTTOM - listTop() - 4) / ROW_HEIGHT;
    }

    private int rowAt(double mouseX, double mouseY) {
        if (tab == TAB_MAP || mouseX < left + 8 || mouseX > left + 8 + LIST_WIDTH
                || mouseY < top + listTop() + 2 || mouseY > top + PANEL_BOTTOM - 2) {
            return -1;
        }
        int row = (int) ((mouseY - top - listTop() - 2) / ROW_HEIGHT) + listScroll;
        return row < rowCount() ? row : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                select(tab == TAB_LISTINGS ? data.listings().get(row).id() : rowId(mineRows().get(row)));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab != TAB_MAP && mouseX < left + 8 + LIST_WIDTH) {
            listScroll = Mth.clamp(listScroll - (int) Math.signum(scrollY), 0, Math.max(0, rowCount() - visibleRows()));
        } else {
            detailScroll -= scrollY * 20.0D;
        }
        return true;
    }

    // ---------------------------------------------------------------- rendering

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, COLOR_BODY);
        if (tab == TAB_MAP) {
            graphics.fill(left + 8, top + CONTENT_TOP, left + WIDTH - 8, top + PANEL_BOTTOM, COLOR_PANEL);
        } else {
            graphics.fill(left + 8, top + listTop(), left + 8 + LIST_WIDTH, top + PANEL_BOTTOM, COLOR_PANEL);
            graphics.fill(left + LIST_WIDTH + 14, top + listTop(), left + WIDTH - 8, top + PANEL_BOTTOM, COLOR_PANEL);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, data.title(), left + 8, top + 7, COLOR_TITLE, false);
        long balance = ClientBankCache.get().map(BankSyncPayload::checking).orElse(0L);
        Component balanceText = Component.translatable(LCLang.PROPERTY_BALANCE, Money.format(balance, Money.localStyle()));
        graphics.drawString(font, balanceText, left + WIDTH - 8 - font.width(balanceText), top + 7, COLOR_GOLD, false);
        switch (tab) {
            case TAB_LISTINGS -> renderListings(graphics, mouseX, mouseY);
            case TAB_MINE -> renderMine(graphics, mouseX, mouseY);
            default -> renderMap(graphics, mouseX, mouseY);
        }
        Component footer = feedback;
        int color = feedbackSuccess ? COLOR_GOOD : COLOR_ERROR;
        if (footer.getString().isEmpty()) {
            if (tab == TAB_LISTINGS) {
                footer = Component.translatable(LCLang.PROPERTY_SHOWING, data.listings().size(), data.matches());
                color = COLOR_MUTED;
            } else if (!data.atAgency() && tab == TAB_MINE) {
                footer = Component.translatable(LCLang.PROPERTY_AGENCY_HINT);
                color = COLOR_MUTED;
            }
        }
        List<FormattedCharSequence> lines = font.split(footer, WIDTH - 16);
        if (!lines.isEmpty()) {
            graphics.drawString(font, lines.get(0), left + 8, top + PANEL_BOTTOM + 4, color, false);
        }
    }

    private void drawRowBackground(GuiGraphics graphics, int y, boolean selected, boolean hovered) {
        if (selected || hovered) {
            graphics.fill(left + 8, y, left + 8 + LIST_WIDTH, y + ROW_HEIGHT, selected ? COLOR_SELECTED : COLOR_HOVER);
        }
    }

    private void renderListings(GuiGraphics graphics, int mouseX, int mouseY) {
        int hovered = rowAt(mouseX, mouseY);
        if (data.listings().isEmpty()) {
            text(graphics, Component.translatable(data.map().isEmpty() ? LCLang.PROPERTY_NO_CITY : LCLang.PROPERTY_LIST_EMPTY),
                    left + 12, top + listTop() + 4, LIST_WIDTH - 8, COLOR_MUTED);
        }
        int rows = Math.min(visibleRows(), data.listings().size() - listScroll);
        for (int r = 0; r < rows; r++) {
            int i = r + listScroll;
            RealEstatePayload.Listing listing = data.listings().get(i);
            int y = top + listTop() + 2 + r * ROW_HEIGHT;
            drawRowBackground(graphics, y, listing.id().equals(selectedListing), hovered == i);
            graphics.drawString(font, font.plainSubstrByWidth(listing.label().getString(), LIST_WIDTH - 8), left + 12, y + 2, COLOR_TEXT, false);
            Component sub = Component.translatable(LCLang.PROPERTY_ROW_PRICE, Money.format(listing.price(), Money.localStyle()),
                    Money.format(listing.rent(), Money.localStyle()));
            graphics.drawString(font, font.plainSubstrByWidth(sub.getString(), LIST_WIDTH - 8), left + 12, y + 11, COLOR_MUTED, false);
        }
        RealEstatePayload.Listing listing = listing();
        if (listing == null) {
            return;
        }
        int x = left + LIST_WIDTH + 20;
        int planX = left + WIDTH - 8 - 6 - PLAN_BOX;
        int width = planX - x - 6;
        int y = top + listTop() + 4;
        y = text(graphics, listing.label(), x, y, width, COLOR_GOLD) + 2;
        y = text(graphics, Component.translatable(LCLang.PROPERTY_KIND_DISTRICT, PropertyKind.byOrdinal(listing.kind()).component(),
                District.values()[Math.floorMod(listing.district(), District.values().length)].component()), x, y, width, COLOR_LABEL);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_SIZE, listing.size()), x, y, width, COLOR_TEXT);
        if (listing.floor() > 0) {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_ON_FLOOR, listing.floor() + 1), x, y, width, COLOR_TEXT);
        } else {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_FLOORS, listing.floors()), x, y, width, COLOR_TEXT);
        }
        y = text(graphics, Component.translatable(LCLang.PROPERTY_BEDS, listing.beds()), x, y, width, COLOR_TEXT);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_DISTANCE, listing.distance()), x, y, width, COLOR_TEXT) + 4;
        y = text(graphics, Component.translatable(LCLang.PROPERTY_PRICE, Money.format(listing.price(), Money.localStyle())), x, y, width, COLOR_GOLD);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_DAILY_RENT, Money.format(listing.rent(), Money.localStyle())), x, y, width, COLOR_GOLD) + 4;
        if (!data.atAgency()) {
            text(graphics, Component.translatable(LCLang.PROPERTY_AGENCY_HINT), x, y, width, COLOR_MUTED);
        }
        renderPlan(graphics, planX, top + listTop() + 4, mouseX, mouseY);
    }

    private void renderPlan(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        graphics.fill(x - 1, y - 1, x + PLAN_BOX + 1, y + PLAN_BOX + 1, COLOR_FRAME);
        graphics.fill(x, y, x + PLAN_BOX, y + PLAN_BOX, 0xFF0E1411);
        if (plan == null || plan.width() <= 0 || plan.depth() <= 0) {
            Component loading = Component.translatable(LCLang.PROPERTY_PLAN_LOADING);
            graphics.drawString(font, loading, x + (PLAN_BOX - font.width(loading)) / 2, y + PLAN_BOX / 2 - 4, COLOR_MUTED, false);
            return;
        }
        float scale = Math.min((float) PLAN_BOX / plan.width(), (float) PLAN_BOX / plan.depth());
        int offsetX = x + (int) ((PLAN_BOX - plan.width() * scale) / 2);
        int offsetY = y + (int) ((PLAN_BOX - plan.depth() * scale) / 2);
        int hoveredCell = -1;
        for (int cz = 0; cz < plan.depth(); cz++) {
            for (int cx = 0; cx < plan.width(); cx++) {
                int cell = plan.cell(cx, cz);
                if (cell == PropertyPlans.EMPTY) {
                    continue;
                }
                int x0 = offsetX + (int) (cx * scale);
                int y0 = offsetY + (int) (cz * scale);
                int x1 = Math.max(x0 + 1, offsetX + (int) ((cx + 1) * scale));
                int y1 = Math.max(y0 + 1, offsetY + (int) ((cz + 1) * scale));
                graphics.fill(x0, y0, x1, y1, cellColor(cell));
                if (mouseX >= x0 && mouseX < x1 && mouseY >= y0 && mouseY < y1) {
                    hoveredCell = cell;
                }
            }
        }
        if (!plan.live()) {
            graphics.drawString(font, Component.translatable(LCLang.PROPERTY_PLAN_RECORDS), x + 2, y + PLAN_BOX - 9, COLOR_MUTED, false);
        }
        if (hoveredCell > 0) {
            graphics.renderTooltip(font, Component.translatable(LCLang.propertyPlanCell(hoveredCell)), mouseX, mouseY);
        }
    }

    private static int cellColor(int cell) {
        return switch (cell) {
            case PropertyPlans.FLOOR -> 0xFFCBB994;
            case PropertyPlans.WALL -> 0xFF4A4A4A;
            case PropertyPlans.DOOR -> 0xFF8A5A2B;
            case PropertyPlans.BED -> 0xFFC0392B;
            case PropertyPlans.FURNITURE -> 0xFFE08E3C;
            case PropertyPlans.WINDOW -> 0xFF8FD3F4;
            case PropertyPlans.YARD -> 0xFF4E8F3A;
            case PropertyPlans.MAILBOX -> 0xFF2F6FD6;
            default -> 0xFF000000;
        };
    }

    private void renderMine(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Object> rows = mineRows();
        int hovered = rowAt(mouseX, mouseY);
        if (rows.isEmpty()) {
            text(graphics, Component.translatable(LCLang.PROPERTY_MINE_EMPTY), left + 12, top + listTop() + 4, LIST_WIDTH - 8, COLOR_MUTED);
        }
        int count = Math.min(visibleRows(), rows.size() - listScroll);
        for (int r = 0; r < count; r++) {
            int i = r + listScroll;
            Object row = rows.get(i);
            int y = top + listTop() + 2 + r * ROW_HEIGHT;
            drawRowBackground(graphics, y, rowId(row).equals(selectedHolding), hovered == i);
            if (row instanceof RealEstatePayload.IncomingOffer offer) {
                graphics.drawString(font, font.plainSubstrByWidth(offer.label().getString(), LIST_WIDTH - 8), left + 12, y + 2, COLOR_GOLD, false);
                graphics.drawString(font, font.plainSubstrByWidth(Component.translatable(LCLang.PROPERTY_ROW_OFFER, offer.seller()).getString(),
                        LIST_WIDTH - 8), left + 12, y + 11, COLOR_GOLD, false);
            } else {
                RealEstatePayload.Holding holding = (RealEstatePayload.Holding) row;
                graphics.drawString(font, font.plainSubstrByWidth(holding.label().getString(), LIST_WIDTH - 8), left + 12, y + 2, COLOR_TEXT, false);
                Component status = holding.owner() ? Tenure.values()[Math.floorMod(holding.tenure(), Tenure.values().length)].component()
                        : Component.translatable(LCLang.PROPERTY_ROOMMATE_OF, holding.ownerName());
                graphics.drawString(font, font.plainSubstrByWidth(status.getString(), LIST_WIDTH - 8), left + 12, y + 11,
                        holding.debt() > 0 ? COLOR_ERROR : COLOR_MUTED, false);
            }
        }

        Object selection = mineSelection();
        int x = left + LIST_WIDTH + 20;
        int width = WIDTH - LIST_WIDTH - 40;
        int viewTop = top + listTop() + 3;
        int viewBottom = selection instanceof RealEstatePayload.Holding holding && holding.owner()
                ? top + PANEL_BOTTOM - 6 - (holding.tenure() == Tenure.OWNED.ordinal() ? 3 : 2) * (SMALL_BUTTON + 2)
                : top + PANEL_BOTTOM - 3;
        int viewHeight = viewBottom - viewTop;
        int maxScroll = Math.max(0, contentHeight - viewHeight);
        detailScroll = Mth.clamp(detailScroll, 0.0D, maxScroll);
        graphics.enableScissor(x - 4, viewTop, x + width + 4, viewBottom);
        int start = viewTop + 1 - (int) detailScroll;
        int y = start;
        if (selection instanceof RealEstatePayload.IncomingOffer offer) {
            y = text(graphics, offer.label(), x, y, width, COLOR_GOLD) + 2;
            y = text(graphics, Component.translatable(LCLang.PROPERTY_OFFER_DETAILS, offer.seller(),
                    Money.format(offer.price(), Money.localStyle())), x, y, width, COLOR_TEXT) + 2;
            y = text(graphics, Component.translatable(LCLang.PROPERTY_OFFER_HINT), x, y, width, COLOR_MUTED);
        } else if (selection instanceof RealEstatePayload.Holding holding) {
            y = holdingDetails(graphics, holding, x, y, width);
        }
        graphics.disableScissor();
        contentHeight = y - start + 2;
        if (maxScroll > 0) {
            int barHeight = Math.max(10, viewHeight * viewHeight / Math.max(1, contentHeight));
            int barY = viewTop + (int) ((viewHeight - barHeight) * (detailScroll / maxScroll));
            graphics.fill(left + WIDTH - 11, barY, left + WIDTH - 9, barY + barHeight, COLOR_FRAME);
        }
    }

    private int holdingDetails(GuiGraphics graphics, RealEstatePayload.Holding holding, int x, int y, int width) {
        y = text(graphics, holding.label(), x, y, width, COLOR_GOLD) + 2;
        Tenure tenure = Tenure.values()[Math.floorMod(holding.tenure(), Tenure.values().length)];
        y = text(graphics, Component.translatable(LCLang.PROPERTY_KIND_DISTRICT, PropertyKind.byOrdinal(holding.kind()).component(),
                District.values()[Math.floorMod(holding.district(), District.values().length)].component()), x, y, width, COLOR_LABEL);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_SIZE_BEDS, holding.size(), holding.beds()), x, y, width, COLOR_TEXT);
        if (holding.owner()) {
            y = text(graphics, tenure.component(), x, y, width, COLOR_TEXT);
        } else {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_ROOMMATE_OF, holding.ownerName()), x, y, width, COLOR_TEXT);
        }
        if (tenure == Tenure.OWNED && holding.owner()) {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_SELL_BACK, Money.format(holding.sellBack(), Money.localStyle())),
                    x, y, width, COLOR_TEXT);
        }
        if (tenure == Tenure.RENTED) {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_RENT_SHARE, Money.format(holding.dailyRent(), Money.localStyle()),
                    Money.format(holding.share(), Money.localStyle())), x, y, width, COLOR_TEXT);
        }
        if (holding.debt() > 0) {
            y = text(graphics, holding.evictIn() >= 0
                    ? Component.translatable(LCLang.PROPERTY_DEBT_EVICT, Money.format(holding.debt(), Money.localStyle()), holding.evictIn())
                    : Component.translatable(LCLang.PROPERTY_DEBT, Money.format(holding.debt(), Money.localStyle())), x, y, width, COLOR_ERROR);
        }
        List<String> names = holding.roommates().stream().map(RealEstatePayload.PlayerRef::name).toList();
        y = text(graphics, names.isEmpty() ? Component.translatable(LCLang.PROPERTY_ROOMMATES_NONE)
                : Component.translatable(LCLang.PROPERTY_ROOMMATES, String.join(", ", names)), x, y, width, COLOR_LABEL);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_LOCK, holding.lock()), x, y, width, COLOR_MUTED);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_MAIL, holding.mail()), x, y, width, holding.mail() > 0 ? COLOR_GOOD : COLOR_MUTED);
        y = text(graphics, Component.translatable(LCLang.PROPERTY_DISTANCE, holding.distance()), x, y, width, COLOR_MUTED);
        if (!holding.offerTo().isEmpty()) {
            y = text(graphics, Component.translatable(LCLang.PROPERTY_OFFER_PENDING, holding.offerTo(),
                    Money.format(holding.offerPrice(), Money.localStyle())), x, y + 2, width, COLOR_GOLD);
        }
        return y;
    }

    private void renderMap(GuiGraphics graphics, int mouseX, int mouseY) {
        int boxLeft = left + 12;
        int boxTop = top + CONTENT_TOP + 4;
        int boxWidth = WIDTH - 24 - LEGEND_WIDTH - 6;
        int boxHeight = PANEL_BOTTOM - CONTENT_TOP - 8;
        if (data.map().isEmpty()) {
            text(graphics, Component.translatable(LCLang.PROPERTY_NO_CITY), boxLeft, boxTop + 4, boxWidth, COLOR_MUTED);
            return;
        }
        RealEstatePayload.CityMap map = data.map().get();
        int spanX = Math.max(1, map.maxX() - map.minX() + 1);
        int spanZ = Math.max(1, map.maxZ() - map.minZ() + 1);
        float scale = Math.min((float) boxWidth / spanX, (float) boxHeight / spanZ);
        int offsetX = boxLeft + (int) ((boxWidth - spanX * scale) / 2);
        int offsetY = boxTop + (int) ((boxHeight - spanZ * scale) / 2);
        graphics.fill(offsetX, offsetY, offsetX + (int) (spanX * scale), offsetY + (int) (spanZ * scale), 0xFF3A3F44);
        RealEstatePayload.MapPlot hovered = null;
        for (RealEstatePayload.MapPlot plot : map.plots()) {
            int x0 = offsetX + (int) ((plot.minX() - map.minX()) * scale);
            int y0 = offsetY + (int) ((plot.minZ() - map.minZ()) * scale);
            int x1 = Math.max(x0 + 2, offsetX + (int) ((plot.maxX() + 1 - map.minX()) * scale));
            int y1 = Math.max(y0 + 2, offsetY + (int) ((plot.maxZ() + 1 - map.minZ()) * scale));
            PropertyMapStatus status = PropertyMapStatus.values()[Math.floorMod(plot.status(), PropertyMapStatus.values().length)];
            graphics.fill(x0, y0, x1, y1, 0xFF101010);
            graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, statusColor(status));
            if (mouseX >= x0 && mouseX < x1 && mouseY >= y0 && mouseY < y1) {
                hovered = plot;
                graphics.renderOutline(x0, y0, x1 - x0, y1 - y0, 0xFFFFFFFF);
            }
        }
        int px = offsetX + (int) ((map.playerX() - map.minX()) * scale);
        int py = offsetY + (int) ((map.playerZ() - map.minZ()) * scale);
        if (px >= offsetX && py >= offsetY && px <= offsetX + spanX * scale && py <= offsetY + spanZ * scale) {
            graphics.fill(px - 2, py - 2, px + 3, py + 3, 0xFF000000);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFFFFF);
        }

        int lx = left + WIDTH - 8 - LEGEND_WIDTH;
        int ly = boxTop;
        ly = text(graphics, map.name(), lx, ly, LEGEND_WIDTH - 4, COLOR_GOLD) + 2;
        for (PropertyMapStatus status : PropertyMapStatus.values()) {
            graphics.fill(lx, ly + 1, lx + 7, ly + 8, statusColor(status));
            ly = text(graphics, status.component(), lx + 10, ly, LEGEND_WIDTH - 14, COLOR_TEXT) + 1;
        }
        graphics.fill(lx + 1, ly + 2, lx + 6, ly + 7, 0xFFFFFFFF);
        text(graphics, Component.translatable(LCLang.PROPERTY_MAP_YOU), lx + 10, ly, LEGEND_WIDTH - 14, COLOR_TEXT);

        if (hovered != null) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(PlotType.values()[Math.floorMod(hovered.type(), PlotType.values().length)].component());
            tooltip.add(PropertyMapStatus.values()[Math.floorMod(hovered.status(), PropertyMapStatus.values().length)].component()
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            if (hovered.forSale() > 0) {
                tooltip.add(Component.translatable(LCLang.PROPERTY_MAP_FOR_SALE, hovered.forSale()).withStyle(net.minecraft.ChatFormatting.GREEN));
            }
            if (!hovered.owners().isEmpty()) {
                tooltip.add(Component.translatable(LCLang.PROPERTY_MAP_OWNERS, hovered.owners()).withStyle(net.minecraft.ChatFormatting.AQUA));
            }
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    private static int statusColor(PropertyMapStatus status) {
        return switch (status) {
            case CITY -> 0xFF8C8C8C;
            case OCCUPIED -> 0xFFB08A5A;
            case FOR_SALE -> 0xFF4FBF5F;
            case MINE -> 0xFFE8C15A;
            case SHARED -> 0xFF7FC8F0;
            case OTHER_PLAYER -> 0xFFC05A5A;
            case OPEN_SPACE -> 0xFF3F6E3A;
        };
    }

    private int text(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
