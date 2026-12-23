package dev.livingcities.client.quest;

import dev.livingcities.config.LCClientConfig;
import dev.livingcities.lang.LCLang;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * HUD marker at the top of the screen: an arrow towards the tracked quest (or a place a citizen described), the
 * label and the distance, plus a blinking "wanted" line while the police chase the player.
 */
public final class QuestHud implements LayeredDraw.Layer {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final int COLOR_BACK = 0x90000000;
    private static final int COLOR_TEXT = 0xFFF2E6D0;
    private static final int COLOR_ARROW = 0xFFE8C15A;
    private static final int COLOR_WANTED = 0xFFFF5050;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui || !LCClientConfig.HUD.questMarker.get()) {
            return;
        }
        Font font = minecraft.font;
        int centerX = graphics.guiWidth() / 2;
        int y = 3;
        ClientQuestCache.Waypoint marker = ClientQuestCache.marker(minecraft.level.getGameTime());
        if (marker != null) {
            double dx = marker.pos().getX() + 0.5D - player.getX();
            double dz = marker.pos().getZ() + 0.5D - player.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (ClientQuestCache.isRoute(marker) && distance <= ClientQuestCache.ARRIVAL_DISTANCE
                    && Math.abs(marker.pos().getY() - player.getY()) < 6.0D) {
                // Arrived: the route disappears (a tracked quest, if any, shows again next frame).
                ClientQuestCache.clearWaypoint();
                return;
            }
            Component text;
            String arrow;
            if (marker.radius() > 0 && distance <= marker.radius()) {
                arrow = "◎";
                text = Component.translatable(LCLang.HUD_SEARCH_AREA, marker.label());
            } else {
                float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
                float relative = Mth.wrapDegrees(targetYaw - player.getYRot());
                arrow = ARROWS[Math.floorMod(Math.round(relative / 45.0F), 8)];
                text = Component.translatable(LCLang.HUD_MARKER, marker.label(), (int) Math.round(distance));
            }
            int textWidth = font.width(text);
            int arrowWidth = font.width(arrow);
            int total = arrowWidth + 4 + textWidth;
            int x = centerX - total / 2;
            graphics.fill(x - 4, y - 2, x + total + 4, y + 10, COLOR_BACK);
            graphics.drawString(font, arrow, x, y, COLOR_ARROW, true);
            graphics.drawString(font, text, x + arrowWidth + 4, y, COLOR_TEXT, true);
            y += 14;
        }
        if (ClientQuestCache.chased() && (minecraft.level.getGameTime() / 10) % 2 == 0) {
            Component wanted = Component.translatable(LCLang.HUD_WANTED);
            graphics.drawCenteredString(font, wanted, centerX, y, COLOR_WANTED);
        }
    }
}
