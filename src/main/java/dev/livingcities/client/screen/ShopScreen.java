package dev.livingcities.client.screen;

import dev.livingcities.client.ClientBankCache;
import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.furniture.Garment;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.ShopTradePayload;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopMenu;
import dev.livingcities.shop.ShopOffer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import dev.livingcities.registry.LCSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Shop screen. The assortment comes from the synced shop registry, stock and the restock timer from menu
 * data. Clicking a price sends a {@link ShopTradePayload}; the server validates everything.
 */
public class ShopScreen extends AbstractContainerScreen<ShopMenu> implements FeedbackReceiver {
    private static final int COLOR_FRAME = 0xFF6B4F35;
    private static final int COLOR_BODY = 0xFF2E261F;
    private static final int COLOR_PANEL = 0xFF1F1A15;
    private static final int COLOR_ROW_ALT = 0xFF27211B;
    private static final int COLOR_TITLE = 0xFFF2E6D0;
    private static final int COLOR_LABEL = 0xFFC2B49C;
    private static final int COLOR_MUTED = 0xFF7D705E;
    private static final int COLOR_BUY = 0xFF2F6B3A;
    private static final int COLOR_BUY_HOVER = 0xFF3F8A4C;
    private static final int COLOR_SELL = 0xFF7A5A22;
    private static final int COLOR_SELL_HOVER = 0xFF9A742E;
    private static final int COLOR_DISABLED = 0xFF3A332B;
    private static final int COLOR_SUCCESS = 0xFF8CF0A6;
    private static final int COLOR_ERROR = 0xFFFF7070;

    private static final int LIST_TOP = 42;
    private static final int ROW_HEIGHT = 20;
    private static final int VISIBLE_ROWS = 7;
    private static final int STOCK_X = 128;
    private static final int BUY_X = 146;
    private static final int SELL_X = 194;
    private static final int PRICE_WIDTH = 46;
    private static final int PRICE_HEIGHT = 16;
    private static final int STATUS_TICKS = 100;

    /** Remembered between openings during this game session. */
    private static boolean lastUseCard;

    private boolean useCard = lastUseCard;
    private int scroll;
    @Nullable
    private Button paymentButton;
    @Nullable
    private Component status;
    private boolean statusSuccess;
    private int statusTicks;

