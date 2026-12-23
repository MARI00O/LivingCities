package dev.livingcities.client.furniture;

import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureCategory;
import dev.livingcities.furniture.FurnitureMaterials;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Category list plus a scrollable grid of item icons, shared by the edit catalog and the furniture store.
 * Cells are either furniture entries or renovation materials (vanilla blocks).
 */
final class FurnitureGrid {
    static final int COLOR_FRAME = 0xFF5B4A3A;
    static final int COLOR_BODY = 0xFF2A2420;
    static final int COLOR_PANEL = 0xFF1C1814;
    static final int COLOR_SELECTED = 0xFF4A3C2E;
    static final int COLOR_HOVER = 0xFF352C24;
    static final int COLOR_TITLE = 0xFFF2E6D0;
    static final int COLOR_LABEL = 0xFFC2B49C;
    static final int COLOR_MUTED = 0xFF7D705E;
    static final int COLOR_TEXT = 0xFFEDE3D1;
    static final int COLOR_GOLD = 0xFFE8C15A;
    static final int COLOR_GOOD = 0xFF6FCF7F;
    static final int COLOR_ERROR = 0xFFFF7070;

    static final int CATEGORY_WIDTH = 96;
    static final int ROW = 14;
    static final int CELL = 18;

    /** One grid cell. */
    record Cell(@Nullable FurnitureCatalog.Entry entry, @Nullable Block material) {
        ItemStack icon() {
            return entry != null ? new ItemStack(entry.getItem()) : new ItemStack(material.asItem());
        }

        Component name() {
            return entry != null ? entry.getBlock().getName() : material.getName();
        }

        boolean same(@Nullable Cell other) {
            return other != null && other.entry == entry && other.material == material;
        }
    }

    FurnitureCategory category = FurnitureCategory.SEATING;
    int scroll;
    final int columns;
    final int rows;
    private List<Cell> cells = List.of();

    FurnitureGrid(int columns, int rows) {
        this.columns = columns;
        this.rows = rows;
    }

    List<Cell> cells() {
        return cells;
    }

    /** Rebuilds the cells of the current category; {@code materialsAsBlocks}: list all materials (edit mode). */
    void rebuild(Predicate<FurnitureCatalog.Entry> filter, boolean materialsAsBlocks) {
        List<Cell> list = new ArrayList<>();
        if (category == FurnitureCategory.MATERIALS && materialsAsBlocks) {
            FurnitureMaterials.all().forEach(block -> list.add(new Cell(null, block)));
        } else {
            FurnitureCatalog.entries().stream().filter(entry -> entry.type().category() == category).filter(filter)
                    .forEach(entry -> list.add(new Cell(entry, null)));
        }
        cells = list;
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    int maxScroll() {
        int totalRows = (cells.size() + columns - 1) / columns;
        return Math.max(0, totalRows - rows);
    }

    void scroll(double amount) {
        scroll = Mth.clamp(scroll - (int) Math.signum(amount), 0, maxScroll());
    }

    // ------------------------------------------------------------------------------------------------ categories

    void renderCategories(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
        FurnitureCategory[] values = FurnitureCategory.values();
        for (int i = 0; i < values.length; i++) {
            int rowY = y + i * ROW;
            boolean hover = mouseX >= x && mouseX < x + CATEGORY_WIDTH && mouseY >= rowY && mouseY < rowY + ROW;
            if (values[i] == category) {
                graphics.fill(x, rowY, x + CATEGORY_WIDTH, rowY + ROW, COLOR_SELECTED);
            } else if (hover) {
                graphics.fill(x, rowY, x + CATEGORY_WIDTH, rowY + ROW, COLOR_HOVER);
            }
            graphics.drawString(font, Component.translatable(values[i].translationKey()), x + 4, rowY + 3,
                    values[i] == category ? COLOR_GOLD : COLOR_TEXT, false);
        }
    }

    @Nullable
    FurnitureCategory categoryAt(int x, int y, double mouseX, double mouseY) {
        if (mouseX < x || mouseX >= x + CATEGORY_WIDTH || mouseY < y) {
            return null;
        }
        int index = (int) ((mouseY - y) / ROW);
        FurnitureCategory[] values = FurnitureCategory.values();
        return index >= 0 && index < values.length ? values[index] : null;
    }

    // ------------------------------------------------------------------------------------------------ grid

    interface CellStyle {
        /** Whether the cell is drawn greyed out. */
        boolean dimmed(Cell cell);

        /** Small number drawn at the corner, or empty. */
        String badge(Cell cell);
    }

    void renderGrid(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY, @Nullable Cell selected, CellStyle style) {
        graphics.fill(x - 1, y - 1, x + columns * CELL + 1, y + rows * CELL + 1, COLOR_PANEL);
        int start = scroll * columns;
        for (int i = 0; i < rows * columns && start + i < cells.size(); i++) {
            Cell cell = cells.get(start + i);
            int cx = x + (i % columns) * CELL;
            int cy = y + (i / columns) * CELL;
            boolean hover = mouseX >= cx && mouseX < cx + CELL && mouseY >= cy && mouseY < cy + CELL;
            if (cell.same(selected)) {
                graphics.fill(cx, cy, cx + CELL, cy + CELL, COLOR_GOLD);
                graphics.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, COLOR_SELECTED);
            } else if (hover) {
                graphics.fill(cx, cy, cx + CELL, cy + CELL, COLOR_HOVER);
            }
            graphics.renderItem(cell.icon(), cx + 1, cy + 1);
            if (style.dimmed(cell)) {
                graphics.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0x99000000);
            }
            String badge = style.badge(cell);
            if (!badge.isEmpty()) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.drawString(font, badge, cx + CELL - 1 - font.width(badge), cy + CELL - 8, 0xFFFFFFFF, true);
                graphics.pose().popPose();
            }
        }
        if (maxScroll() > 0) {
            int trackX = x + columns * CELL + 2;
            int trackHeight = rows * CELL;
            int thumb = Math.max(8, trackHeight * rows / (rows + maxScroll()));
            int thumbY = y + (trackHeight - thumb) * scroll / maxScroll();
            graphics.fill(trackX, y, trackX + 2, y + trackHeight, COLOR_PANEL);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumb, COLOR_LABEL);
        }
    }

    @Nullable
    Cell cellAt(int x, int y, double mouseX, double mouseY) {
        if (mouseX < x || mouseY < y || mouseX >= x + columns * CELL || mouseY >= y + rows * CELL) {
            return null;
        }
        int index = scroll * columns + (int) ((mouseY - y) / CELL) * columns + (int) ((mouseX - x) / CELL);
        return index >= 0 && index < cells.size() ? cells.get(index) : null;
    }
}
