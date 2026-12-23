package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Phone parts of the HUD (Stage 11): notification banners and the incoming call while the phone is in the pocket,
 * the camera viewfinder and the fade of a taxi ride.
 */
public final class PhoneHud implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        Font font = minecraft.font;
        int width = g.guiWidth();
        int height = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);

        float fade = ClientPhone.rideFade(partial);
        if (fade > 0.0F) {
            int alpha = Math.round(fade * 255.0F) << 24;
            g.fill(0, 0, width, height, alpha);
            if (fade > 0.6F) {
                Component label = Component.translatable(LCPhoneLang.UI_TAXI_RIDE, ClientPhone.rideLabel());
                g.drawCenteredString(font, label, width / 2, height / 2 - 4, 0xFFFFFFFF);
            }
            return;
        }
        if (PhoneCamera.active()) {
            viewfinder(g, font, width, height);
            return;
        }
        if (minecraft.screen instanceof PhoneScreen) {
            return;
        }
        PhoneLanguage.push();
        try {
            if (ClientPhone.ringing()) {
                CompoundTag call = ClientPhone.call();
                Component name = call == null ? Component.empty() : ClientPhone.text(call, "name");
                banner(g, font, width, Component.translatable(LCPhoneLang.UI_CALL_INCOMING), name,
                        Component.translatable(LCPhoneLang.UI_CALL_PRESS_KEY, Component.keybind(LCPhoneLang.KEY_PHONE)), 0xFF2EAD5B);
                return;
            }
            ClientPhone.Notice notice = ClientPhone.notice();
            if (notice != null) {
                banner(g, font, width, notice.title(), notice.text(),
                        Component.translatable(LCPhoneLang.UI_NOTICE_OPEN, Component.keybind(LCPhoneLang.KEY_PHONE)), 0xFF3D7BE0);
            }
        } finally {
            PhoneLanguage.pop();
        }
    }

    private static void banner(GuiGraphics g, Font font, int width, Component title, Component text, Component hint, int accent) {
        int w = Math.min(220, width - 20);
        int x = width - w - 8;
        int y = 8;
        int h = 36;
        PhoneUi.roundRect(g, x, y, w, h, 6, 0xE81C1E24);
        PhoneUi.roundRect(g, x + 6, y + 8, 20, 20, 5, accent);
        g.drawCenteredString(font, "✉", x + 16, y + 14, 0xFFFFFFFF);
        g.drawString(font, PhoneUi.ellipsize(font, title, w - 38), x + 32, y + 5, 0xFFFFFFFF, false);
        g.drawString(font, PhoneUi.ellipsize(font, text, w - 38), x + 32, y + 15, 0xFFC8CCD4, false);
        g.drawString(font, PhoneUi.ellipsize(font, hint, w - 38), x + 32, y + 25, 0xFF8A93A3, false);
    }

    private static void viewfinder(GuiGraphics g, Font font, int width, int height) {
        int c = 0xCCFFFFFF;
        int m = 14;
        int l = 18;
        // Corner brackets.
        g.fill(m, m, m + l, m + 2, c);
        g.fill(m, m, m + 2, m + l, c);
        g.fill(width - m - l, m, width - m, m + 2, c);
        g.fill(width - m - 2, m, width - m, m + l, c);
        g.fill(m, height - m - 2, m + l, height - m, c);
        g.fill(m, height - m - l, m + 2, height - m, c);
        g.fill(width - m - l, height - m - 2, width - m, height - m, c);
        g.fill(width - m - 2, height - m - l, width - m, height - m, c);
        // Rule of thirds.
        int thin = 0x30FFFFFF;
        g.fill(width / 3, m, width / 3 + 1, height - m, thin);
        g.fill(width * 2 / 3, m, width * 2 / 3 + 1, height - m, thin);
        g.fill(m, height / 3, width - m, height / 3 + 1, thin);
        g.fill(m, height * 2 / 3, width - m, height * 2 / 3 + 1, thin);
        PhoneLanguage.push();
        try {
            String zoom = String.format(java.util.Locale.ROOT, "%.1f×", PhoneCamera.zoom());
            g.drawCenteredString(font, zoom, width / 2, m + 6, 0xFFFFE27A);
            g.drawCenteredString(font, Component.translatable(LCPhoneLang.UI_CAMERA_HINT, Component.keybind(LCPhoneLang.KEY_PHONE)),
                    width / 2, height - m - 14, 0xFFFFFFFF);
            // Shutter button.
            int cx = width - 40;
            int cy = height / 2;
            PhoneUi.roundRect(g, cx - 11, cy - 11, 22, 22, 11, 0xCCFFFFFF);
            PhoneUi.roundRect(g, cx - 8, cy - 8, 16, 16, 8, 0xFFFFFFFF);
            int count = PhotoStore.list().size();
            g.drawCenteredString(font, Component.translatable(LCPhoneLang.UI_CAMERA_COUNT, count, ClientPhone.tier().galleryLimit()),
                    cx, cy + 16, 0xFFE0E0E0);
        } finally {
            PhoneLanguage.pop();
        }
        float flash = PhoneCamera.flash();
        if (flash > 0.0F) {
            g.fill(0, 0, width, height, (Math.round(flash * 200.0F) << 24) | 0xFFFFFF);
        }
    }
}
