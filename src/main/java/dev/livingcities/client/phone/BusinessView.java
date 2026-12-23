package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The Business app: today's numbers of the player's businesses and job offers from other owners (Stage 11). */
public final class BusinessView extends PhoneView {
    public BusinessView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.BUSINESS;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.BUSINESS);
        int y = ui.header(Component.translatable(PhoneApp.BUSINESS.translationKey()), accent);
        CompoundTag data = ClientPhone.channel("business");
        if (data == null) {
            ui.loading(y);
            return;
        }
        List<CompoundTag> businesses = ClientPhone.list(data, "businesses");
        List<CompoundTag> invites = ClientPhone.list(data, "invites");
        if (businesses.isEmpty() && invites.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_BUSINESS_NONE));
            return;
        }
        int top = ui.beginScroll("business", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top + 4;
        int x = ui.x + 6;
        int w = ui.w - 12;
        for (CompoundTag business : businesses) {
            int h = 70;
            ui.round(x, cy, w, h, 6, PhoneUi.CARD);
            int ly = cy + 4;
            ui.line(ClientPhone.text(business, "label"), x + 6, ly, w - 12, PhoneUi.TEXT);
            ly += 10;
            ui.small(ClientPhone.text(business, "role"), x + 6, ly, PhoneUi.SUB);
            ly += 10;
            ui.big(PhoneUi.money(business.getLong("balance")), x + 6, ly, 1.2F, PhoneUi.TEXT);
            ly += 13;
            ui.small(Component.translatable(LCPhoneLang.UI_BUSINESS_TODAY, PhoneUi.money(business.getLong("revenue")),
                    business.getInt("sales")), x + 6, ly, PhoneUi.GOOD);
            ly += 9;
            ui.small(Component.translatable(LCPhoneLang.UI_BUSINESS_STAFF, business.getInt("staff")), x + 6, ly, PhoneUi.SUB);
            ly += 10;
            String id = business.getString("id");
            ui.button(x + w - 64, cy + 4, 58, 14, Component.translatable(LCPhoneLang.UI_OPEN), accent, 0xFFFFFFFF,
                    () -> ClientPhone.send(PhoneActionPayload.Action.BUSINESS, id));
            cy += h + 6;
        }
        if (!invites.isEmpty()) {
            ui.small(Component.translatable(LCPhoneLang.UI_BUSINESS_INVITES), x, cy + 2, PhoneUi.SUB);
            cy += 12;
            for (CompoundTag invite : invites) {
                int h = 46;
                ui.round(x, cy, w, h, 6, 0xFFFFF6E0);
                ui.line(ClientPhone.text(invite, "label"), x + 6, cy + 4, w - 12, PhoneUi.TEXT);
                ui.small(ClientPhone.text(invite, "role").copy().append(" · " + PhoneUi.money(invite.getLong("wage"))), x + 6, cy + 15, PhoneUi.SUB);
                ui.small(Component.translatable(LCPhoneLang.UI_BUSINESS_FROM, invite.getString("from")), x + 6, cy + 23, PhoneUi.SUB);
                String id = invite.getString("id");
                ui.primary(x + 6, cy + 28, w - 12, Component.translatable(LCPhoneLang.UI_BUSINESS_ANSWER), accent,
                        () -> ClientPhone.send(PhoneActionPayload.Action.BUSINESS, id));
                cy += h + 6;
            }
        }
        ui.endScroll(cy);
    }
}
