package dev.livingcities.client.phone;

import dev.livingcities.config.LCClientConfig;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import dev.livingcities.phone.PhoneCase;
import dev.livingcities.phone.PhoneTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Settings: wallpaper, ringtone, language, notifications, the case and phone info (Stage 11). */
public final class SettingsView extends PhoneView {
    private static final String[] LANGUAGES = {"", "en_us", "ru_ru"};

    public SettingsView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.SETTINGS;
    }

    /**
     * Sends new settings; {@code null} (or -1) keeps a value. A {@code photo} file name makes it the wallpaper.
     */
    public static void apply(int wallpaper, int ringtone, @Nullable String language, @Nullable Boolean notifications,
                             @Nullable Boolean sounds, @Nullable String photo) {
        CompoundTag settings = ClientPhone.settings();
        int a;
        String file = "";
        if (photo != null) {
            a = -1;
            file = photo;
        } else if (wallpaper >= 0) {
            a = wallpaper;
        } else if (!settings.getString("photo").isEmpty()) {
            a = -1;
            file = settings.getString("photo");
        } else {
            a = settings.getInt("wallpaper");
        }
        int tone = ringtone >= 0 ? ringtone : settings.getInt("ringtone");
        String lang = language != null ? language : settings.getString("language");
        boolean n = notifications != null ? notifications : settings.getBoolean("notifications");
        boolean s = sounds != null ? sounds : settings.getBoolean("sounds");
        ClientPhone.send(PhoneActionPayload.Action.SETTINGS, a, tone, lang, (n ? "1" : "0") + (s ? "1" : "0") + "|" + file);
        // Show it at once; the server confirms.
        settings.putInt("wallpaper", a >= 0 ? a : settings.getInt("wallpaper"));
        settings.putString("photo", file);
        settings.putInt("ringtone", tone);
        settings.putString("language", lang);
        settings.putBoolean("notifications", n);
        settings.putBoolean("sounds", s);
        ClientPhone.home().put("settings", settings);
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.SETTINGS);
        int y = ui.header(Component.translatable(PhoneApp.SETTINGS.translationKey()), accent);
        CompoundTag settings = ClientPhone.settings();
        CompoundTag data = ClientPhone.channel("settings");
        int top = ui.beginScroll("settings", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top + 4;
        int x = ui.x + 6;
        int w = ui.w - 12;

        // Wallpaper.
        cy = section(ui, LCPhoneLang.UI_SET_WALLPAPERS, cy);
        int count = 6;
        int gap = 3;
        int tw = (w - gap * 2) / 3;
        int th = Math.round(tw * 16 / 9.0F);
        boolean photo = !settings.getString("photo").isEmpty();
        for (int i = 0; i < count; i++) {
            int px = x + (i % 3) * (tw + gap);
            int py = cy + (i / 3) * (th + gap);
            ui.g.blit(dev.livingcities.LivingCities.id("textures/gui/phone/wallpaper_" + i + ".png"), px, py, tw, th, 0.0F, 0.0F, 90, 160, 90, 160);
            boolean chosen = !photo && settings.getInt("wallpaper") == i;
            if (chosen) {
                frame(ui, px, py, tw, th, PhoneUi.BLUE);
            } else if (ui.hover(px, py, tw, th)) {
                frame(ui, px, py, tw, th, 0x88FFFFFF);
            }
            final int index = i;
            ui.hit(px, py, tw, th, () -> apply(index, -1, null, null, null, null));
        }
        cy += 2 * (th + gap) + 2;
        if (photo) {
            ui.small(Component.translatable(LCPhoneLang.UI_WALLPAPER_PHOTO), x, cy, PhoneUi.SUB);
            cy += 10;
        }
        ui.small(Component.translatable(LCPhoneLang.UI_WALLPAPER_HINT), x, cy, PhoneUi.SUB);
        cy += 12;

        // Ringtone.
        cy = section(ui, LCPhoneLang.UI_SET_RINGTONE, cy);
        for (int i = 0; i < Ringtones.COUNT; i++) {
            boolean chosen = settings.getInt("ringtone") == i;
            ui.fill(x, cy, w, 16, PhoneUi.CARD);
            ui.text(chosen ? "●" : "○", x + 4, cy + 4, chosen ? PhoneUi.BLUE : PhoneUi.SUB);
            ui.line(Component.translatable(LCPhoneLang.UI_RINGTONES[i]), x + 16, cy + 4, w - 40, PhoneUi.TEXT);
            final int index = i;
            ui.hit(x, cy, w - 20, 16, () -> {
                apply(-1, index, null, null, null, null);
                Ringtones.preview(index);
            });
            ui.text("▶", x + w - 12, cy + 4, ui.hover(x + w - 20, cy, 20, 16) ? accent : PhoneUi.SUB);
            ui.hit(x + w - 20, cy, 20, 16, () -> Ringtones.preview(index));
            cy += 17;
        }
        cy += 4;

        // Language.
        cy = section(ui, LCPhoneLang.UI_SET_LANGUAGE, cy);
        String language = settings.getString("language");
        int chosenLanguage = 0;
        for (int i = 0; i < LANGUAGES.length; i++) {
            if (LANGUAGES[i].equals(language)) {
                chosenLanguage = i;
            }
        }
        int saved = ui.x;
        ui.tabs(cy, chosenLanguage, i -> apply(-1, -1, LANGUAGES[i], null, null, null), accent,
                Component.translatable(LCPhoneLang.UI_LANGUAGE_SYSTEM), Component.literal("English"), Component.literal("Русский"));
        ui.x = saved;
        cy += 20;

        // Switches.
        cy = section(ui, LCPhoneLang.UI_SET_GENERAL, cy);
        cy = toggle(ui, cy, LCPhoneLang.UI_SET_NOTIFICATIONS, settings.getBoolean("notifications"),
                value -> apply(-1, -1, null, value, null, null));
        cy = toggle(ui, cy, LCPhoneLang.UI_SET_SOUNDS, settings.getBoolean("sounds"),
                value -> apply(-1, -1, null, null, value, null));
        cy = toggle(ui, cy, LCPhoneLang.UI_SET_NAVIGATION, LCClientConfig.PHONE.navigationLine.get(), value -> {
            LCClientConfig.PHONE.navigationLine.set(value);
            LCClientConfig.PHONE.navigationLine.save();
        });
        cy += 4;

        // Case.
        cy = section(ui, LCPhoneLang.UI_SET_CASE, cy);
        int currentCase = data != null ? data.getInt("case") : ClientPhone.home().getInt("case");
        PhoneCase worn = PhoneCase.byOrdinal(currentCase);
        if (worn != null) {
            ui.fill(x, cy, w, 18, PhoneUi.CARD);
            ui.round(x + 4, cy + 4, 10, 10, 3, worn.color());
            ui.line(Component.translatable(worn.translationKey()), x + 18, cy + 5, w - 80, PhoneUi.TEXT);
            ui.button(x + w - 58, cy + 2, 56, 14, Component.translatable(LCPhoneLang.UI_CASE_OFF), 0xFFE6E8ED, PhoneUi.TEXT,
                    () -> ClientPhone.send(PhoneActionPayload.Action.CASE_OFF));
            cy += 20;
        }
        int[] cases = data == null ? new int[0] : data.getIntArray("cases");
        boolean any = false;
        for (int i = 0; i < cases.length; i++) {
            if (cases[i] <= 0) {
                continue;
            }
            any = true;
            PhoneCase phoneCase = PhoneCase.byOrdinal(i);
            if (phoneCase == null) {
                continue;
            }
            ui.fill(x, cy, w, 18, PhoneUi.CARD);
            ui.round(x + 4, cy + 4, 10, 10, 3, phoneCase.color());
            ui.line(Component.translatable(phoneCase.translationKey()).append(" ×" + cases[i]), x + 18, cy + 5, w - 80, PhoneUi.TEXT);
            final int index = i;
            ui.button(x + w - 58, cy + 2, 56, 14, Component.translatable(LCPhoneLang.UI_CASE_ON), PhoneUi.BLUE, 0xFFFFFFFF,
                    () -> ClientPhone.send(PhoneActionPayload.Action.CASE_ON, index));
            cy += 20;
        }
        if (!any && worn == null) {
            cy += ui.wrap(Component.translatable(LCPhoneLang.UI_CASE_NONE), x, cy, w, PhoneUi.SUB) + 2;
        }
        cy += 4;

        // About.
        cy = section(ui, LCPhoneLang.UI_SET_ABOUT, cy);
        PhoneTier tier = ClientPhone.tier();
        cy = info(ui, cy, Component.translatable(LCPhoneLang.UI_ABOUT_MODEL), Component.translatable(tier.translationKey()));
        cy = info(ui, cy, Component.translatable(LCPhoneLang.UI_ABOUT_NUMBER), Component.literal(ClientPhone.home().getString("number")));
        cy = info(ui, cy, Component.translatable(LCPhoneLang.UI_ABOUT_BATTERY), Component.literal(ClientPhone.battery() + "%"));
        cy = info(ui, cy, Component.translatable(LCPhoneLang.UI_ABOUT_CAMERA), tier.photoWidth() > 0
                ? Component.literal(tier.photoWidth() + " px") : Component.translatable(LCPhoneLang.UI_ABOUT_CAMERA_FULL));
        cy = info(ui, cy, Component.translatable(LCPhoneLang.UI_ABOUT_GALLERY), Component.literal(Integer.toString(tier.galleryLimit())));
        cy += ui.wrap(Component.translatable(LCPhoneLang.tierTooltip(tier)), x, cy + 2, w, PhoneUi.SUB) + 6;
        ui.endScroll(cy);
    }

    private static int section(PhoneUi ui, String key, int y) {
        ui.small(Component.translatable(key).copy(), ui.x + 8, y + 2, PhoneUi.SUB);
        return y + 12;
    }

    private static void frame(PhoneUi ui, int x, int y, int w, int h, int color) {
        ui.fill(x - 1, y - 1, w + 2, 1, color);
        ui.fill(x - 1, y + h, w + 2, 1, color);
        ui.fill(x - 1, y, 1, h, color);
        ui.fill(x + w, y, 1, h, color);
    }

    private static int toggle(PhoneUi ui, int y, String key, boolean value, java.util.function.Consumer<Boolean> change) {
        int x = ui.x + 6;
        int w = ui.w - 12;
        ui.fill(x, y, w, 18, PhoneUi.CARD);
        ui.line(Component.translatable(key), x + 4, y + 5, w - 34, PhoneUi.TEXT);
        int sx = x + w - 26;
        ui.round(sx, y + 4, 22, 10, 5, value ? PhoneUi.GOOD : 0xFFC5CAD3);
        ui.round(value ? sx + 13 : sx + 1, y + 5, 8, 8, 4, 0xFFFFFFFF);
        ui.hit(x, y, w, 18, () -> change.accept(!value));
        return y + 19;
    }

    private static int info(PhoneUi ui, int y, Component label, Component value) {
        int x = ui.x + 6;
        int w = ui.w - 12;
        ui.fill(x, y, w, 16, PhoneUi.CARD);
        ui.text(label, x + 4, y + 4, PhoneUi.TEXT);
        ui.rightText(value, x + w - 4, y + 4, PhoneUi.SUB);
        return y + 17;
    }
}
