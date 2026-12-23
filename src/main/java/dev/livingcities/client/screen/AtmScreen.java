package dev.livingcities.client.screen;

import dev.livingcities.client.ClientBankCache;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.Transaction;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.economy.atm.AtmMenu;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.BankActionPayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.shop.ShopDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import dev.livingcities.registry.LCSounds;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * ATM screen. Account data comes from {@link ClientBankCache}; every operation is sent to the server as a
 * {@link BankActionPayload} and the result arrives as feedback in the status line.
 */
public class AtmScreen extends AbstractContainerScreen<AtmMenu> implements FeedbackReceiver {
    private static final int COLOR_FRAME = 0xFF3C4A5C;
    private static final int COLOR_BODY = 0xFF1E2733;
    private static final int COLOR_DISPLAY = 0xFF0B1D16;
    private static final int COLOR_TITLE = 0xFFE3E8EF;
    private static final int COLOR_TEXT = 0xFF7CFFB2;
    private static final int COLOR_LABEL = 0xFF9FB3C8;
    private static final int COLOR_POSITIVE = 0xFF6EE7A0;
    private static final int COLOR_NEGATIVE = 0xFFFF8A80;
    private static final int COLOR_SUCCESS = 0xFF8CF0A6;
    private static final int COLOR_ERROR = 0xFFFF7070;

    private static final int CONTENT_TOP = 86;
    private static final int HISTORY_ROW_HEIGHT = 11;
    private static final int HISTORY_ROWS = 8;

    private enum Tab {
        CASH(LCLang.ATM_TAB_CASH),
        TRANSFER(LCLang.ATM_TAB_TRANSFER),
        SAVINGS(LCLang.ATM_TAB_SAVINGS),
        LOAN(LCLang.ATM_TAB_LOAN),
        HISTORY(LCLang.ATM_TAB_HISTORY);

        private final String key;

        Tab(String key) {
            this.key = key;
        }
    }

    /** Remembered between openings during this game session. */
    private static Tab lastTab = Tab.CASH;

    private Tab tab = lastTab;
    private String amountText = "";
    private String recipientText = "";
    @Nullable
    private EditBox amountBox;
    @Nullable
    private EditBox recipientBox;
    private int historyScroll;
    @Nullable
    private Component status;
    private boolean statusSuccess;

    public AtmScreen(AtmMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 232;
        this.imageHeight = 198;
    }

    private static final class TerminalKey extends Button {
        private TerminalKey(Button.Builder builder) {
            super(builder);
        }

        @Override
        public void playDownSound(SoundManager manager) {
            manager.play(SimpleSoundInstance.forUI(LCSounds.ATM_KEY.get(), 1.0F, .34F));
        }
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = 8;
        titleLabelY = 6;
        amountBox = null;
        recipientBox = null;

        int tabWidth = 42;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab target = tabs[i];
            Button button = addRenderableWidget(Button.builder(Component.translatable(target.key), b -> selectTab(target))
                    .bounds(leftPos + 7 + i * (tabWidth + 2), topPos + 66, tabWidth, 16).build(TerminalKey::new));
            button.active = target != tab;
        }