    public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 226;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = 8;
        titleLabelY = 6;
        paymentButton = addRenderableWidget(new Button(leftPos + 7, topPos + 200, 112, 18, paymentLabel(), button -> {
            useCard = !useCard;
            lastUseCard = useCard;
            button.setMessage(paymentLabel());
        }, label -> label.get()) {
            @Override
            public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {
                sounds.play(SimpleSoundInstance.forUI(LCSounds.REGISTER_KEY.get(), 1.0F, 0.3F));
            }
        });
    }

    private Component paymentLabel() {
        return Component.translatable(useCard ? LCLang.SHOP_PAY_CARD : LCLang.SHOP_PAY_CASH);
    }

    private Optional<ShopDefinition> definition() {
        if (minecraft == null || minecraft.level == null) {
            return Optional.empty();
        }
        return menu.definition(minecraft.level.registryAccess())
                .filter(definition -> definition.offers().size() == menu.offerCount());
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        status = message;
        statusSuccess = success;
        statusTicks = STATUS_TICKS;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (statusTicks > 0 && --statusTicks == 0) {
            status = null;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int rows = definition().map(definition -> definition.offers().size()).orElse(0);
        int maxScroll = Math.max(0, rows - VISIBLE_ROWS);
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Optional<ShopDefinition> definition = definition();
            if (definition.isPresent()) {
                List<ShopOffer> offers = definition.get().offers();
                for (int row = 0; row < VISIBLE_ROWS; row++) {
                    int index = scroll + row;
                    if (index >= offers.size()) {
                        break;
                    }
                    int y = topPos + LIST_TOP + row * ROW_HEIGHT + 2;
                    ShopOffer offer = offers.get(index);
                    if (inside(mouseX, mouseY, leftPos + BUY_X, y) && canBuy(offer, index)) {
                        trade(index, offer, true);
                        return true;
                    }
                    if (inside(mouseX, mouseY, leftPos + SELL_X, y) && canSell(offer, index)) {
                        trade(index, offer, false);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void trade(int index, ShopOffer offer, boolean buy) {
        int quantity = quantity(offer, index, buy);
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(LCSounds.REGISTER_KEY.get(), 1.0F, 0.3F));
        }
        LCNetwork.sendToServer(new ShopTradePayload(menu.containerId, index, buy, quantity, useCard));
    }

    /** One lot, or with Shift up to a full stack of items (limited by stock, storage and items held). */
    private int quantity(ShopOffer offer, int index, boolean buy) {
        if (!hasShiftDown()) {
            return 1;
        }
        ItemStack lot = offer.item();
        int stackLots = Math.max(1, lot.getMaxStackSize() / Math.max(1, lot.getCount()));
        int limit = buy ? menu.stock(index) : offer.maxStock() - menu.stock(index);
        if (!buy && minecraft != null && minecraft.player != null) {
            int held = 0;
            Inventory inventory = minecraft.player.getInventory();
            for (List<ItemStack> list : List.of(inventory.items, inventory.offhand)) {
                for (ItemStack stack : list) {
                    if (ItemStack.isSameItemSameComponents(stack, lot)) {
                        held += stack.getCount();
                    }
                }
            }
            limit = Math.min(limit, held / Math.max(1, lot.getCount()));
        }
        return Mth.clamp(Math.min(stackLots, limit), 1, 64);
    }

    private boolean canBuy(ShopOffer offer, int index) {
        return offer.isSold() && menu.stock(index) > 0;
    }

    private boolean canSell(ShopOffer offer, int index) {
        return offer.isBought() && menu.stock(index) < offer.maxStock();
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + PRICE_WIDTH && mouseY >= y && mouseY < y + PRICE_HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        definition().ifPresent(definition -> renderRows(graphics, definition, mouseX, mouseY));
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
        graphics.fill(x0 + 5, y0 + LIST_TOP - 2, x1 - 5, y0 + LIST_TOP + VISIBLE_ROWS * ROW_HEIGHT + 2, COLOR_PANEL);
        for (int row = 1; row < VISIBLE_ROWS; row += 2) {
            int y = y0 + LIST_TOP + row * ROW_HEIGHT;
            graphics.fill(x0 + 5, y, x1 - 5, y + ROW_HEIGHT, COLOR_ROW_ALT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, COLOR_TITLE, false);
        int discount = !menu.businessRun() && minecraft != null && minecraft.player != null
                ? Garment.styleDiscountPercent(minecraft.player) : 0;
        if (discount > 0) {
            String badge = "-" + discount + "%";
            int bw = font.width(badge) + 6;
            int bx = imageWidth - 8 - bw;
            graphics.fill(bx, titleLabelY - 2, bx + bw, titleLabelY + 10, 0xFF2E7D32);
            graphics.drawString(font, badge, bx + 3, titleLabelY, 0xFFFFFFFF, false);
        }
        Money.Style style = Money.localStyle();
        long cash = minecraft != null && minecraft.player != null ? CashHelper.countCash(minecraft.player) : 0L;
        String card = ClientBankCache.get().map(BankSyncPayload::checking).map(value -> Money.format(value, style)).orElse("…");
        graphics.drawString(font, Component.translatable(LCLang.SHOP_WALLET, Money.format(cash, style), card), 8, 18, COLOR_LABEL, false);

        graphics.drawString(font, Component.translatable(LCLang.SHOP_COL_ITEM), 8, 30, COLOR_MUTED, false);
        drawCentered(graphics, Component.translatable(LCLang.SHOP_COL_STOCK).getString(), STOCK_X, 30, COLOR_MUTED);
        drawCentered(graphics, Component.translatable(LCLang.SHOP_COL_BUY).getString(), BUY_X + PRICE_WIDTH / 2, 30, COLOR_MUTED);
        drawCentered(graphics, Component.translatable(LCLang.SHOP_COL_SELL).getString(), SELL_X + PRICE_WIDTH / 2, 30, COLOR_MUTED);

        if (definition().isEmpty()) {
            graphics.drawString(font, Component.translatable(LCLang.SHOP_DEFINITION_MISSING), 10, LIST_TOP + 6, COLOR_ERROR, false);
        }

        int seconds = menu.restockSeconds();
        Component restock = menu.businessRun()
                ? Component.translatable(LCLang.SHOP_RESTOCK_BUSINESS)
                : seconds <= 0
                ? Component.translatable(LCLang.SHOP_RESTOCK_NOW)
                : seconds >= 60
                ? Component.translatable(LCLang.SHOP_RESTOCK_IN, Component.translatable(LCLang.TIME_MINUTES, seconds / 60, seconds % 60))
                : Component.translatable(LCLang.SHOP_RESTOCK_IN, Component.translatable(LCLang.TIME_SECONDS, seconds));
        graphics.drawString(font, restock, imageWidth - 8 - font.width(restock), 205, COLOR_LABEL, false);

        if (status != null) {
            String line = font.plainSubstrByWidth(status.getString(), imageWidth - 16);
            graphics.drawString(font, line, 8, LIST_TOP + VISIBLE_ROWS * ROW_HEIGHT + 5, statusSuccess ? COLOR_SUCCESS : COLOR_ERROR, false);
        } else {
            graphics.drawString(font, Component.translatable(LCLang.SHOP_HINT), 8, LIST_TOP + VISIBLE_ROWS * ROW_HEIGHT + 5, COLOR_MUTED, false);
        }
    }

    private void renderRows(GuiGraphics graphics, ShopDefinition definition, int mouseX, int mouseY) {
        List<ShopOffer> offers = definition.offers();
        int maxScroll = Math.max(0, offers.size() - VISIBLE_ROWS);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        Money.Style style = Money.localStyle();
        Component hovered = null;
        ItemStack hoveredItem = ItemStack.EMPTY;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = scroll + row;
            if (index >= offers.size()) {
                break;
            }
            ShopOffer offer = offers.get(index);
            ItemStack lot = offer.item();
            int rowY = topPos + LIST_TOP + row * ROW_HEIGHT;
            int iconX = leftPos + 8;
            graphics.renderItem(lot, iconX, rowY + 2);
            graphics.renderItemDecorations(font, lot, iconX, rowY + 2);
            String name = font.plainSubstrByWidth(lot.getHoverName().getString(), STOCK_X - 16 - 28);
            graphics.drawString(font, name, leftPos + 28, rowY + 6, COLOR_TITLE, false);
            int stock = menu.stock(index);
            String stockText = stock + "/" + offer.maxStock();
            graphics.drawString(font, stockText, leftPos + STOCK_X - font.width(stockText) / 2, rowY + 6,
                    stock > 0 ? COLOR_LABEL : COLOR_ERROR, false);

            int buttonY = rowY + 2;
            boolean buyHover = inside(mouseX, mouseY, leftPos + BUY_X, buttonY);
            boolean sellHover = inside(mouseX, mouseY, leftPos + SELL_X, buttonY);
            drawPrice(graphics, leftPos + BUY_X, buttonY, offer.isSold() ? menu.buyPrice(offer, index) : -1L, canBuy(offer, index),
                    buyHover, COLOR_BUY, COLOR_BUY_HOVER, style);
            drawPrice(graphics, leftPos + SELL_X, buttonY, offer.isBought() ? offer.sellPrice() : -1L, canSell(offer, index),
                    sellHover, COLOR_SELL, COLOR_SELL_HOVER, style);

            if (buyHover && offer.isSold()) {
                int quantity = quantity(offer, index, true);
                long finalPrice = menu.buyPrice(offer, index) * quantity;
                long basePrice = offer.buyPrice() * quantity;
                hovered = Component.translatable(LCLang.SHOP_BUY_TOOLTIP, lot.getCount() * quantity, lot.getHoverName(),
                        Money.format(finalPrice, style));
                if (!menu.businessRun() && finalPrice < basePrice) {
                    hovered = hovered.copy().append(" ")
                            .append(Component.literal(Money.format(basePrice, style))
                                    .withStyle(ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH));
                }
            } else if (sellHover && offer.isBought()) {
                int quantity = quantity(offer, index, false);
                hovered = Component.translatable(LCLang.SHOP_SELL_TOOLTIP, lot.getCount() * quantity, lot.getHoverName(),
                        Money.format(offer.sellPrice() * quantity, style));
            } else if (mouseX >= iconX && mouseX < iconX + 16 && mouseY >= rowY + 2 && mouseY < rowY + 18) {
                hoveredItem = lot;
            }
        }
        if (maxScroll > 0) {
            int trackTop = topPos + LIST_TOP;
            int trackHeight = VISIBLE_ROWS * ROW_HEIGHT;
            int thumbHeight = Math.max(10, trackHeight * VISIBLE_ROWS / offers.size());
            int thumbTop = trackTop + (trackHeight - thumbHeight) * scroll / maxScroll;
            int x = leftPos + imageWidth - 8;
            graphics.fill(x, trackTop, x + 2, trackTop + trackHeight, COLOR_DISABLED);
            graphics.fill(x, thumbTop, x + 2, thumbTop + thumbHeight, COLOR_LABEL);
        }
        if (hovered != null) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        } else if (!hoveredItem.isEmpty()) {
            graphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
        }
    }

    private void drawPrice(GuiGraphics graphics, int x, int y, long price, boolean enabled, boolean hover,
                           int color, int hoverColor, Money.Style style) {
        int background = !enabled ? COLOR_DISABLED : hover ? hoverColor : color;
        graphics.fill(x, y, x + PRICE_WIDTH, y + PRICE_HEIGHT, background);
        String text = price < 0 ? Component.translatable(LCLang.SHOP_UNAVAILABLE_PRICE).getString() : Money.format(price, style);
        int textColor = enabled ? 0xFFFFFFFF : COLOR_MUTED;
        int width = font.width(text);
        float scale = width > PRICE_WIDTH - 4 ? (PRICE_WIDTH - 4) / (float) width : 1.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(x + PRICE_WIDTH / 2.0F, y + PRICE_HEIGHT / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -width / 2, -4, textColor, false);
        graphics.pose().popPose();
    }

    private void drawCentered(GuiGraphics graphics, String text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }
}
