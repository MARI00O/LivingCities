package dev.livingcities.client.phone;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** The home screen: wallpaper, a clock widget, the app grid and the dock (Stage 11). */
public final class HomeView extends PhoneView {
    private static final List<PhoneApp> GRID = List.of(PhoneApp.MAP, PhoneApp.BANK, PhoneApp.SHOP, PhoneApp.HOMES,
            PhoneApp.JOBS, PhoneApp.BUSINESS, PhoneApp.NEWS, PhoneApp.GALLERY);
    private static final List<PhoneApp> DOCK = List.of(PhoneApp.PHONE, PhoneApp.MESSAGES, PhoneApp.CAMERA, PhoneApp.SETTINGS);

    public HomeView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.HOME;
    }

    @Override
    public boolean darkBackground() {
        return true;
    }

    public static ResourceLocation icon(PhoneApp app) {
        return LivingCities.id("textures/gui/phone/app_" + app.id() + ".png");
    }

    private static int iconSize(int sw) {
        return Math.max(16, Math.min(28, sw / 4 - 10));
    }

    /** Where the icon of an app is (for the zoom animation). */
    int[] iconRect(PhoneApp app, int sx, int sy, int sw, int sh) {
        int size = iconSize(sw);
        int cell = sw / 4;
        int index = GRID.indexOf(app);
        if (index >= 0) {
            int col = index % 4;
            int row = index / 4;
            return new int[]{sx + col * cell + (cell - size) / 2, gridTop(sy) + row * (size + 18), size, size};
        }
        index = Math.max(0, DOCK.indexOf(app));
        return new int[]{sx + index * cell + (cell - size) / 2, dockTop(sy, sh, size) + 5, size, size};
    }

    private static int gridTop(int sy) {
        return sy + 70;
    }

    private static int dockTop(int sy, int sh, int size) {
        return sy + sh - 12 - size - 10;
    }

    @Override
    public void render(PhoneUi ui) {
        PhoneScreen.wallpaper(ui, ui.x, ui.y, ui.w, ui.h);
        ui.g.fillGradient(ui.x, ui.y, ui.right(), ui.y + 60, 0x50000000, 0x00000000);
        Minecraft minecraft = Minecraft.getInstance();
        // Clock widget.
        if (minecraft.level != null) {
            long time = Math.floorMod(minecraft.level.getDayTime(), 24000L);
            int hour = (int) ((time / 1000L + 6L) % 24L);
            int minute = (int) (time % 1000L * 60L / 1000L);
            String clock = String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute);
            ui.bigCenter(clock, ui.x + ui.w / 2, ui.y + 20, 2.5F, 0xFFFFFFFF);
            long day = minecraft.level.getDayTime() / 24000L + 1L;
            Component date = Component.translatable(LCPhoneLang.UI_DAY, day);
            if (minecraft.level.isThundering()) {
                date = date.copy().append("  ⛈");
            } else if (minecraft.level.isRaining()) {
                date = date.copy().append("  ☂");
            } else {
                date = date.copy().append(hour >= 6 && hour < 20 ? "  ☀" : "  ☾");
            }
            ui.center(date, ui.x + ui.w / 2, ui.y + 46, 0xFFEFF2F7);
        }
        int size = iconSize(ui.w);
        int cell = ui.w / 4;
        for (int i = 0; i < GRID.size(); i++) {
            PhoneApp app = GRID.get(i);
            int[] r = iconRect(app, ui.x, ui.y, ui.w, ui.h);
            icon(ui, app, r[0], r[1], size, cell, true);
        }
        int dockY = dockTop(ui.y, ui.h, size);
        PhoneUi.roundRect(ui.g, ui.x + 4, dockY, ui.w - 8, size + 10, 9, 0x55FFFFFF);
        for (PhoneApp app : DOCK) {
            int[] r = iconRect(app, ui.x, ui.y, ui.w, ui.h);
            icon(ui, app, r[0], r[1], size, cell, false);
        }
        String number = ClientPhone.home().getString("number");
        if (!number.isEmpty()) {
            ui.smallCenter("☎ " + number, ui.x + ui.w / 2, dockY - 10, 0xCCFFFFFF);
        }
    }

    private void icon(PhoneUi ui, PhoneApp app, int x, int y, int size, int cell, boolean label) {
        boolean hover = ui.hover(x, y, size, size);
        int lift = hover ? 1 : 0;
        ui.blit(icon(app), x, y - lift, size, size, 32, 32);
        if (hover) {
            PhoneUi.roundRect(ui.g, x, y - lift, size, size, 6, 0x22FFFFFF);
        }
        ui.badge(x + size - 2, y + 2 - lift, ClientPhone.badge(app));
        if (label) {
            String name = PhoneUi.ellipsize(ui.font, Component.translatable(app.translationKey()), Math.round((cell - 2) / 0.75F));
            ui.smallCenter(name, x + size / 2, y + size + 3, 0xFFFFFFFF);
        }
        ui.hit(x, y, size, size, () -> screen.openApp(app, x, y, size));
    }
}
