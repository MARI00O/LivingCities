package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;

/** The Messages app: the list of conversations and a contact picker for a new one (Stage 11). */
public final class MessagesView extends PhoneView {
    private boolean picking;

    public MessagesView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.MESSAGES;
    }

    @Override
    public boolean back() {
        if (picking) {
            picking = false;
            return true;
        }
        return false;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.MESSAGES);
        int y = ui.header(Component.translatable(picking ? LCPhoneLang.UI_NEW_MESSAGE : PhoneApp.MESSAGES.translationKey()), accent);
        if (!picking) {
            ContactsView.roundIcon(ui, ui.right() - 20, ui.y + 2, accent, "✎", () -> {
                picking = true;
                if (ClientPhone.channel("contacts") == null) {
                    // The contact list comes with the Phone app's data.
                    ClientPhone.send(PhoneActionPayload.Action.APP, PhoneApp.PHONE.ordinal());
                    ClientPhone.send(PhoneActionPayload.Action.APP, PhoneApp.MESSAGES.ordinal());
                }
            });
        }
        if (picking) {
            picker(ui, y);
            return;
        }
        CompoundTag data = ClientPhone.channel("threads");
        if (data == null) {
            ui.loading(y);
            return;
        }
        List<CompoundTag> threads = ClientPhone.list(data, "threads");
        threads.sort(Comparator.comparingLong((CompoundTag tag) -> tag.getLong("time")).reversed());
        if (threads.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_NO_MESSAGES));
            return;
        }
        int top = ui.beginScroll("threads", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        int rowH = 30;
        for (CompoundTag thread : threads) {
            String key = thread.getString("key");
            Component title = ClientPhone.text(thread, "title");
            boolean hover = ui.hover(ui.x, cy, ui.w, rowH);
            ui.fill(ui.x, cy, ui.w, rowH, hover ? 0xFFF7F8FA : PhoneUi.CARD);
            ui.fill(ui.x + 32, cy + rowH - 1, ui.w - 32, 1, PhoneUi.LINE);
            Long look = thread.contains("look") ? thread.getLong("look") : null;
            java.util.UUID player = null;
            if (key.startsWith("p:")) {
                try {
                    player = java.util.UUID.fromString(key.substring(2));
                } catch (IllegalArgumentException ignored) {
                    player = null;
                }
            }
            if (key.startsWith("s:")) {
                ui.round(ui.x + 6, cy + 6, 18, 18, 9, key.equals("s:bank") ? PhoneUi.accent(PhoneApp.BANK)
                        : key.equals("s:shop") ? PhoneUi.accent(PhoneApp.SHOP) : PhoneUi.accent(PhoneApp.NEWS));
                ui.center(key.equals("s:bank") ? "$" : key.equals("s:shop") ? "⛟" : "ℹ", ui.x + 15, cy + 11, 0xFFFFFFFF);
            } else {
                ui.avatar(ui.x + 6, cy + 6, 18, look, thread.getByte("profile"), player, title, PhoneUi.colorOf(key));
            }
            int unread = thread.getInt("unread");
            Component ago = PhoneUi.ago(thread.getLong("time"));
            int agoW = Math.round(ui.font.width(ago) * 0.75F);
            ui.line(title, ui.x + 30, cy + 5, ui.w - 40 - agoW, unread > 0 ? PhoneUi.TEXT : PhoneUi.TEXT);
            ui.small(ago, ui.right() - 6 - agoW, cy + 6, PhoneUi.SUB);
            Component last = ClientPhone.text(thread, "last");
            if (thread.getBoolean("lastMine")) {
                last = Component.translatable(LCPhoneLang.UI_YOU, last);
            }
            ui.small(Component.literal(PhoneUi.ellipsize(ui.font, last, Math.round((ui.w - 52) / 0.75F))), ui.x + 30, cy + 17,
                    unread > 0 ? PhoneUi.TEXT : PhoneUi.SUB);
            if (unread > 0) {
                ui.badge(ui.right() - 12, cy + 20, unread);
            } else if (hover) {
                int dx = ui.right() - 14;
                ui.text("×", dx, cy + 15, PhoneUi.BAD);
                ui.hit(dx - 3, cy + 13, 12, 12, () -> ClientPhone.send(PhoneActionPayload.Action.THREAD_DELETE, key));
            }
            ui.hit(ui.x, cy, ui.w, rowH, () -> screen.openThread(key));
            cy += rowH;
        }
        ui.endScroll(cy);
    }

    private void picker(PhoneUi ui, int y) {
        CompoundTag contacts = ClientPhone.channel("contacts");
        if (contacts == null) {
            ui.loading(y);
            return;
        }
        int top = ui.beginScroll("pick", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        for (CompoundTag contact : ClientPhone.list(contacts, "contacts")) {
            if (contact.getInt("type") == 0) {
                continue;
            }
            String key = contact.getString("key");
            Component name = ClientPhone.text(contact, "name");
            boolean hover = ui.hover(ui.x, cy, ui.w, 22);
            ui.fill(ui.x, cy, ui.w, 22, hover ? 0xFFF7F8FA : PhoneUi.CARD);
            ui.fill(ui.x + 28, cy + 21, ui.w - 28, 1, PhoneUi.LINE);
            Long look = contact.contains("look") ? contact.getLong("look") : null;
            java.util.UUID player = contact.hasUUID("player") ? contact.getUUID("player") : null;
            ui.avatar(ui.x + 6, cy + 3, 16, look, contact.getByte("profile"), player, name, PhoneUi.colorOf(key));
            ui.line(name, ui.x + 28, cy + 7, ui.w - 34, PhoneUi.TEXT);
            ui.hit(ui.x, cy, ui.w, 22, () -> {
                picking = false;
                screen.openThread(key);
            });
            cy += 22;
        }
        ui.endScroll(cy);
    }
}