        int x = leftPos + 12;
        int y = topPos + CONTENT_TOP + 6;
        int fullWidth = imageWidth - 24;
        int halfWidth = (fullWidth - 4) / 2;
        switch (tab) {
            case CASH -> {
                amountBox = addAmountBox(x, y, fullWidth);
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_DEPOSIT), b -> sendAmount(BankActionPayload.Action.DEPOSIT))
                        .bounds(x, y + 24, halfWidth, 20).build(TerminalKey::new));
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_WITHDRAW), b -> sendAmount(BankActionPayload.Action.WITHDRAW))
                        .bounds(x + halfWidth + 4, y + 24, halfWidth, 20).build(TerminalKey::new));
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_DEPOSIT_ALL), b -> depositAll())
                        .bounds(x, y + 48, fullWidth, 20).build(TerminalKey::new));
            }
            case TRANSFER -> {
                recipientBox = new EditBox(font, x, y, fullWidth, 18, Component.translatable(LCLang.ATM_RECIPIENT));
                recipientBox.setMaxLength(16);
                recipientBox.setHint(Component.translatable(LCLang.ATM_RECIPIENT));
                recipientBox.setValue(recipientText);
                recipientBox.setResponder(value -> recipientText = value);
                addRenderableWidget(recipientBox);
                amountBox = addAmountBox(x, y + 22, fullWidth);
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_SEND), b -> sendAmount(BankActionPayload.Action.TRANSFER))
                        .bounds(x, y + 46, fullWidth, 20).build(TerminalKey::new));
            }
            case SAVINGS -> {
                amountBox = addAmountBox(x, y, fullWidth);
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_TO_SAVINGS), b -> sendAmount(BankActionPayload.Action.TO_SAVINGS))
                        .bounds(x, y + 24, halfWidth, 20).build(TerminalKey::new));
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_TO_CHECKING), b -> sendAmount(BankActionPayload.Action.FROM_SAVINGS))
                        .bounds(x + halfWidth + 4, y + 24, halfWidth, 20).build(TerminalKey::new));
            }
            case LOAN -> {
                amountBox = addAmountBox(x, y, fullWidth);
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_TAKE_LOAN), b -> sendAmount(BankActionPayload.Action.TAKE_LOAN))
                        .bounds(x, y + 24, halfWidth, 20).build(TerminalKey::new));
                addRenderableWidget(Button.builder(Component.translatable(LCLang.ATM_REPAY), b -> sendAmount(BankActionPayload.Action.REPAY_LOAN))
                        .bounds(x + halfWidth + 4, y + 24, halfWidth, 20).build(TerminalKey::new));
            }
            case HISTORY -> {
                // Drawn in renderLabels; scrolled with the mouse wheel.
            }
        }
        EditBox initialFocus = recipientBox != null ? recipientBox : amountBox;
        if (initialFocus != null) {
            setInitialFocus(initialFocus);
        }
    }

    private EditBox addAmountBox(int x, int y, int width) {
        EditBox box = new EditBox(font, x, y, width, 18, Component.translatable(LCLang.ATM_AMOUNT));
        box.setMaxLength(20);
        box.setHint(Component.translatable(LCLang.ATM_AMOUNT));
        box.setFilter(value -> value.chars().allMatch(c -> Character.isDigit(c) || c == '.' || c == ',' || c == ' '));
        box.setValue(amountText);
        box.setResponder(value -> amountText = value);
        return addRenderableWidget(box);
    }

    private void selectTab(Tab target) {
        tab = target;
        lastTab = target;
        historyScroll = 0;
        rebuildWidgets();
    }

    private void sendAmount(BankActionPayload.Action action) {
        OptionalLong amount = Money.parse(amountText);
        if (amount.isEmpty() || amount.getAsLong() <= 0) {
            showFeedback(Component.translatable(LCLang.BANK_INVALID_AMOUNT), false);
            return;
        }
        String recipient = action == BankActionPayload.Action.TRANSFER ? recipientText.trim() : "";
        LCNetwork.sendToServer(new BankActionPayload(menu.containerId, action, amount.getAsLong(), recipient));
    }

    private void depositAll() {
        long cash = ClientBankCache.get().map(BankSyncPayload::cash).orElse(0L);
        if (cash <= 0) {
            showFeedback(Component.translatable(LCLang.BANK_INSUFFICIENT_CASH), false);
            return;
        }
        LCNetwork.sendToServer(new BankActionPayload(menu.containerId, BankActionPayload.Action.DEPOSIT, cash, ""));
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        status = message;
        statusSuccess = success;
        if (success && amountBox != null) {
            amountBox.setValue("");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (getFocused() instanceof EditBox box && box.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submitDefault();
                return true;
            }
            // Keep typed letters (such as the inventory key) from closing the screen.
            box.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void submitDefault() {
        switch (tab) {
            case CASH -> sendAmount(BankActionPayload.Action.WITHDRAW);
            case TRANSFER -> sendAmount(BankActionPayload.Action.TRANSFER);
            case SAVINGS -> sendAmount(BankActionPayload.Action.TO_SAVINGS);
            case LOAN -> sendAmount(BankActionPayload.Action.REPAY_LOAN);
            case HISTORY -> {
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == Tab.HISTORY) {
            int size = ClientBankCache.get().map(snapshot -> snapshot.history().size()).orElse(0);
            int maxScroll = Math.max(0, size - HISTORY_ROWS);
            historyScroll = Mth.clamp(historyScroll - (int) Math.signum(scrollY), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x0 = leftPos;
        int y0 = topPos;
        int x1 = leftPos + imageWidth;
        int y1 = topPos + imageHeight;
        graphics.fill(x0, y0, x1, y1, COLOR_FRAME);
        graphics.fill(x0 + 2, y0 + 2, x1 - 2, y1 - 2, COLOR_BODY);
        // Balance display
        graphics.fill(x0 + 7, y0 + 17, x1 - 7, y0 + 62, COLOR_DISPLAY);
        // Content area
        graphics.fill(x0 + 7, y0 + CONTENT_TOP, x1 - 7, y0 + 178, 0xFF17202B);
        // Status line
        graphics.fill(x0 + 7, y0 + 181, x1 - 7, y0 + 193, COLOR_DISPLAY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, COLOR_TITLE, false);
        Optional<BankSyncPayload> data = ClientBankCache.get();
        Money.Style style = Money.localStyle();
        if (data.isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.ATM_LOADING), 12, 22, COLOR_TEXT, false);
        } else {
            BankSyncPayload bank = data.get();
            balanceLine(graphics, 0, LCLang.ATM_CHECKING, Money.format(bank.checking(), style), COLOR_TEXT);
            balanceLine(graphics, 1, LCLang.ATM_SAVINGS, Money.format(bank.savings(), style), COLOR_TEXT);
            balanceLine(graphics, 2, LCLang.ATM_LOAN, Money.format(bank.loanDebt(), style),
                    bank.loanDebt() > 0 ? COLOR_NEGATIVE : COLOR_TEXT);
            balanceLine(graphics, 3, LCLang.ATM_CASH, Money.format(bank.cash(), style), COLOR_TEXT);
            renderTabInfo(graphics, bank, style);
        }
        if (status != null) {
            String line = font.plainSubstrByWidth(status.getString(), imageWidth - 20);
            graphics.drawString(font, line, 10, 183, statusSuccess ? COLOR_SUCCESS : COLOR_ERROR, false);
        }
    }

    private void balanceLine(GuiGraphics graphics, int row, String labelKey, String value, int valueColor) {
        int y = 21 + row * 10;
        graphics.drawString(font, Component.translatable(labelKey), 12, y, COLOR_LABEL, false);
        graphics.drawString(font, value, imageWidth - 12 - font.width(value), y, valueColor, false);
    }

    private void renderTabInfo(GuiGraphics graphics, BankSyncPayload bank, Money.Style style) {
        int infoY = CONTENT_TOP + 78;
        switch (tab) {
            case CASH -> drawInfo(graphics, Component.translatable(LCLang.ATM_WITHDRAW_INFO,
                    Money.format(bank.maxWithdrawal(), style)), infoY);
            case TRANSFER -> drawInfo(graphics, Component.translatable(LCLang.ATM_TRANSFER_INFO), infoY);
            case SAVINGS -> drawInfo(graphics, Component.translatable(LCLang.ATM_SAVINGS_INFO,
                    Money.formatPercent(bank.savingsRatePercent(), style)), CONTENT_TOP + 56);
            case LOAN -> drawInfo(graphics, Component.translatable(LCLang.ATM_LOAN_INFO,
                    Money.format(bank.maxLoan(), style), Money.formatPercent(bank.loanRatePercent(), style)), CONTENT_TOP + 56);
            case HISTORY -> renderHistory(graphics, bank.history(), style);
        }
    }

    private void drawInfo(GuiGraphics graphics, Component text, int y) {
        graphics.drawWordWrap(font, text, 12, y, imageWidth - 24, COLOR_LABEL);
    }

    private void renderHistory(GuiGraphics graphics, List<Transaction> history, Money.Style style) {
        if (history.isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.ATM_HISTORY_EMPTY), 12, CONTENT_TOP + 6, COLOR_LABEL, false);
            return;
        }
        int maxScroll = Math.max(0, history.size() - HISTORY_ROWS);
        historyScroll = Mth.clamp(historyScroll, 0, maxScroll);
        for (int row = 0; row < HISTORY_ROWS; row++) {
            int index = historyScroll + row;
            if (index >= history.size()) {
                break;
            }
            Transaction transaction = history.get(index);
            int y = CONTENT_TOP + 4 + row * HISTORY_ROW_HEIGHT;
            String amount = Money.formatSigned(transaction.amount(), style);
            int amountColor = transaction.amount() >= 0 ? COLOR_POSITIVE : COLOR_NEGATIVE;
            String day = Component.translatable(LCLang.ATM_HISTORY_DAY, transaction.day()).getString();
            int dayWidth = font.width(day) + 6;
            int textWidth = imageWidth - 24 - dayWidth - font.width(amount) - 6;
            String description = font.plainSubstrByWidth(describe(transaction).getString(), Math.max(10, textWidth));
            graphics.drawString(font, day, 12, y, 0xFF6B7F94, false);
            graphics.drawString(font, description, 12 + dayWidth, y, COLOR_TITLE, false);
            graphics.drawString(font, amount, imageWidth - 12 - font.width(amount), y, amountColor, false);
        }
        if (maxScroll > 0) {
            int trackTop = CONTENT_TOP + 3;
            int trackHeight = HISTORY_ROWS * HISTORY_ROW_HEIGHT;
            int thumbHeight = Math.max(8, trackHeight * HISTORY_ROWS / history.size());
            int thumbTop = trackTop + (trackHeight - thumbHeight) * historyScroll / maxScroll;
            graphics.fill(imageWidth - 10, trackTop, imageWidth - 8, trackTop + trackHeight, 0xFF2A3644);
            graphics.fill(imageWidth - 10, thumbTop, imageWidth - 8, thumbTop + thumbHeight, COLOR_LABEL);
        }
    }

    /** The history line of a transaction (also used by the phone's Bank app). */
    public static Component describe(Transaction transaction) {
        TransactionType type = transaction.type();
        return switch (type) {
            case TRANSFER_IN, TRANSFER_OUT, ONLINE_ORDER, TAXI -> Component.translatable(type.translationKey(), transaction.detail());
            case SHOP_PURCHASE, SHOP_SALE -> Component.translatable(type.translationKey(), shopName(transaction.detail()));
            case WAGE -> Component.translatable(type.translationKey(), jobName(transaction.detail()));
            case PROPERTY_PURCHASE, PROPERTY_SALE, RENT -> Component.translatable(type.translationKey(), propertyKind(transaction.detail()));
            case FURNITURE -> Component.translatable(type.translationKey(), furnitureName(transaction.detail()));
            default -> Component.translatable(type.translationKey());
        };
    }

    private static Component furnitureName(String detail) {
        return dev.livingcities.furniture.FurnitureCatalog.byId(detail)
                .<Component>map(entry -> entry.getBlock().getName()).orElse(Component.literal(detail));
    }

    private static Component propertyKind(String detail) {
        for (dev.livingcities.property.PropertyKind kind : dev.livingcities.property.PropertyKind.values()) {
            if (kind.name().equalsIgnoreCase(detail)) {
                return Component.translatable(kind.translationKey());
            }
        }
        return Component.literal(detail);
    }

    private static Component jobName(String detail) {
        ResourceLocation id = ResourceLocation.tryParse(detail);
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (id != null && minecraft.level != null) {
            Optional<dev.livingcities.job.JobDefinition> definition = minecraft.level.registryAccess()
                    .registry(LCDatapackRegistries.JOB).map(registry -> registry.get(id));
            if (definition.isPresent()) {
                return definition.get().name();
            }
        }
        return Component.literal(detail);
    }

    private static Component shopName(String detail) {
        ResourceLocation id = ResourceLocation.tryParse(detail);
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (id != null && minecraft.level != null) {
            Optional<ShopDefinition> definition = minecraft.level.registryAccess().registry(LCDatapackRegistries.SHOP)
                    .map(registry -> registry.get(id));
            if (definition.isPresent()) {
                return definition.get().name();
            }
        }
        return Component.literal(detail);
    }
}
