package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The Real Estate app: the player's homes and businesses, and the agency's listings and map (Stage 11). */
public final class HomesView extends PhoneView {
    public HomesView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.HOMES;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.HOMES);
        int y = ui.header(Component.translatable(PhoneApp.HOMES.translationKey()), accent);
        CompoundTag data = ClientPhone.channel("homes");
        if (data == null) {
            ui.loading(y);
            return;
        }
        boolean remote = data.getBoolean("remote");
        int half = (ui.w - 16) / 2;
        if (remote) {
            ui.primary(ui.x + 6, y + 5, half, Component.translatable(LCPhoneLang.UI_HOMES_LISTINGS), accent,
                    () -> ClientPhone.send(PhoneActionPayload.Action.PROPERTY, 0));
            ui.secondary(ui.x + 10 + half, y + 5, half, Component.translatable(LCPhoneLang.UI_HOMES_MAP),
                    () -> ClientPhone.send(PhoneActionPayload.Action.PROPERTY, 2));
            y += 24;
        } else {
            y += 4 + ui.wrap(Component.translatable(LCPhoneLang.UI_HOMES_REMOTE_OFF), ui.x + 6, y + 4, ui.w - 12, PhoneUi.SUB) + 4;
        }
        List<CompoundTag> homes = ClientPhone.list(data, "homes");
        if (homes.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_HOMES_NONE));
            return;
        }
        int top = ui.beginScroll("homes", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (CompoundTag home : homes) {
            cy = card(ui, home, cy, accent, remote) + 6;
        }
        ui.endScroll(cy);
    }

    private int card(PhoneUi ui, CompoundTag home, int y, int accent, boolean remote) {
        int x = ui.x + 6;
        int w = ui.w - 12;
        Component label = ClientPhone.text(home, "label");
        int labelH = ui.wrapHeight(label, w - 10);
        int h = 56 + labelH;
        ui.round(x, y, w, h, 6, PhoneUi.CARD);
        ui.round(x, y, 4, h, 2, home.getBoolean("business") ? PhoneUi.accent(PhoneApp.BUSINESS) : accent);
        int cy = y + 4;
        cy += ui.wrap(label, x + 8, cy, w - 12, PhoneUi.TEXT);
        Component kind = ClientPhone.text(home, "kind").copy().append(" · ").append(ClientPhone.text(home, "tenure"));
        ui.small(Component.literal(PhoneUi.ellipsize(ui.font, kind, Math.round((w - 12) / 0.75F))), x + 8, cy + 1, PhoneUi.SUB);
        cy += 10;
        String info = "";
        if (home.getInt("beds") > 0) {
            info += Component.translatable(LCPhoneLang.UI_HOMES_BEDS, home.getInt("beds")).getString() + "  ";
        }
        if (home.getLong("rent") > 0) {
            info += Component.translatable(LCPhoneLang.UI_HOMES_RENT, PhoneUi.money(home.getLong("rent"))).getString() + "  ";
        }
        ui.small(Component.literal(info), x + 8, cy, PhoneUi.SUB);
        cy += 9;
        if (home.getLong("debt") > 0) {
            ui.small(Component.translatable(LCPhoneLang.UI_HOMES_DEBT, PhoneUi.money(home.getLong("debt"))), x + 8, cy, PhoneUi.BAD);
        } else if (home.getInt("mail") > 0) {
            ui.small(Component.translatable(LCPhoneLang.UI_HOMES_MAIL, home.getInt("mail")), x + 8, cy, PhoneUi.BLUE);
        }
        cy += 10;
        int half = (w - 20) / 2;
        String target = home.getInt("x") + " " + home.getInt("y") + " " + home.getInt("z");
        String routeLabel = label.getString();
        ui.secondary(x + 8, cy, half, Component.translatable(LCPhoneLang.UI_ROUTE),
                () -> ClientPhone.send(PhoneActionPayload.Action.ROUTE, target, routeLabel));
        if (remote) {
            ui.primary(x + 12 + half, cy, half, Component.translatable(LCPhoneLang.UI_HOMES_MANAGE), accent,
                    () -> ClientPhone.send(PhoneActionPayload.Action.PROPERTY, 1));
        }
        return y + h;
    }
}
