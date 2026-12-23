package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The Gallery: the photos of the camera saved on this computer (Stage 11). */
public final class GalleryView extends PhoneView {
    public GalleryView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.GALLERY;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.GALLERY);
        int y = ui.header(Component.translatable(PhoneApp.GALLERY.translationKey()), accent);
        ContactsView.roundIcon(ui, ui.right() - 20, ui.y + 2, PhoneUi.accent(PhoneApp.CAMERA), "◉", () -> {
            screen.keepViewer();
            PhoneCamera.start();
        });
        List<String> photos = PhotoStore.list();
        ui.small(Component.translatable(LCPhoneLang.UI_CAMERA_COUNT, photos.size(), ClientPhone.tier().galleryLimit()),
                ui.x + 6, y + 4, PhoneUi.SUB);
        y += 14;
        if (photos.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_GALLERY_EMPTY));
            return;
        }
        int columns = 3;
        int gap = 2;
        int cell = (ui.w - gap * (columns + 1)) / columns;
        int top = ui.beginScroll("photos", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (int i = 0; i < photos.size(); i++) {
            String name = photos.get(i);
            int px = ui.x + gap + (i % columns) * (cell + gap);
            int py = cy + (i / columns) * (cell + gap);
            // Only load what is on screen.
            if (py + cell >= y && py <= ui.bottom()) {
                thumbnail(ui, name, px, py, cell, cell);
                ui.hit(px, py, cell, cell, () -> screen.push(new PhotoView(screen, name)));
            }
        }
        cy += ((photos.size() + columns - 1) / columns) * (cell + gap);
        ui.endScroll(cy);
    }

    /** Draws a photo cropped to fill the box. */
    static void thumbnail(PhoneUi ui, String name, int x, int y, int w, int h) {
        PhotoStore.Photo photo = PhotoStore.texture(name);
        if (photo == null) {
            ui.fill(x, y, w, h, 0xFFCDD1D8);
            ui.center("?", x + w / 2, y + h / 2 - 4, PhoneUi.SUB);
            return;
        }
        float scale = Math.max(w / (float) photo.width(), h / (float) photo.height());
        int uw = Math.round(w / scale);
        int vh = Math.round(h / scale);
        ui.g.blit(photo.texture(), x, y, w, h, (photo.width() - uw) / 2.0F, (photo.height() - vh) / 2.0F, uw, vh,
                photo.width(), photo.height());
    }
}
