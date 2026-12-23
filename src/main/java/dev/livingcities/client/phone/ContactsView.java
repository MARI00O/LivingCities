package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/** The Phone app: contacts, recent calls and the keypad (Stage 11). */
public final class ContactsView extends PhoneView {
    private static final String[] KEYS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
    private int tab;
    private String expanded = "";
    private String dialed = "";

    public ContactsView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.PHONE;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.PHONE);
        int y = ui.header(Component.translatable(PhoneApp.PHONE.translationKey()), accent);
        y = ui.tabs(y + 4, tab, i -> tab = i, accent, Component.translatable(LCPhoneLang.UI_CONTACTS),
                Component.translatable(LCPhoneLang.UI_RECENTS), Component.translatable(LCPhoneLang.UI_KEYPAD));
        switch (tab) {
            case 0 -> contacts(ui, y, accent);
            case 1 -> recents(ui, y, accent);
            default -> keypad(ui, y, accent);
        }
    }

    private void contacts(PhoneUi ui, int y, int accent) {
        CompoundTag data = ClientPhone.channel("contacts");
        if (data == null) {
            ui.loading(y);
            return;
        }
        ui.field("search", ui.x + 4, y, ui.w - 8, Component.translatable(LCPhoneLang.UI_SEARCH), 32, null);
        y += 20;
        String search = fieldValue("search").toLowerCase(Locale.ROOT).strip();
        int top = ui.beginScroll("contacts", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        int lastType = -1;
        for (CompoundTag contact : ClientPhone.list(data, "contacts")) {
            Component name = ClientPhone.text(contact, "name");
            if (!search.isEmpty() && !name.getString().toLowerCase(Locale.ROOT).contains(search)
                    && !contact.getString("number").contains(search)) {
                continue;
            }
            int type = contact.getInt("type");
            if (type != lastType) {
                lastType = type;
                ui.small(Component.translatable(LCPhoneLang.UI_CONTACT_GROUPS[Math.max(0, Math.min(3, type))]), ui.x + 8, cy + 4, PhoneUi.SUB);
                cy += 12;
            }
            cy = row(ui, contact, name, cy, accent);
        }
        if (data.getInt("hidden") > 0) {
            ui.secondary(ui.x + 8, cy + 4, ui.w - 16, Component.translatable(LCPhoneLang.UI_UNHIDE, data.getInt("hidden")),
                    () -> ClientPhone.send(PhoneActionPayload.Action.CONTACT_UNHIDE_ALL));
            cy += 24;
        }
        ui.endScroll(cy + 4);
    }

    private int row(PhoneUi ui, CompoundTag contact, Component name, int cy, int accent) {
        String key = contact.getString("key");
        boolean open = key.equals(expanded);
        int height = open ? PhoneUi.ROW + 22 : PhoneUi.ROW;
        boolean hover = ui.hover(ui.x, cy, ui.w, PhoneUi.ROW);
        ui.fill(ui.x, cy, ui.w, height, hover ? 0xFFF7F8FA : PhoneUi.CARD);
        ui.fill(ui.x + 32, cy + height - 1, ui.w - 32, 1, PhoneUi.LINE);
        int type = contact.getInt("type");
        Long look = contact.contains("look") ? contact.getLong("look") : null;
        java.util.UUID player = contact.hasUUID("player") ? contact.getUUID("player") : null;
        if (type == 0) {
            ui.round(ui.x + 6, cy + 4, 18, 18, 9, key.endsWith("police") ? 0xFF2F5BD3 : key.endsWith("ambulance") ? 0xFFD64545 : 0xFFF0B429);
            ui.center(key.endsWith("police") ? "★" : key.endsWith("ambulance") ? "✚" : "⛟", ui.x + 15, cy + 9, 0xFFFFFFFF);
        } else {
            ui.avatar(ui.x + 6, cy + 4, 18, look, contact.getByte("profile"), player, name, PhoneUi.colorOf(key));
        }
        int textW = ui.w - 30 - 40;
        Component title = contact.getBoolean("heart") ? name.copy().append(" ♥") : name;
        ui.line(title, ui.x + 30, cy + 4, textW, PhoneUi.TEXT);
        Component sub = ClientPhone.text(contact, "sub");
        int subColor = type == 3 && contact.getBoolean("online") ? PhoneUi.GOOD : PhoneUi.SUB;
        ui.small(Component.literal(PhoneUi.ellipsize(ui.font, sub, Math.round(textW / 0.75F))), ui.x + 30, cy + 15, subColor);
        ui.hit(ui.x, cy, ui.w - 40, PhoneUi.ROW, () -> expanded = open ? "" : key);
        // Quick buttons: call, message.
        int bx = ui.right() - 22;
        roundIcon(ui, bx, cy + 5, accent, "✆", () -> call(key));
        if (type != 0) {
            roundIcon(ui, bx - 20, cy + 5, PhoneUi.accent(PhoneApp.MESSAGES), "✉", () -> screen.openThread(key));
        }
        if (open) {
            int oy = cy + PhoneUi.ROW;
            String number = contact.getString("number");
            ui.small(Component.literal("☎ " + (number.isEmpty() ? "—" : number)), ui.x + 30, oy + 6, PhoneUi.SUB);
            if (type != 0) {
                ui.button(ui.right() - 56, oy + 2, 50, 14, Component.translatable(LCPhoneLang.UI_HIDE), 0xFFE6E8ED, PhoneUi.BAD,
                        () -> {
                            ClientPhone.send(PhoneActionPayload.Action.CONTACT_HIDE, key);
                            expanded = "";
                        });
            }
        }
        return cy + height;
    }

    static void roundIcon(PhoneUi ui, int x, int y, int color, String glyph, Runnable action) {
        boolean hover = ui.hover(x, y, 16, 16);
        ui.round(x, y, 16, 16, 8, hover ? PhoneUi.brighten(color) : color);
        ui.center(glyph, x + 8, y + 4, 0xFFFFFFFF);
        ui.hit(x, y, 16, 16, action);
    }

    private void call(String key) {
        ClientPhone.send(PhoneActionPayload.Action.CALL, key);
    }

    private void recents(PhoneUi ui, int y, int accent) {
        CompoundTag data = ClientPhone.channel("calls");
        if (data == null) {
            ui.loading(y);
            return;
        }
        List<CompoundTag> calls = ClientPhone.list(data, "calls");
        if (calls.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_NO_CALLS));
            return;
        }
        int top = ui.beginScroll("calls", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (int i = calls.size() - 1; i >= 0; i--) {
            CompoundTag call = calls.get(i);
            String key = call.getString("key");
            int type = call.getInt("type");
            boolean hover = ui.hover(ui.x, cy, ui.w, PhoneUi.ROW);
            ui.fill(ui.x, cy, ui.w, PhoneUi.ROW, hover ? 0xFFF7F8FA : PhoneUi.CARD);
            ui.fill(ui.x + 26, cy + PhoneUi.ROW - 1, ui.w - 26, 1, PhoneUi.LINE);
            boolean missed = type >= 2;
            ui.text(type == 0 ? "↗" : missed ? "↙" : "↘", ui.x + 9, cy + 9, missed ? PhoneUi.BAD : type == 0 ? PhoneUi.BLUE : PhoneUi.GOOD);
            ui.line(ClientPhone.text(call, "name"), ui.x + 26, cy + 4, ui.w - 70, missed ? PhoneUi.BAD : PhoneUi.TEXT);
            Component sub = missed ? Component.translatable(LCPhoneLang.UI_CALL_MISSED)
                    : Component.translatable(type == 0 ? LCPhoneLang.UI_CALL_OUTGOING : LCPhoneLang.UI_CALL_INCOMING_SHORT)
                    .append(call.getInt("seconds") > 0 ? " · " + PhoneUi.duration(call.getInt("seconds")) : "");
            ui.small(sub, ui.x + 26, cy + 15, PhoneUi.SUB);
            Component ago = PhoneUi.ago(call.getLong("time"));
            ui.small(ago, ui.right() - 6 - Math.round(ui.font.width(ago) * 0.75F), cy + 6, PhoneUi.SUB);
            ui.hit(ui.x, cy, ui.w, PhoneUi.ROW, () -> call(key));
            cy += PhoneUi.ROW;
        }
        ui.endScroll(cy);
    }

    private void keypad(PhoneUi ui, int y, int accent) {
        String shown = dialed.isEmpty() ? "" : dialed;
        ui.bigCenter(shown, ui.x + ui.w / 2, y + 8, 1.6F, PhoneUi.TEXT);
        CompoundTag match = match(dialed);
        if (match != null) {
            ui.center(ClientPhone.text(match, "name"), ui.x + ui.w / 2, y + 26, PhoneUi.SUB);
        }
        int size = Math.min(30, (ui.w - 40) / 3);
        int gap = Math.min(10, (ui.bottom() - y - 60 - size * 5) / 5);
        gap = Math.max(3, gap);
        int gridW = size * 3 + gap * 2;
        int gx = ui.x + (ui.w - gridW) / 2;
        int gy = y + 40;
        for (int i = 0; i < KEYS.length; i++) {
            int kx = gx + (i % 3) * (size + gap);
            int ky = gy + (i / 3) * (size + gap);
            String key = KEYS[i];
            boolean hover = ui.hover(kx, ky, size, size);
            ui.round(kx, ky, size, size, size / 2, hover ? 0xFFD9DCE2 : 0xFFE6E8ED);
            ui.center(key, kx + size / 2, ky + (size - 8) / 2, PhoneUi.TEXT);
            ui.hit(kx, ky, size, size, () -> press(key));
        }
        int cy = gy + 4 * (size + gap);
        int cx = ui.x + ui.w / 2 - size / 2;
        boolean hover = ui.hover(cx, cy, size, size);
        ui.round(cx, cy, size, size, size / 2, hover ? PhoneUi.brighten(accent) : accent);
        ui.center("✆", cx + size / 2, cy + (size - 8) / 2, 0xFFFFFFFF);
        ui.hit(cx, cy, size, size, this::dial);
        if (!dialed.isEmpty()) {
            int dx = cx + size + gap + size / 2 - 6;
            ui.text("⌫", dx, cy + (size - 8) / 2, PhoneUi.SUB);
            ui.hit(dx - 4, cy, 20, size, () -> dialed = dialed.substring(0, dialed.length() - 1));
        }
    }

    private void press(String key) {
        if (dialed.length() < 12) {
            dialed += key;
        }
    }

    private CompoundTag match(String number) {
        if (number.isEmpty()) {
            return null;
        }
        String digits = number.replaceAll("[^0-9]", "");
        for (CompoundTag contact : ClientPhone.list(ClientPhone.channel("contacts"), "contacts")) {
            String other = contact.getString("number").replaceAll("[^0-9]", "");
            if (!other.isEmpty() && other.equals(digits)) {
                return contact;
            }
        }
        return null;
    }

    private void dial() {
        if (dialed.isEmpty()) {
            return;
        }
        CompoundTag match = match(dialed);
        call(match != null ? match.getString("key") : "#" + dialed);
    }

    /** Typing digits on the keyboard while the keypad is shown. */
    boolean typeChar(char c) {
        if (tab == 2 && (Character.isDigit(c) || c == '*' || c == '#')) {
            press(String.valueOf(c));
            return true;
        }
        return false;
    }

    boolean typeKey(int keyCode) {
        if (tab != 2) {
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            dial();
            return true;
        }
        if ((keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) && !dialed.isEmpty()) {
            dialed = dialed.substring(0, dialed.length() - 1);
            return true;
        }
        return false;
    }
}
