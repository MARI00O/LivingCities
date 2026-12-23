package dev.livingcities.client.furniture;

import dev.livingcities.client.screen.FeedbackReceiver;
import dev.livingcities.economy.Money;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureCategory;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FurnitureActionPayload;
import dev.livingcities.network.c2s.FurnitureActionPayload.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The edit mode catalog (key B): furniture of the home's storage by category (left click selects a piece for
 * placing, right click takes one into the inventory) and the renovation materials for walls, floors and ceilings.
 */
public class HomeEditScreen extends Screen implements FeedbackReceiver {
    private static final int WIDTH = 360;
    private static final int HEIGHT = 236;
    private static final int COLUMNS = 12;
    private static final int ROWS = 8;
    private static final int BUTTON_HEIGHT = 18;

    private final FurnitureGrid grid = new FurnitureGrid(COLUMNS, ROWS);
    private boolean onlyStored;
    @Nullable
    private FurnitureGrid.Cell hovered;
    private Component feedback = Component.empty();
    private boolean feedbackSuccess;
    private int left;
    private int top;

    public HomeEditScreen() {
        super(Component.translatable(LCLang.FURNITURE_EDIT_TITLE));
        onlyStored = !ClientHomeEdit.stored().isEmpty() && !(net.minecraft.client.Minecraft.getInstance().player != null
                && net.minecraft.client.Minecraft.getInstance().player.isCreative());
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

    /** New storage contents from the server. */
    public void refresh() {
        rebuildWidgets();
    }

    private int gridX() {
        return left + 8 + FurnitureGrid.CATEGORY_WIDTH + 8;
    }

    private int gridY() {
        return top + 24;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        grid.rebuild(entry -> !onlyStored || ClientHomeEdit.storedCount(entry.id()) > 0, true);
        int y = top + HEIGHT - 26;
        addRenderableWidget(Button.builder(Component.translatable(onlyStored ? LCLang.FURNITURE_FILTER_STORED : LCLang.FURNITURE_FILTER_ALL),
                b -> {
                    onlyStored = !onlyStored;
                    rebuildWidgets();
                }).bounds(left + 8, y, 96, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.FURNITURE_STORE_ALL),
                b -> LCNetwork.sendToServer(FurnitureActionPayload.of(Action.STORE_ALL))).bounds(left + 108, y, 104, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.FURNITURE_CLEAR_SELECTION), b -> {
            ClientHomeEdit.select(null);
            ClientHomeEdit.selectMaterial(null);
        }).bounds(left + 216, y, 80, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(left + WIDTH - 8 - 52, y, 52, BUTTON_HEIGHT).build());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        FurnitureCategory category = grid.categoryAt(left + 8, gridY(), mouseX, mouseY);
        if (category != null) {
            grid.category = category;
            grid.scroll = 0;
            rebuildWidgets();
            return true;
        }
        FurnitureGrid.Cell cell = grid.cellAt(gridX(), gridY(), mouseX, mouseY);
        if (cell != null) {
            if (cell.material() != null) {
                ClientHomeEdit.selectMaterial(cell.material());
                onClose();
            } else if (cell.entry() != null && button == 1) {
                if (ClientHomeEdit.storedCount(cell.entry().id()) > 0) {
                    LCNetwork.sendToServer(new FurnitureActionPayload(Action.TAKE, net.minecraft.core.BlockPos.ZERO,
                            hasShiftDown() ? 64 : 1, cell.entry().id(), ""));
                }
            } else if (cell.entry() != null) {
                if (ClientHomeEdit.available(cell.entry())) {
                    ClientHomeEdit.select(cell.entry());
                    onClose();
                } else {
                    showFeedback(Component.translatable(LCLang.FURNITURE_NOT_STORED, cell.entry().getBlock().getName()), false);
                }
            }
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
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (dev.livingcities.client.LCKeyMappings.FURNITURE_CATALOG.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, FurnitureGrid.COLOR_FRAME);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, FurnitureGrid.COLOR_BODY);
        graphics.fill(left + 8, gridY() - 2, left + 8 + FurnitureGrid.CATEGORY_WIDTH, gridY() + ROWS * FurnitureGrid.CELL + 2,
                FurnitureGrid.COLOR_PANEL);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(font, Component.translatable(LCLang.FURNITURE_EDIT_HEADER, ClientHomeEdit.state().label()),
                left + 8, top + 8, FurnitureGrid.COLOR_TITLE, false);
        int deliveries = ClientHomeEdit.state().deliveries();
        if (deliveries > 0) {
            Component text = Component.translatable(LCLang.FURNITURE_DELIVERIES_PENDING, deliveries);
            graphics.drawString(font, text, left + WIDTH - 8 - font.width(text), top + 8, FurnitureGrid.COLOR_GOLD, false);
        }
        grid.renderCategories(graphics, font, left + 8, gridY(), mouseX, mouseY);
        FurnitureGrid.Cell selected = ClientHomeEdit.selected() != null ? new FurnitureGrid.Cell(ClientHomeEdit.selected(), null)
                : ClientHomeEdit.material() != null ? new FurnitureGrid.Cell(null, ClientHomeEdit.material()) : null;
        grid.renderGrid(graphics, font, gridX(), gridY(), mouseX, mouseY, selected, new FurnitureGrid.CellStyle() {
            @Override
            public boolean dimmed(FurnitureGrid.Cell cell) {
                return cell.entry() != null && !ClientHomeEdit.available(cell.entry());
            }

            @Override
            public String badge(FurnitureGrid.Cell cell) {
                int count = cell.entry() == null ? 0 : ClientHomeEdit.storedCount(cell.entry().id());
                return count > 0 ? String.valueOf(count) : "";
            }
        });
        if (grid.cells().isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable(LCLang.FURNITURE_STORAGE_EMPTY), gridX() + 4, gridY() + 6,
                    COLUMNS * FurnitureGrid.CELL - 8, FurnitureGrid.COLOR_MUTED);
        }
        int infoY = gridY() + ROWS * FurnitureGrid.CELL + 6;
        graphics.drawString(font, ClientHomeEdit.selectionLine(), left + 8, infoY, FurnitureGrid.COLOR_LABEL, false);
        if (!feedback.getString().isEmpty()) {
            graphics.drawString(font, feedback, left + 8, infoY + 11, feedbackSuccess ? FurnitureGrid.COLOR_GOOD : FurnitureGrid.COLOR_ERROR, false);
        } else {
            graphics.drawString(font, Component.translatable(LCLang.FURNITURE_EDIT_HELP), left + 8, infoY + 11, FurnitureGrid.COLOR_MUTED, false);
        }
        FurnitureGrid.Cell cell = grid.cellAt(gridX(), gridY(), mouseX, mouseY);
        if (cell != null) {
            graphics.renderComponentTooltip(font, tooltip(cell), mouseX, mouseY);
        }
    }

    private List<Component> tooltip(FurnitureGrid.Cell cell) {
        List<Component> lines = new ArrayList<>();
        lines.add(cell.name());
        Money.Style style = Money.localStyle();
        if (cell.entry() != null) {
            FurnitureCatalog.Entry entry = cell.entry();
            lines.add(Component.translatable(LCLang.FURNITURE_IN_STORAGE, ClientHomeEdit.storedCount(entry.id()))
                    .withColor(FurnitureGrid.COLOR_LABEL));
            if (FurnitureCatalog.entries(entry.type()).size() > 1 && ClientHomeEdit.state().variantPercent() > 0) {
                lines.add(Component.translatable(LCLang.FURNITURE_VARIANT_PRICE, ClientHomeEdit.state().variantPercent())
                        .withColor(FurnitureGrid.COLOR_MUTED));
            }
            lines.add(Component.translatable(LCLang.FURNITURE_GRID_HELP).withColor(FurnitureGrid.COLOR_MUTED));
        } else if (cell.material() != null) {
            lines.add(Component.translatable(LCLang.FURNITURE_MATERIAL_PRICE,
                    Money.format(ClientHomeEdit.state().materialCost(), style)).withColor(FurnitureGrid.COLOR_LABEL));
            lines.add(Component.translatable(LCLang.FURNITURE_MATERIAL_HELP).withColor(FurnitureGrid.COLOR_MUTED));
        }
        return lines;
    }
}
