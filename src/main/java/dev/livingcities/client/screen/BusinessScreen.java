package dev.livingcities.client.screen;

import dev.livingcities.business.BusinessEvent;
import dev.livingcities.business.BusinessRole;
import dev.livingcities.business.BusinessType;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.BusinessActionPayload;
import dev.livingcities.network.s2c.BusinessStatePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * Business screen (default key N, or Sneak + right-click on the counter of one's own business): the player's businesses
 * and invitations on the left; overview, hired staff, goods and prices, finances and partners of the selected one on the
 * right. Every change is a {@link BusinessActionPayload}; the server answers with fresh state and a feedback line.
 */
public class BusinessScreen extends Screen implements FeedbackReceiver {
    private static final int COLOR_FRAME = 0xFF4F5E6B;
    private static final int COLOR_BODY = 0xFF1F262E;
    private static final int COLOR_PANEL = 0xFF151A20;
    private static final int COLOR_SELECTED = 0xFF2E3A47;
    private static final int COLOR_HOVER = 0xFF232C36;
    private static final int COLOR_TITLE = 0xFFE6EEF5;
    private static final int COLOR_LABEL = 0xFFAAB8C4;
    private static final int COLOR_MUTED = 0xFF6F7E8B;
    private static final int COLOR_TEXT = 0xFFE2E8EE;
    private static final int COLOR_GOLD = 0xFFE8C15A;
    private static final int COLOR_GOOD = 0xFF6FCF7F;
    private static final int COLOR_ERROR = 0xFFFF7070;
    private static final int COLOR_INVITE = 0xFF8FC3F0;

    private static final int WIDTH = 430;
    private static final int HEIGHT = 262;
    private static final int PANEL_BOTTOM = HEIGHT - 32;
    private static final int LIST_WIDTH = 112;
    private static final int LIST_TOP = 24;
    private static final int ROW = 13;
    private static final int CONTENT_TOP = 42;
    private static final int OFFER_ROW = 19;

    private static final int TAB_OVERVIEW = 0;
    private static final int TAB_STAFF = 1;
    private static final int TAB_GOODS = 2;
    private static final int TAB_FINANCES = 3;
    private static final int TAB_PARTNERS = 4;
    private static final String[] TAB_KEYS = {LCLang.BUSINESS_TAB_OVERVIEW, LCLang.BUSINESS_TAB_STAFF, LCLang.BUSINESS_TAB_GOODS,
            LCLang.BUSINESS_TAB_FINANCES, LCLang.BUSINESS_TAB_PARTNERS};

    private BusinessStatePayload state;
    private int tab = TAB_OVERVIEW;
    /** Selected invitation (business id), shown instead of a business. */
    @Nullable
    private String selectedInvite;
    private int offerScroll;
    private String layoutKey = "";
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;
    @Nullable
    private EditBox amountBox;
    @Nullable
    private EditBox wageBox;
    private String amountText = "";
    private String wageText = "20";
    private int inviteIndex;
    private boolean inviteEmployee = true;

    public BusinessScreen(BusinessStatePayload state) {
        super(Component.translatable(LCLang.BUSINESS_TITLE));
        this.state = state;
    }

    public void update(BusinessStatePayload payload) {
        this.state = payload;
        if (selectedInvite != null && payload.invitations().stream().noneMatch(invite -> invite.id().equals(selectedInvite))) {
            selectedInvite = null;
        }
        if (!computeLayoutKey().equals(layoutKey)) {
            keepTexts();
            rebuildWidgets();
        }
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        feedback = message;
        feedbackSuccess = success;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        LCNetwork.sendToServer(BusinessActionPayload.of(BusinessActionPayload.Action.CLOSE, ""));
        super.removed();
    }

    private Optional<BusinessStatePayload.Detail> detail() {
        return selectedInvite == null ? state.detail() : Optional.empty();
    }

    private BusinessRole role() {
        return detail().map(d -> BusinessRole.byOrdinal(d.role())).orElse(BusinessRole.EMPLOYEE);
    }

    private void act(BusinessActionPayload.Action action, int a, long amount, String target) {
        detail().ifPresent(d -> LCNetwork.sendToServer(new BusinessActionPayload(action, d.id(), a, amount, target)));
    }

    private String computeLayoutKey() {
        StringBuilder key = new StringBuilder().append(tab).append('|').append(selectedInvite).append('|').append(offerScroll)
                .append('|').append(state.businesses().size()).append('|').append(state.invitations().size());
        detail().ifPresent(d -> key.append('|').append(d.id()).append(d.role()).append(d.staff().size()).append(':')
                .append(d.candidates().size()).append(':').append(d.people().size()).append(':').append(d.offers().size()).append(':')
                .append(d.autoRestock()).append(':').append(d.invitable().size()).append(':').append(d.payoutPercent()).append(':')
                .append(d.officePrice()).append(':').append(d.staff().size() < state.limits().maxStaff()));
        detail().ifPresent(d -> d.offers().forEach(offer -> key.append(',').append(offer.price()).append(offer.stock() < offer.maxStock())));
        detail().ifPresent(d -> d.people().forEach(person -> key.append(';').append(person.wage()).append(person.minutesToday() < 0)));
        return key.toString();
    }

    private void keepTexts() {
        if (amountBox != null) {
            amountText = amountBox.getValue();
        }
        if (wageBox != null) {
            wageText = wageBox.getValue();
        }
    }

    // ------------------------------------------------------------------------------------------------ widgets

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        amountBox = null;
        wageBox = null;
        layoutKey = computeLayoutKey();
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 60, top + HEIGHT - 24, 60, 18).build());
        int x = contentX();
        int w = contentWidth();
        if (selectedInvite != null) {
            initInvite(x, w);
            return;
        }
        if (detail().isEmpty()) {
            return;
        }
        int tabWidth = (w - 4 * 2) / 5;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            int index = i;
            Button button = Button.builder(Component.translatable(TAB_KEYS[i]), b -> {
                tab = index;
                offerScroll = 0;
                keepTexts();
                rebuildWidgets();
            }).bounds(x + i * (tabWidth + 2), top + 20, tabWidth, 16).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        BusinessStatePayload.Detail d = detail().get();
        switch (tab) {
            case TAB_OVERVIEW -> initOverview(d, x, w);
            case TAB_STAFF -> initStaff(d, x, w);
            case TAB_GOODS -> initGoods(d, x, w);
            case TAB_PARTNERS -> initPartners(d, x, w);
            default -> {
            }
        }
    }

    private int contentX() {
        return left + LIST_WIDTH + 18;
    }

    private int contentWidth() {
        return WIDTH - LIST_WIDTH - 28;
    }

    private void initInvite(int x, int w) {
        String id = selectedInvite;
        int y = top + PANEL_BOTTOM - 24;
        addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_ACCEPT),
                b -> LCNetwork.sendToServer(new BusinessActionPayload(BusinessActionPayload.Action.ACCEPT, id, 0, 0L, "")))
                .bounds(x, y, 90, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_DECLINE),
                b -> LCNetwork.sendToServer(new BusinessActionPayload(BusinessActionPayload.Action.DECLINE, id, 0, 0L, "")))
                .bounds(x + 94, y, 90, 18).build());
    }

    private void initOverview(BusinessStatePayload.Detail d, int x, int w) {
        BusinessRole role = BusinessRole.byOrdinal(d.role());
        int y = top + PANEL_BOTTOM - 22;
        if (role.manages()) {
            amountBox = new EditBox(font, x, y, 70, 18, Component.translatable(LCLang.BUSINESS_AMOUNT_HINT));
            amountBox.setMaxLength(16);
            amountBox.setHint(Component.translatable(LCLang.BUSINESS_AMOUNT_HINT));
            amountBox.setValue(amountText);
            addRenderableWidget(amountBox);
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_DEPOSIT), b -> money(true))
                    .bounds(x + 74, y, 66, 18).build());
            if (role == BusinessRole.OWNER) {
                addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_WITHDRAW), b -> money(false))
                        .bounds(x + 144, y, 66, 18).build());
                int py = y - 22;
                addRenderableWidget(Button.builder(Component.literal("-10"),
                        b -> act(BusinessActionPayload.Action.PAYOUT_PERCENT, Math.max(0, d.payoutPercent() - 10), 0L, ""))
                        .bounds(x + w - 62, py, 30, 18).build());
                addRenderableWidget(Button.builder(Component.literal("+10"),
                        b -> act(BusinessActionPayload.Action.PAYOUT_PERCENT, Math.min(100, d.payoutPercent() + 10), 0L, ""))
                        .bounds(x + w - 30, py, 30, 18).build());
            }
        }
        if (role != BusinessRole.OWNER) {
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_LEAVE),
                    b -> act(BusinessActionPayload.Action.LEAVE, 0, 0L, "")).bounds(x + w - 70, y, 70, 18).build());
        }
    }

    private void money(boolean deposit) {
        if (amountBox == null) {
            return;
        }
        OptionalLong cents = Money.parse(amountBox.getValue());
        if (cents.isEmpty() || cents.getAsLong() <= 0) {
            showFeedback(Component.translatable(LCLang.BUSINESS_AMOUNT_INVALID), false);
            return;
        }
        act(deposit ? BusinessActionPayload.Action.DEPOSIT : BusinessActionPayload.Action.WITHDRAW, 0, cents.getAsLong(), "");
        amountBox.setValue("");
        amountText = "";
    }

    private void initStaff(BusinessStatePayload.Detail d, int x, int w) {
        if (!BusinessRole.byOrdinal(d.role()).manages()) {
            return;
        }
        int y = top + CONTENT_TOP + 12;
        for (int i = 0; i < d.staff().size(); i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_FIRE),
                    b -> act(BusinessActionPayload.Action.FIRE, index, 0L, "")).bounds(x + w - 44, y + i * ROW - 2, 44, 12).build());
        }
        int cy = candidatesTop(d);
        for (int i = 0; i < d.candidates().size(); i++) {
            int index = i;
            Button hire = Button.builder(Component.translatable(LCLang.BUSINESS_HIRE),
                    b -> act(BusinessActionPayload.Action.HIRE, index, 0L, "")).bounds(x + w - 44, cy + i * ROW - 2, 44, 12).build();
            hire.active = d.staff().size() < state.limits().maxStaff();
            addRenderableWidget(hire);
        }
    }

    private int candidatesTop(BusinessStatePayload.Detail d) {
        return top + CONTENT_TOP + 12 + Math.max(1, d.staff().size()) * ROW + 16;
    }

    private int visibleOffers() {
        return (PANEL_BOTTOM - CONTENT_TOP - 36) / OFFER_ROW;
    }

    private void initGoods(BusinessStatePayload.Detail d, int x, int w) {
        boolean manages = BusinessRole.byOrdinal(d.role()).manages();
        BusinessStatePayload.Limits limits = state.limits();
        if (BusinessType.byOrdinal(d.type()) == BusinessType.OFFICE) {
            if (manages) {
                int y = top + CONTENT_TOP + 34;
                priceButtons(x + w - 64, y, d.officePrice(), 0, limits);
            }
            return;
        }
        if (manages) {
            int y = top + CONTENT_TOP;
            addRenderableWidget(Button.builder(Component.translatable(d.autoRestock() ? LCLang.BUSINESS_AUTO_ON_BUTTON : LCLang.BUSINESS_AUTO_OFF_BUTTON),
                    b -> act(BusinessActionPayload.Action.AUTO_RESTOCK, d.autoRestock() ? 0 : 1, 0L, ""))
                    .bounds(x, y, 112, 14).build());
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_ORDER_ALL),
                    b -> act(BusinessActionPayload.Action.ORDER, -1, 0L, "")).bounds(x + 116, y, 80, 14).build());
            int common = d.offers().isEmpty() ? 100 : d.offers().get(0).price();
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_ALL_PRICES_DOWN),
                    b -> act(BusinessActionPayload.Action.SET_ALL_PRICES, 0, Math.max(limits.minPrice(), common - 10), ""))
                    .bounds(x + w - 58, y, 28, 14).build());
            addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_ALL_PRICES_UP),
                    b -> act(BusinessActionPayload.Action.SET_ALL_PRICES, 0, Math.min(limits.maxPrice(), common + 10), ""))
                    .bounds(x + w - 28, y, 28, 14).build());
        }
        int rows = visibleOffers();
        offerScroll = Mth.clamp(offerScroll, 0, Math.max(0, d.offers().size() - rows));
        if (!manages) {
            return;
        }
        for (int row = 0; row < rows && offerScroll + row < d.offers().size(); row++) {
            int index = offerScroll + row;
            BusinessStatePayload.Offer offer = d.offers().get(index);
            int y = top + CONTENT_TOP + 30 + row * OFFER_ROW;
            if (offer.sold()) {
                priceButtons(x + w - 104, y + 2, offer.price(), index, limits);
                Button order = Button.builder(Component.translatable(LCLang.BUSINESS_ORDER),
                        b -> act(BusinessActionPayload.Action.ORDER, index, 0L, "")).bounds(x + w - 40, y + 2, 40, 14).build();
                order.active = offer.stock() < offer.maxStock();
                order.setTooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_ORDER_TOOLTIP,
                        Money.format(wholesale(offer) * Math.max(0, offer.maxStock() - offer.stock()), Money.localStyle()))));
                addRenderableWidget(order);
            }
        }
    }

    private long wholesale(BusinessStatePayload.Offer offer) {
        return Math.max(1L, Math.round(offer.basePrice() * state.limits().wholesalePercent() / 100.0D));
    }

    private void priceButtons(int x, int y, int price, int index, BusinessStatePayload.Limits limits) {
        Button down = Button.builder(Component.literal("-"),
                b -> act(BusinessActionPayload.Action.SET_PRICE, index, Math.max(limits.minPrice(), price - (hasShiftDown() ? 50 : 10)), ""))
                .bounds(x, y, 14, 14).build();
        down.active = price > limits.minPrice();
        down.setTooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_PRICE_TOOLTIP)));
        addRenderableWidget(down);
        Button up = Button.builder(Component.literal("+"),
                b -> act(BusinessActionPayload.Action.SET_PRICE, index, Math.min(limits.maxPrice(), price + (hasShiftDown() ? 50 : 10)), ""))
                .bounds(x + 46, y, 14, 14).build();
        up.active = price < limits.maxPrice();
        up.setTooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_PRICE_TOOLTIP)));
        addRenderableWidget(up);
    }

    private void initPartners(BusinessStatePayload.Detail d, int x, int w) {
        if (BusinessRole.byOrdinal(d.role()) != BusinessRole.OWNER) {
            return;
        }
        int y = top + CONTENT_TOP + 12;
        for (int i = 0; i < d.people().size(); i++) {
            BusinessStatePayload.Person person = d.people().get(i);
            int rowY = y + i * ROW - 2;
            addRenderableWidget(Button.builder(Component.literal("✕"),
                    b -> act(BusinessActionPayload.Action.REMOVE_PERSON, 0, 0L, person.uuid()))
                    .bounds(x + w - 14, rowY, 14, 12).tooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_REMOVE))).build());
            if (BusinessRole.byOrdinal(person.role()) == BusinessRole.EMPLOYEE && person.minutesToday() >= 0) {
                addRenderableWidget(Button.builder(Component.literal("-"),
                        b -> act(BusinessActionPayload.Action.SET_WAGE, 0, Math.max(0L, person.wage() - 500L), person.uuid()))
                        .bounds(x + w - 46, rowY, 14, 12).tooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_WAGE_TOOLTIP))).build());
                addRenderableWidget(Button.builder(Component.literal("+"),
                        b -> act(BusinessActionPayload.Action.SET_WAGE, 0, person.wage() + 500L, person.uuid()))
                        .bounds(x + w - 30, rowY, 14, 12).tooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_WAGE_TOOLTIP))).build());
            }
        }
        int iy = top + PANEL_BOTTOM - 22;
        List<String> names = d.invitable();
        if (names.isEmpty()) {
            return;
        }
        inviteIndex = Math.floorMod(inviteIndex, names.size());
        String name = names.get(inviteIndex);
        addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(name, 70)), b -> {
            inviteIndex++;
            keepTexts();
            rebuildWidgets();
        }).bounds(x, iy, 76, 18).tooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_INVITE_PLAYER_TOOLTIP))).build());
        addRenderableWidget(Button.builder(Component.translatable(inviteEmployee ? LCLang.BUSINESS_ROLE_EMPLOYEE_BUTTON
                : LCLang.BUSINESS_ROLE_CO_OWNER_BUTTON), b -> {
            inviteEmployee = !inviteEmployee;
            keepTexts();
            rebuildWidgets();
        }).bounds(x + 80, iy, 72, 18).build());
        if (inviteEmployee) {
            wageBox = new EditBox(font, x + 156, iy, 48, 18, Component.translatable(LCLang.BUSINESS_WAGE_HINT));
            wageBox.setMaxLength(10);
            wageBox.setValue(wageText);
            wageBox.setTooltip(Tooltip.create(Component.translatable(LCLang.BUSINESS_WAGE_HINT)));
            addRenderableWidget(wageBox);
        }
        addRenderableWidget(Button.builder(Component.translatable(LCLang.BUSINESS_INVITE), b -> {
            long wage = 0L;
            if (inviteEmployee) {
                OptionalLong cents = Money.parse(wageBox == null ? "" : wageBox.getValue());
                if (cents.isEmpty()) {
                    showFeedback(Component.translatable(LCLang.BUSINESS_AMOUNT_INVALID), false);
                    return;
                }
                wage = cents.getAsLong();
            }
            act(BusinessActionPayload.Action.INVITE, (inviteEmployee ? BusinessRole.EMPLOYEE : BusinessRole.CO_OWNER).ordinal(), wage, name);
        }).bounds(x + w - 60, iy, 60, 18).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (amountBox != null && amountBox.isFocused() && (keyCode == 257 || keyCode == 335)) {
            money(true);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ------------------------------------------------------------------------------------------------ input

    /** Rows of the left list: businesses, then invitations. */
    private int listRows() {
        return state.businesses().size() + state.invitations().size();
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < left + 8 || mouseX > left + 8 + LIST_WIDTH || mouseY < top + LIST_TOP) {
            return -1;
        }
        int row = (int) ((mouseY - top - LIST_TOP) / ROW);
        return row < listRows() ? row : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                if (row < state.businesses().size()) {
                    selectedInvite = null;
                    String id = state.businesses().get(row).id();
                    LCNetwork.sendToServer(BusinessActionPayload.of(BusinessActionPayload.Action.OPEN, id));
                } else {
                    selectedInvite = state.invitations().get(row - state.businesses().size()).id();
                }
                offerScroll = 0;
                keepTexts();
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == TAB_GOODS && detail().isPresent() && mouseX > contentX()) {
            int max = Math.max(0, detail().get().offers().size() - visibleOffers());
            int next = Mth.clamp(offerScroll - (int) Math.signum(scrollY), 0, max);
            if (next != offerScroll) {
                offerScroll = next;
                keepTexts();
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ------------------------------------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, COLOR_BODY);
        graphics.fill(left + 8, top + 20, left + 8 + LIST_WIDTH, top + PANEL_BOTTOM, COLOR_PANEL);
        graphics.fill(left + LIST_WIDTH + 14, top + 38, left + WIDTH - 8, top + PANEL_BOTTOM, COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, title, left + 8, top + 7, COLOR_TITLE, false);
        renderList(graphics, mouseX, mouseY);
        int x = contentX();
        int w = contentWidth();
        int y = top + CONTENT_TOP + 2;
        int bottom = top + PANEL_BOTTOM - 2;
        if (selectedInvite != null) {
            renderInvite(graphics, x, y, w, bottom);
        } else if (detail().isEmpty()) {
            wrap(graphics, Component.translatable(LCLang.BUSINESS_EMPTY), x, y, w, COLOR_MUTED, bottom);
        } else {
            BusinessStatePayload.Detail d = detail().get();
            switch (tab) {
                case TAB_OVERVIEW -> renderOverview(graphics, d, x, y, w, bottom);
                case TAB_STAFF -> renderStaff(graphics, d, x, y, w);
                case TAB_GOODS -> renderGoods(graphics, d, x, y, w, mouseX, mouseY);
                case TAB_FINANCES -> renderFinances(graphics, d, x, y, w, mouseX, mouseY);
                case TAB_PARTNERS -> renderPartners(graphics, d, x, y, w, bottom);
                default -> {
                }
            }
        }
        if (!feedback.getString().isEmpty()) {
            List<FormattedCharSequence> lines = font.split(feedback, WIDTH - 90);
            if (!lines.isEmpty()) {
                graphics.drawString(font, lines.get(0), left + 8, top + PANEL_BOTTOM + 8, feedbackSuccess ? COLOR_GOOD : COLOR_ERROR, false);
            }
        }
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        int hovered = rowAt(mouseX, mouseY);
        int y = top + LIST_TOP;
        String selectedId = detail().map(BusinessStatePayload.Detail::id).orElse(null);
        int row = 0;
        for (BusinessStatePayload.Entry entry : state.businesses()) {
            boolean selected = selectedInvite == null && entry.id().equals(selectedId);
            if (selected || hovered == row) {
                graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW - 2, selected ? COLOR_SELECTED : COLOR_HOVER);
            }
            BusinessRole role = BusinessRole.byOrdinal(entry.role());
            String marker = role == BusinessRole.OWNER ? "★ " : role == BusinessRole.CO_OWNER ? "☆ " : "• ";
            graphics.drawString(font, marker + font.plainSubstrByWidth(entry.label().getString(), LIST_WIDTH - 16), left + 12, y + 1,
                    COLOR_TEXT, false);
            y += ROW;
            row++;
        }
        for (BusinessStatePayload.Invitation invite : state.invitations()) {
            boolean selected = invite.id().equals(selectedInvite);
            if (selected || hovered == row) {
                graphics.fill(left + 8, y - 2, left + 8 + LIST_WIDTH, y + ROW - 2, selected ? COLOR_SELECTED : COLOR_HOVER);
            }
            graphics.drawString(font, "✉ " + font.plainSubstrByWidth(invite.label().getString(), LIST_WIDTH - 16), left + 12, y + 1,
                    COLOR_INVITE, false);
            y += ROW;
            row++;
        }
        if (row == 0) {
            wrap(graphics, Component.translatable(LCLang.BUSINESS_LIST_EMPTY), left + 12, y, LIST_WIDTH - 8, COLOR_MUTED, top + PANEL_BOTTOM - 2);
        }
    }

    private void renderInvite(GuiGraphics graphics, int x, int y, int w, int bottom) {
        Optional<BusinessStatePayload.Invitation> found = state.invitations().stream().filter(i -> i.id().equals(selectedInvite)).findFirst();
        if (found.isEmpty()) {
            return;
        }
        BusinessStatePayload.Invitation invite = found.get();
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_INVITATION), x, y, COLOR_GOLD, false);
        y = wrap(graphics, invite.label(), x, y + 12, w, COLOR_TEXT, bottom);
        BusinessRole role = BusinessRole.byOrdinal(invite.role());
        y = wrap(graphics, Component.translatable(role == BusinessRole.EMPLOYEE ? LCLang.BUSINESS_INVITATION_EMPLOYEE
                : LCLang.BUSINESS_INVITATION_CO_OWNER, invite.from(), Money.format(invite.wage(), Money.localStyle()),
                state.limits().workMinutes()), x, y + 4, w, COLOR_LABEL, bottom);
    }

    private void renderOverview(GuiGraphics graphics, BusinessStatePayload.Detail d, int x, int y, int w, int bottom) {
        BusinessType type = BusinessType.byOrdinal(d.type());
        BusinessRole role = BusinessRole.byOrdinal(d.role());
        Money.Style style = Money.localStyle();
        graphics.drawString(font, font.plainSubstrByWidth(d.label().getString(), w), x, y, COLOR_GOLD, false);
        y += 11;
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_TYPE_ROLE, type.component(), role.component(), d.ownerName()),
                x, y, COLOR_LABEL, false);
        y += 11;
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_BALANCE, Money.format(d.balance(), style)), x, y,
                d.balance() < 0 ? COLOR_ERROR : COLOR_GOOD, false);
        y += 11;
        graphics.drawString(font, Component.translatable(d.open() ? LCLang.BUSINESS_STATUS_OPEN : LCLang.BUSINESS_STATUS_CLOSED),
                x, y, d.open() ? COLOR_GOOD : COLOR_ERROR, false);
        y += 11;
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_TODAY, Money.format(d.todayRevenue(), style), d.todaySales()),
                x, y, COLOR_TEXT, false);
        y += 11;
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_STAFF_COST, d.staff().size(), Money.format(d.staffWages(), style)),
                x, y, COLOR_TEXT, false);
        y += 11;
        int need = state.limits().workMinutes();
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_PRESENCE, d.myMinutes(), need), x, y,
                d.myMinutes() >= need ? COLOR_GOOD : COLOR_LABEL, false);
        y += 11;
        if (!d.history().isEmpty()) {
            BusinessStatePayload.Report last = d.history().get(0);
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_LAST_DAY, Money.format(last.profit(), style), last.customers(),
                    BusinessEvent.byOrdinal(last.event()).component()), x, y, last.profit() >= 0 ? COLOR_GOOD : COLOR_ERROR, false);
            y += 11;
        }
        if (d.negativeDays() > 0) {
            y = wrap(graphics, Component.translatable(LCLang.BUSINESS_NEGATIVE_WARNING, d.negativeDays(), state.limits().bankruptcyDays()),
                    x, y, w, COLOR_ERROR, bottom);
        }
        if (role == BusinessRole.OWNER) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_PAYOUT, d.payoutPercent()), x, top + PANEL_BOTTOM - 39,
                    COLOR_LABEL, false);
        } else if (role == BusinessRole.EMPLOYEE) {
            d.people().stream().filter(p -> p.role() == BusinessRole.EMPLOYEE.ordinal()
                            && minecraft != null && minecraft.player != null && p.name().equals(minecraft.player.getGameProfile().getName()))
                    .findFirst().ifPresent(me -> graphics.drawString(font, Component.translatable(LCLang.BUSINESS_MY_WAGE,
                            Money.format(me.wage(), style), me.daysWorked()), x, top + PANEL_BOTTOM - 39, COLOR_LABEL, false));
        }
        if (role == BusinessRole.OWNER || role == BusinessRole.CO_OWNER) {
            wrap(graphics, Component.translatable(LCLang.BUSINESS_HINT_COUNTER), x, top + PANEL_BOTTOM - 66, w, COLOR_MUTED, top + PANEL_BOTTOM - 45);
        }
    }

    private static String stars(int skill) {
        return "★".repeat(Mth.clamp(skill, 0, 5)) + "☆".repeat(Mth.clamp(5 - skill, 0, 5));
    }

    private void renderStaff(GuiGraphics graphics, BusinessStatePayload.Detail d, int x, int y, int w) {
        Money.Style style = Money.localStyle();
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_STAFF_HEADER, d.staff().size(), state.limits().maxStaff()),
                x, y, COLOR_GOLD, false);
        int rowY = top + CONTENT_TOP + 12;
        if (d.staff().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_NO_STAFF), x, rowY, COLOR_ERROR, false);
        }
        for (BusinessStatePayload.Staff member : d.staff()) {
            staffRow(graphics, member, x, rowY, w, style, true);
            rowY += ROW;
        }
        int cy = candidatesTop(d);
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_CANDIDATES), x, cy - 13, COLOR_GOLD, false);
        if (d.candidates().isEmpty()) {
            graphics.drawString(font, Component.translatable(BusinessRole.byOrdinal(d.role()).manages() ? LCLang.BUSINESS_NO_CANDIDATES
                    : LCLang.BUSINESS_MANAGERS_ONLY), x, cy, COLOR_MUTED, false);
        }
        for (BusinessStatePayload.Staff member : d.candidates()) {
            staffRow(graphics, member, x, cy, w, style, false);
            cy += ROW;
        }
        wrap(graphics, Component.translatable(LCLang.BUSINESS_STAFF_HINT), x, top + PANEL_BOTTOM - 22, w, COLOR_MUTED, top + PANEL_BOTTOM);
    }

    private void staffRow(GuiGraphics graphics, BusinessStatePayload.Staff member, int x, int y, int w, Money.Style style, boolean hired) {
        graphics.drawString(font, font.plainSubstrByWidth(member.name(), 96), x, y, COLOR_TEXT, false);
        graphics.drawString(font, stars(member.skill()), x + 100, y, COLOR_GOLD, false);
        String wage = Component.translatable(LCLang.BUSINESS_PER_DAY, Money.format(member.wage(), style)).getString();
        graphics.drawString(font, font.plainSubstrByWidth(wage, 62), x + 145, y, COLOR_LABEL, false);
        if (hired) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_DAYS, member.days()), x + 210, y, COLOR_MUTED, false);
        }
    }

    private void renderGoods(GuiGraphics graphics, BusinessStatePayload.Detail d, int x, int y, int w, int mouseX, int mouseY) {
        Money.Style style = Money.localStyle();
        if (BusinessType.byOrdinal(d.type()) == BusinessType.OFFICE) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_OFFICE_FEE), x, y, COLOR_GOLD, false);
            long fee = Math.round(d.officeFee() * d.officePrice() / 100.0D);
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_OFFICE_FEE_VALUE, Money.format(fee, style), d.officePrice()),
                    x, top + CONTENT_TOP + 37, COLOR_TEXT, false);
            wrap(graphics, Component.translatable(LCLang.BUSINESS_PRICE_HINT), x, top + CONTENT_TOP + 60, w, COLOR_MUTED, top + PANEL_BOTTOM);
            return;
        }
        if (d.offers().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_NO_GOODS), x, y + 20, COLOR_MUTED, false);
            return;
        }
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_GOODS_HEADER, state.limits().wholesalePercent()),
                x, top + CONTENT_TOP + 18, COLOR_LABEL, false);
        int rows = visibleOffers();
        net.minecraft.world.item.ItemStack hoveredItem = net.minecraft.world.item.ItemStack.EMPTY;
        for (int row = 0; row < rows && offerScroll + row < d.offers().size(); row++) {
            BusinessStatePayload.Offer offer = d.offers().get(offerScroll + row);
            int rowY = top + CONTENT_TOP + 30 + row * OFFER_ROW;
            graphics.renderItem(offer.item(), x, rowY);
            graphics.renderItemDecorations(font, offer.item(), x, rowY);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= rowY && mouseY < rowY + 16) {
                hoveredItem = offer.item();
            }
            graphics.drawString(font, font.plainSubstrByWidth(offer.item().getHoverName().getString(), 92), x + 20, rowY + 1, COLOR_TEXT, false);
            graphics.drawString(font, offer.stock() + "/" + offer.maxStock(), x + 20, rowY + 10,
                    offer.stock() > 0 ? COLOR_LABEL : COLOR_ERROR, false);
            if (offer.sold()) {
                long price = Math.max(1L, Math.round(offer.basePrice() * offer.price() / 100.0D));
                String text = Money.format(price, style);
                graphics.drawString(font, text, x + w - 112 - font.width(text), rowY + 1, COLOR_GOOD, false);
                String percent = offer.price() + "%";
                graphics.drawString(font, percent, x + w - 104 + 30 - font.width(percent) / 2, rowY + 5,
                        offer.price() > 100 ? COLOR_GOLD : offer.price() < 100 ? COLOR_INVITE : COLOR_TEXT, false);
            } else {
                graphics.drawString(font, Component.translatable(LCLang.BUSINESS_BOUGHT_ONLY), x + w - 150, rowY + 5, COLOR_MUTED, false);
            }
        }
        if (d.offers().size() > rows) {
            String more = (offerScroll + 1) + "-" + Math.min(d.offers().size(), offerScroll + rows) + " / " + d.offers().size();
            graphics.drawString(font, more, x + w - font.width(more), top + CONTENT_TOP + 18, COLOR_MUTED, false);
        }
        if (!hoveredItem.isEmpty()) {
            graphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
        }
    }

    private void renderFinances(GuiGraphics graphics, BusinessStatePayload.Detail d, int x, int y, int w, int mouseX, int mouseY) {
        Money.Style style = Money.localStyle();
        BusinessStatePayload.Limits limits = state.limits();
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_FINANCE_INFO, limits.taxPercent(),
                Money.format(limits.licenseFee(), style)), x, y, COLOR_MUTED, false);
        int[] columns = {0, 30, 95, 160, 225};
        String[] headers = {LCLang.BUSINESS_COL_DAY, LCLang.BUSINESS_COL_INCOME, LCLang.BUSINESS_COL_EXPENSES, LCLang.BUSINESS_COL_PROFIT,
                LCLang.BUSINESS_COL_EVENT};
        int hy = y + 13;
        for (int i = 0; i < headers.length; i++) {
            graphics.drawString(font, Component.translatable(headers[i]), x + columns[i], hy, COLOR_GOLD, false);
        }
        if (d.history().isEmpty()) {
            wrap(graphics, Component.translatable(LCLang.BUSINESS_NO_HISTORY), x, hy + 14, w, COLOR_MUTED, top + PANEL_BOTTOM);
            return;
        }
        List<Component> tooltip = null;
        int rowY = hy + 13;
        for (BusinessStatePayload.Report report : d.history()) {
            if (rowY + 9 > top + PANEL_BOTTOM - 2) {
                break;
            }
            BusinessEvent event = BusinessEvent.byOrdinal(report.event());
            graphics.drawString(font, String.valueOf(report.day() + 1), x + columns[0], rowY, COLOR_TEXT, false);
            graphics.drawString(font, Money.format(report.income(), style), x + columns[1], rowY, COLOR_GOOD, false);
            graphics.drawString(font, Money.format(report.expenses(), style), x + columns[2], rowY, COLOR_ERROR, false);
            graphics.drawString(font, Money.formatSigned(report.profit(), style), x + columns[3], rowY,
                    report.profit() >= 0 ? COLOR_GOOD : COLOR_ERROR, false);
            if (event != BusinessEvent.NONE) {
                graphics.drawString(font, font.plainSubstrByWidth(event.component().getString(), w - columns[4]), x + columns[4], rowY,
                        event.bad() ? COLOR_ERROR : COLOR_INVITE, false);
            }
            if (mouseX >= x && mouseX < x + w && mouseY >= rowY - 1 && mouseY < rowY + 10) {
                tooltip = new ArrayList<>();
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_DAY, report.day() + 1));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_REVENUE, Money.format(report.revenue(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_OTHER, Money.format(report.otherIncome(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_WAGES, Money.format(report.wages(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_STOCK, Money.format(report.stockCost(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_TAXES, Money.format(report.taxes(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_LOSSES, Money.format(report.losses(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_PAYOUTS, Money.format(report.payouts(), style)));
                tooltip.add(Component.translatable(LCLang.BUSINESS_REPORT_CUSTOMERS, report.customers(), report.sales(), report.missed()));
            }
            rowY += 11;
        }
        if (tooltip != null) {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    private void renderPartners(GuiGraphics graphics, BusinessStatePayload.Detail d, int x, int y, int w, int bottom) {
        Money.Style style = Money.localStyle();
        graphics.drawString(font, Component.translatable(LCLang.BUSINESS_PARTNERS_HEADER, d.ownerName(), d.people().size(),
                state.limits().maxPartners()), x, y, COLOR_GOLD, false);
        int rowY = top + CONTENT_TOP + 12;
        if (d.people().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.BUSINESS_NO_PARTNERS), x, rowY, COLOR_MUTED, false);
        }
        for (BusinessStatePayload.Person person : d.people()) {
            BusinessRole role = BusinessRole.byOrdinal(person.role());
            boolean invited = person.minutesToday() < 0;
            graphics.drawString(font, (person.online() ? "● " : "○ ") + font.plainSubstrByWidth(person.name(), 80), x, rowY,
                    person.online() ? COLOR_GOOD : COLOR_MUTED, false);
            Component info = invited
                    ? Component.translatable(LCLang.BUSINESS_PERSON_INVITED, role.component())
                    : role == BusinessRole.EMPLOYEE
                    ? Component.translatable(LCLang.BUSINESS_PERSON_EMPLOYEE, Money.format(person.wage(), style), person.minutesToday())
                    : Component.translatable(LCLang.BUSINESS_PERSON_CO_OWNER, person.minutesToday());
            graphics.drawString(font, font.plainSubstrByWidth(info.getString(), w - 140), x + 88, rowY, invited ? COLOR_INVITE : COLOR_LABEL, false);
            rowY += ROW;
        }
        int hintY = top + PANEL_BOTTOM - 22 - 36;
        Component hint = BusinessRole.byOrdinal(d.role()) != BusinessRole.OWNER ? Component.translatable(LCLang.BUSINESS_OWNER_ONLY)
                : d.invitable().isEmpty() ? Component.translatable(LCLang.BUSINESS_NOBODY_TO_INVITE)
                : Component.translatable(LCLang.BUSINESS_INVITE_HINT, state.limits().workMinutes());
        wrap(graphics, hint, x, Math.max(rowY + 4, hintY), w, COLOR_MUTED, top + PANEL_BOTTOM - 24);
    }

    private int wrap(GuiGraphics graphics, Component text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : font.split(text, width)) {
            if (y + 9 > bottom) {
                break;
            }
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
