package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.network.chat.Component;

/** One photo, with "Set as wallpaper" and "Delete" (Stage 11). */
public final class PhotoView extends PhoneView {
    private final String name;
    private boolean confirm;

    public PhotoView(PhoneScreen screen, String name) {
        super(screen);
        this.name = name;
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.GALLERY;
    }

    @Override
    public int background() {
        return 0xFF000000;
    }

    @Override
    public boolean darkBackground() {
        return true;
    }

    @Override
    public void render(PhoneUi ui) {
        int y = ui.y;
        ui.text("‹", ui.x + 6, y + 6, 0xFFFFFFFF);
        ui.hit(ui.x, y, 20, 20, screen::back);
        ui.line(Component.literal(name.replace(".png", "")), ui.x + 18, y + 6, ui.w - 24, 0xFFBBBBBB);
        y += 22;
        PhotoStore.Photo photo = PhotoStore.texture(name);
        int areaH = ui.bottom() - 44 - y;
        if (photo != null) {
            float scale = Math.min(ui.w / (float) photo.width(), areaH / (float) photo.height());
            int w = Math.round(photo.width() * scale);
            int h = Math.round(photo.height() * scale);
            int px = ui.x + (ui.w - w) / 2;
            int py = y + (areaH - h) / 2;
            ui.g.blit(photo.texture(), px, py, w, h, 0.0F, 0.0F, photo.width(), photo.height(), photo.width(), photo.height());
            ui.smallCenter(photo.width() + "×" + photo.height(), ui.x + ui.w / 2, py + h + 3, 0xFF888888);
        }
        int by = ui.bottom() - 38;
        boolean current = name.equals(ClientPhone.settings().getString("photo"));
        if (current) {
            ui.disabled(ui.x + 8, by, ui.w - 16, Component.translatable(LCPhoneLang.UI_WALLPAPER_CURRENT));
        } else {
            ui.primary(ui.x + 8, by, ui.w - 16, Component.translatable(LCPhoneLang.UI_SET_WALLPAPER), PhoneUi.BLUE,
                    () -> SettingsView.apply(-1, -1, null, null, null, name));
        }
        by += 19;
        if (!confirm) {
            ui.button(ui.x + 8, by, ui.w - 16, 16, Component.translatable(LCPhoneLang.UI_DELETE), 0xFF2A2A2E, 0xFFFF6B6B,
                    () -> confirm = true);
        } else {
            ui.button(ui.x + 8, by, ui.w - 16, 16, Component.translatable(LCPhoneLang.UI_DELETE_CONFIRM), PhoneUi.BAD, 0xFFFFFFFF, () -> {
                if (current) {
                    SettingsView.apply(ClientPhone.settings().getInt("wallpaper"), -1, null, null, null, null);
                }
                PhotoStore.delete(name);
                screen.back();
            });
        }
    }
}
