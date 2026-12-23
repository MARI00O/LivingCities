package dev.livingcities.client.furniture;

import dev.livingcities.lang.LCLang;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Top-left panel while the home edit mode is on: the home, the selection and the controls. */
public final class HomeEditHud implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientHomeEdit.active() || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }
        Font font = minecraft.font;
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(LCLang.FURNITURE_EDIT_HEADER, ClientHomeEdit.state().label()));
        lines.add(ClientHomeEdit.selectionLine());
        lines.add(Component.translatable(LCLang.FURNITURE_HUD_KEYS));
        lines.add(Component.translatable(LCLang.FURNITURE_HUD_KEYS_2));
        if (ClientHomeEdit.state().deliveries() > 0) {
            lines.add(Component.translatable(LCLang.FURNITURE_DELIVERIES_PENDING, ClientHomeEdit.state().deliveries()));
        }
        int width = 0;
        for (Component line : lines) {
            width = Math.max(width, font.width(line));
        }
        int x = 4;
        int y = 4;
        graphics.fill(x - 2, y - 2, x + width + 4, y + lines.size() * 11 + 1, 0x90000000);
        for (int i = 0; i < lines.size(); i++) {
            int color = i == 0 ? 0xFFE8C15A : i == 1 ? 0xFFFFFFFF : 0xFFB0B0B0;
            graphics.drawString(font, lines.get(i), x, y + i * 11, color, false);
        }
    }
}
