package dev.livingcities.client.job;

import dev.livingcities.lang.LCLang;
import dev.livingcities.network.s2c.JobSyncPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Optional;

/** Shift panel in the top-left corner: job, time worked, task progress and an arrow to the next task point. */
public final class JobHud implements LayeredDraw.Layer {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final int COLOR_BACK = 0x90000000;
    private static final int COLOR_TITLE = 0xFFE8C15A;
    private static final int COLOR_TEXT = 0xFFF2E6D0;
    private static final int COLOR_ARROW = 0xFF8FC3F0;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Optional<JobSyncPayload.ShiftView> current = ClientJobCache.shift();
        if (current.isEmpty()) {
            return;
        }
        JobSyncPayload.ShiftView shift = current.get();
        Font font = minecraft.font;
        Component header = Component.translatable(LCLang.HUD_JOB, ClientJobCache.name(shift.job()), ClientJobCache.hours(shift.workedTicks()));
        Component status = shift.status();
        Component target = null;
        String arrow = "";
        if (shift.target().isPresent()) {
            BlockPos pos = shift.target().get();
            double dx = pos.getX() + 0.5D - player.getX();
            double dz = pos.getZ() + 0.5D - player.getZ();
            float targetYaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            float relative = Mth.wrapDegrees(targetYaw - player.getYRot());
            arrow = ARROWS[Math.floorMod(Math.round(relative / 45.0F), 8)];
            target = Component.translatable(LCLang.HUD_JOB_TARGET, (int) Math.round(Math.sqrt(dx * dx + dz * dz)));
        }
        int width = Math.max(font.width(header), font.width(status));
        if (target != null) {
            width = Math.max(width, font.width(arrow) + 4 + font.width(target));
        }
        int x = 4;
        int y = 4;
        int lines = target != null ? 3 : 2;
        graphics.fill(x - 2, y - 2, x + width + 2, y + lines * 10, COLOR_BACK);
        graphics.drawString(font, header, x, y, COLOR_TITLE, true);
        graphics.drawString(font, status, x, y + 10, COLOR_TEXT, true);
        if (target != null) {
            graphics.drawString(font, arrow, x, y + 20, COLOR_ARROW, true);
            graphics.drawString(font, target, x + font.width(arrow) + 4, y + 20, COLOR_TEXT, true);
        }
    }
}
