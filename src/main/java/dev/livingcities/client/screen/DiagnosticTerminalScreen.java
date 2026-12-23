package dev.livingcities.client.screen;

import dev.livingcities.content.diagnostic.DiagnosticTerminalMenu;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.DiagnosticTerminalActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Screen of the Diagnostic Terminal. Drawn entirely with GUI primitives (no texture), showing the
 * server-synchronized counter and two buttons that send {@link DiagnosticTerminalActionPayload}s.
 */
public class DiagnosticTerminalScreen extends AbstractContainerScreen<DiagnosticTerminalMenu> {
    private static final int COLOR_FRAME = 0xFF5A6270;
    private static final int COLOR_BODY = 0xFF2B2F36;
    private static final int COLOR_DISPLAY = 0xFF0E2A1D;
    private static final int COLOR_TITLE = 0xFFE3E8EF;
    private static final int COLOR_DISPLAY_TEXT = 0xFF5CFF9D;
    private static final int COLOR_HINT = 0xFFA4ADBA;
    private static final int COLOR_PROGRESS_BG = 0xFF173D2A;

    public DiagnosticTerminalScreen(DiagnosticTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 112;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = 8;
        titleLabelY = 7;
        addRenderableWidget(Button.builder(Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_PRESS),
                        button -> send(DiagnosticTerminalActionPayload.Action.INCREMENT))
                .bounds(leftPos + 8, topPos + 84, 78, 20).build());
        addRenderableWidget(Button.builder(Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_RESET),
                        button -> send(DiagnosticTerminalActionPayload.Action.RESET))
                .bounds(leftPos + 90, topPos + 84, 78, 20).build());
    }

    private void send(DiagnosticTerminalActionPayload.Action action) {
        LCNetwork.sendToServer(new DiagnosticTerminalActionPayload(menu.containerId, action));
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
        // Display area
        graphics.fill(x0 + 8, y0 + 20, x1 - 8, y0 + 50, COLOR_DISPLAY);
        // Progress bar
        int barLeft = x0 + 12;
        int barRight = x1 - 12;
        int barTop = y0 + 40;
        graphics.fill(barLeft, barTop, barRight, barTop + 5, COLOR_PROGRESS_BG);
        int max = Math.max(1, menu.maxCount());
        int filled = (int) ((barRight - barLeft) * Math.min(1.0D, menu.count() / (double) max));
        graphics.fill(barLeft, barTop, barLeft + filled, barTop + 5, COLOR_DISPLAY_TEXT);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, COLOR_TITLE, false);
        Component counter = Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_COUNTER, menu.count(), menu.maxCount());
        graphics.drawString(font, counter, 12, 26, COLOR_DISPLAY_TEXT, false);
        graphics.drawWordWrap(font, Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_HINT), 8, 56, imageWidth - 16, COLOR_HINT);
    }
}
