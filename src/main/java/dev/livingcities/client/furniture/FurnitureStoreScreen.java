package dev.livingcities.client.furniture;

import dev.livingcities.client.ClientBankCache;
import dev.livingcities.client.screen.FeedbackReceiver;
import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureCategory;
import dev.livingcities.furniture.FurnitureType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FurnitureActionPayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.FurnitureStorePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The furniture store catalog: every piece by category with its price; buy with cash or card and take the pieces
 * along or have them delivered to one of your homes (they arrive in the home's furniture storage).
 */
public class FurnitureStoreScreen extends Screen implements FeedbackReceiver {
    private static final int WIDTH = 396;
    private static final int HEIGHT = 236;
    private static final int COLUMNS = 8;
    private static final int ROWS = 9;
    private static final int PANEL_WIDTH = 132;
    private static final int BUTTON_HEIGHT = 18;

    private FurnitureStorePayload data;
    private final FurnitureGrid grid = new FurnitureGrid(COLUMNS, ROWS);
    @Nullable
    private FurnitureCatalog.Entry selected;
    private int quantity = 1;
    /** -1 = take along, otherwise index into the homes. */
    private int destination;
    private boolean card = true;
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;

    public FurnitureStoreScreen(FurnitureStorePayload data) {
        super(Component.translatable(LCLang.FURNITURE_STORE_TITLE));
        this.data = data;
        this.destination = data.homes().isEmpty() ? -1 : 0;
    }

    public void update(FurnitureStorePayload payload) {
        this.data = payload;
        destination = Mth.clamp(destination, -1, payload.homes().size() - 1);
        rebuildWidgets();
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

    private int gridX() {
        return left + 8 + FurnitureGrid.CATEGORY_WIDTH + 8;
    }

    private int gridY() {
        return top + 24;
    }

    private int panelX() {
        return left + WIDTH - 8 - PANEL_WIDTH;
    }

    private long unitPrice(FurnitureType type) {
        return Math.round(type.price() * data.priceMultiplier());
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        grid.rebuild(entry -> true, false);
        if (selected == null && !grid.cells().isEmpty()) {
            selected = grid.cells().get(0).entry();
        }
        int x = panelX();
        int y = top + 104;
        addRenderableWidget(Button.builder(Component.literal("-"), b -> changeQuantity(hasShiftDown() ? -10 : -1))
                .bounds(x, y, 20, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeQuantity(hasShiftDown() ? 10 : 1))
                .bounds(x + PANEL_WIDTH - 20, y, 20, BUTTON_HEIGHT).build());
        Component where = destination < 0 ? Component.translatable(LCLang.FURNITURE_STORE_CARRY)
                : data.homes().get(destination).label();
        addRenderableWidget(Button.builder(where, b -> {
            destination = destination + 1 >= data.homes().size() ? -1 : destination + 1;
            rebuildWidgets();
        }).bounds(x, y + 34, PANEL_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable(card ? LCLang.FURNITURE_STORE_PAY_CARD : LCLang.FURNITURE_STORE_PAY_CASH),
                b -> {
                    card = !card;
                    rebuildWidgets();
                }).bounds(x, y + 56, PANEL_WIDTH, BUTTON_HEIGHT).build());
        Button buy = Button.builder(Component.translatable(LCLang.FURNITURE_STORE_BUY), b -> buy())
                .bounds(x, y + 78, PANEL_WIDTH, BUTTON_HEIGHT).build();
        buy.active = selected != null;
        addRenderableWidget(buy);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 52, top + HEIGHT - 24, 52, BUTTON_HEIGHT).build());
    }

    private void changeQuantity(int delta) {
        quantity = Mth.clamp(quantity + delta, 1, 64);
    }

    private void buy() {
        if (selected == null) {
            return;
        }
        String home = destination < 0 ? "" : data.homes().get(destination).id();
        int arg = quantity | (card ? FurnitureActionPayload.PAY_BY_CARD : 0);
        LCNetwork.sendToServer(new FurnitureActionPayload(FurnitureActionPayload.Action.BUY, BlockPos.ZERO, arg, selected.id(), home));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        FurnitureCategory category = grid.categoryAt(left + 8, gridY(), mouseX, mouseY);
        if (category != null) {
            grid.category = category;
            grid.scroll = 0;
            selected = null;
            rebuildWidgets();
            return true;
        }
        FurnitureGrid.Cell cell = grid.cellAt(gridX(), gridY(), mouseX, mouseY);
        if (cell != null && cell.entry() != null) {
            selected = cell.entry();
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        grid.scroll(scrollY);
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, FurnitureGrid.COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, FurnitureGrid.COLOR_BODY);
        graphics.fill(left + 8, gridY() - 2, left + 8 + FurnitureGrid.CATEGORY_WIDTH, gridY() + ROWS * FurnitureGrid.CELL + 2,
                FurnitureGrid.COLOR_PANEL);
        graphics.fill(panelX() - 4, gridY() - 2, left + WIDTH - 4, top + HEIGHT - 30, FurnitureGrid.COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Money.Style style = Money.localStyle();
        graphics.drawString(font, title, left + 8, top + 8, FurnitureGrid.COLOR_TITLE, false);
        String cardBalance = ClientBankCache.get().map(BankSyncPayload::checking).map(value -> Money.format(value, style)).orElse("…");
        long cash = minecraft != null && minecraft.player != null ? CashHelper.countCash(minecraft.player) : 0L;
        Component balance = Component.translatable(LCLang.FURNITURE_STORE_BALANCE, cardBalance, Money.format(cash, style));
        graphics.drawString(font, balance, left + WIDTH - 8 - font.width(balance), top + 8, FurnitureGrid.COLOR_LABEL, false);
        grid.renderCategories(graphics, font, left + 8, gridY(), mouseX, mouseY);
        FurnitureGrid.Cell current = selected == null ? null : new FurnitureGrid.Cell(selected, null);
        grid.renderGrid(graphics, font, gridX(), gridY(), mouseX, mouseY, current, new FurnitureGrid.CellStyle() {
            @Override
            public boolean dimmed(FurnitureGrid.Cell cell) {
                return false;
            }

            @Override
            public String badge(FurnitureGrid.Cell cell) {
                return "";
            }
        });
        int x = panelX();
        if (selected != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(x + PANEL_WIDTH / 2.0F - 16, gridY() + 2, 0);
            graphics.pose().scale(2.0F, 2.0F, 1.0F);
            graphics.renderItem(new net.minecraft.world.item.ItemStack(selected.getItem()), 0, 0);
            graphics.pose().popPose();
            int y = gridY() + 38;
            graphics.drawWordWrap(font, selected.getBlock().getName(), x, y, PANEL_WIDTH, FurnitureGrid.COLOR_TEXT);
            long price = unitPrice(selected.type());
            graphics.drawString(font, Component.translatable(LCLang.FURNITURE_STORE_PRICE, Money.format(price, style)),
                    x, y + 22, FurnitureGrid.COLOR_GOLD, false);
            Component amount = Component.translatable(LCLang.FURNITURE_STORE_QUANTITY, quantity);
            graphics.drawString(font, amount, x + PANEL_WIDTH / 2 - font.width(amount) / 2, top + 109, FurnitureGrid.COLOR_TEXT, false);
            Component total = Component.translatable(LCLang.FURNITURE_STORE_TOTAL, Money.format(price * quantity, style));
            graphics.drawString(font, total, x, top + 127, FurnitureGrid.COLOR_LABEL, false);
        }
        int bottom = top + HEIGHT - 20;
        if (!feedback.getString().isEmpty()) {
            graphics.drawString(font, font.plainSubstrByWidth(feedback.getString(), WIDTH - 80), left + 8, bottom,
                    feedbackSuccess ? FurnitureGrid.COLOR_GOOD : FurnitureGrid.COLOR_ERROR, false);
        } else {
            Component hint = destination < 0 ? Component.translatable(LCLang.FURNITURE_STORE_HINT_CARRY)
                    : Component.translatable(LCLang.FURNITURE_STORE_HINT_DELIVERY, data.deliveryMinutes());
            graphics.drawString(font, hint, left + 8, bottom, FurnitureGrid.COLOR_MUTED, false);
        }
        FurnitureGrid.Cell cell = grid.cellAt(gridX(), gridY(), mouseX, mouseY);
        if (cell != null && cell.entry() != null) {
            List<Component> lines = List.of(cell.name(), Component.translatable(LCLang.FURNITURE_STORE_PRICE,
                    Money.format(unitPrice(cell.entry().type()), style)).withColor(FurnitureGrid.COLOR_GOLD));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }
}
