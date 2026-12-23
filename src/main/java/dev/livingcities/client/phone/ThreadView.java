package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** One conversation: bubbles, answers to requests and invitations, the text field (Stage 11). */
public final class ThreadView extends PhoneView {
    /** Message kinds, as in {@code PhoneMessage.Kind}. */
    private static final int KIND_QUEST = 1;
    private static final int KIND_INVITE = 2;
    private static final int KIND_LOCATION = 3;
    private static final int KIND_MONEY = 4;
    private final String key;
    private int lastCount = -1;

    public ThreadView(PhoneScreen screen, String key) {
        super(screen);
        this.key = key;
    }

    public String key() {
        return key;
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.MESSAGES;
    }

    @Override
    public void shown() {
        ClientPhone.send(PhoneActionPayload.Action.THREAD, key);
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.MESSAGES);
        CompoundTag data = ClientPhone.channel("thread");
        if (data != null && !data.getString("key").equals(key)) {
            data = null;
        }
        Component title = data == null ? Component.empty() : ClientPhone.text(data, "title");
        if (data != null && data.getInt("type") == 3) {
            title = title.copy().append(data.getBoolean("online") ? " ●" : "");
        }
        int y = ui.header(title, accent);
        if (data != null && !key.startsWith("s:")) {
            ContactsView.roundIcon(ui, ui.right() - 20, ui.y + 2, PhoneUi.accent(PhoneApp.PHONE), "✆",
                    () -> ClientPhone.send(PhoneActionPayload.Action.CALL, key));
        }
        if (data == null) {
            ui.loading(y);
            return;
        }
        boolean player = data.getInt("type") == 3;
        boolean canWrite = data.getBoolean("canWrite");
        int bottom = ui.bottom();
        if (canWrite) {
            bottom -= 22;
        }
        if (player) {
            bottom -= 18;
        }
        List<CompoundTag> messages = ClientPhone.list(data, "messages");
        if (messages.size() != lastCount) {
            lastCount = messages.size();
            ui.scrollToEnd("messages");
        }
        int top = ui.beginScroll("messages", ui.x, y, ui.w, bottom - y);
        int cy = top + 4;
        for (int i = 0; i < messages.size(); i++) {
            cy = message(ui, messages.get(i), i, cy, accent) + 4;
        }
        ui.endScroll(cy);
        int by = bottom + 2;
        if (player) {
            int half = (ui.w - 18) / 2;
            ui.button(ui.x + 6, by, half, 14, Component.translatable(LCPhoneLang.UI_SHARE_LOCATION), 0xFFE6E8ED, PhoneUi.TEXT,
                    () -> ClientPhone.send(PhoneActionPayload.Action.MSG_SHARE_LOCATION, key));
            if (data.getBoolean("canInvite")) {
                ui.button(ui.x + 12 + half, by, half, 14, Component.translatable(LCPhoneLang.UI_INVITE_HOME), 0xFFE6E8ED, PhoneUi.TEXT,
                        () -> ClientPhone.send(PhoneActionPayload.Action.MSG_INVITE_HOME, key));
            } else {
                ui.disabled(ui.x + 12 + half, by, half, Component.translatable(LCPhoneLang.UI_INVITE_HOME));
            }
            by += 18;
        }
        if (canWrite) {
            int fieldW = ui.w - 34;
            ui.field("text", ui.x + 6, by + 2, fieldW, Component.translatable(LCPhoneLang.UI_TYPE_MESSAGE), 200, text -> send());
            ContactsView.roundIcon(ui, ui.right() - 22, by + 2, accent, "➤", this::send);
        }
    }

    private void send() {
        String text = fieldValue("text").strip();
        if (!text.isEmpty()) {
            ClientPhone.send(PhoneActionPayload.Action.MSG_SEND, key, text);
            setField("text", "");
        }
    }

    private int message(PhoneUi ui, CompoundTag message, int index, int y, int accent) {
        boolean mine = message.getBoolean("mine");
        int kind = message.getInt("kind");
        int state = message.getInt("state");
        Component text = ClientPhone.text(message, "text");
        int max = ui.w * 4 / 5;
        List<FormattedCharSequence> lines = ui.font.split(text, max - 10);
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, ui.font.width(line));
        }
        boolean actionable = !mine && (kind == KIND_QUEST || kind == KIND_INVITE) && state == 0;
        boolean place = message.getBoolean("place");
        int extra = 0;
        if (actionable) {
            extra = 18;
            width = Math.max(width, 110);
        } else if (place) {
            extra = 18;
            width = Math.max(width, 80);
        }
        Component stateText = null;
        if (!mine && (kind == KIND_QUEST || kind == KIND_INVITE) && state > 0) {
            stateText = Component.translatable(LCPhoneLang.UI_MSG_STATES[Math.min(3, state)]);
            extra += 9;
        }
        int bw = Math.min(max, width + 10);
        int bh = lines.size() * 10 + 6 + extra;
        int bx = mine ? ui.right() - 6 - bw : ui.x + 6;
        int color = mine ? accent : kind == KIND_MONEY ? 0xFFDFF3E6 : kind == KIND_QUEST || kind == KIND_INVITE ? 0xFFFFF2D6 : 0xFFE6E8ED;
        ui.round(bx, y, bw, bh, 6, color);
        int textColor = mine ? 0xFFFFFFFF : PhoneUi.TEXT;
        for (int i = 0; i < lines.size(); i++) {
            ui.g.drawString(ui.font, lines.get(i), bx + 5, y + 4 + i * 10, textColor, false);
        }
        int ay = y + 4 + lines.size() * 10;
        if (stateText != null) {
            ui.small(stateText, bx + 5, ay, state == 1 ? PhoneUi.GOOD : PhoneUi.SUB);
            ay += 9;
        }
        if (actionable) {
            int half = (bw - 14) / 2;
            ui.button(bx + 5, ay + 1, half, 13, Component.translatable(LCPhoneLang.UI_ACCEPT), PhoneUi.GOOD, 0xFFFFFFFF,
                    () -> ClientPhone.send(PhoneActionPayload.Action.MSG_ANSWER, index, 1L, key, ""));
            ui.button(bx + 9 + half, ay + 1, half, 13, Component.translatable(LCPhoneLang.UI_DECLINE), 0xFFCBD0D8, PhoneUi.TEXT,
                    () -> ClientPhone.send(PhoneActionPayload.Action.MSG_ANSWER, index, 0L, key, ""));
        } else if (place) {
            ui.button(bx + 5, ay + 1, bw - 10, 13, Component.translatable(LCPhoneLang.UI_SHOW_WAY), mine ? 0x40FFFFFF : PhoneUi.BLUE,
                    0xFFFFFFFF, () -> ClientPhone.send(PhoneActionPayload.Action.MSG_ROUTE, index, 0L, key, ""));
        }
        Component time = PhoneUi.ago(message.getLong("time"));
        if (!mine && kind == KIND_LOCATION) {
            time = Component.literal("⚑ ").append(time);
        }
        int tw = Math.round(ui.font.width(time) * 0.75F);
        ui.small(time, mine ? bx + bw - tw : bx + 2, y + bh + 1, PhoneUi.SUB);
        return y + bh + 9;
    }
}
