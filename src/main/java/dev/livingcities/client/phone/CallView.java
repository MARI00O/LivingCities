package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** A phone call: the caller, the conversation and the choices of the call menu (Stage 11). */
public final class CallView extends PhoneView {
    private CompoundTag last;

    public CallView(PhoneScreen screen) {
        super(screen);
        last = ClientPhone.call();
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.PHONE;
    }

    @Override
    public int background() {
        return 0xFF1B1F27;
    }

    @Override
    public boolean darkBackground() {
        return true;
    }

    @Override
    public boolean back() {
        // Leaving the call page hangs up an active call.
        CompoundTag call = ClientPhone.call();
        if (call != null && call.getInt("state") != ClientPhone.CALL_ENDED) {
            ClientPhone.send(ClientPhone.ringing() ? PhoneActionPayload.Action.CALL_DECLINE : PhoneActionPayload.Action.CALL_END);
        }
        return false;
    }

    @Override
    public void render(PhoneUi ui) {
        CompoundTag call = ClientPhone.call();
        if (call == null) {
            // The call is over (the ended state stays a moment, then the page closes).
            screen.remove(this);
            if (last == null) {
                return;
            }
            call = last;
        }
        boolean updated = last != call;
        last = call;
        ui.g.fillGradient(ui.x, ui.y - 12, ui.right(), ui.bottom() + 10, 0xFF26303F, 0xFF12151B);
        Component name = ClientPhone.text(call, "name");
        int state = call.getInt("state");
        boolean incoming = !call.getBoolean("outgoing");
        int cx = ui.x + ui.w / 2;
        int y = ui.y + 10;
        Long look = call.contains("look") ? call.getLong("look") : null;
        String key = call.getString("key");
        java.util.UUID player = null;
        if (key.startsWith("p:")) {
            try {
                player = java.util.UUID.fromString(key.substring(2));
            } catch (IllegalArgumentException ignored) {
                player = null;
            }
        }
        ui.avatar(cx - 16, y, 32, look, call.getByte("profile"), player, name, PhoneUi.colorOf(key));
        y += 38;
        ui.center(Component.literal(PhoneUi.ellipsize(ui.font, name, ui.w - 12)), cx, y, 0xFFFFFFFF);
        y += 12;
        Component status = switch (state) {
            case ClientPhone.CALL_DIALING -> Component.translatable(LCPhoneLang.UI_CALL_DIALING);
            case ClientPhone.CALL_RINGING -> Component.translatable(incoming ? LCPhoneLang.UI_CALL_INCOMING : LCPhoneLang.UI_CALL_RINGING);
            case ClientPhone.CALL_ACTIVE -> Component.literal(PhoneUi.duration(seconds(call)));
            default -> call.contains("reason") ? ClientPhone.text(call, "reason") : Component.translatable(LCPhoneLang.CALL_ENDED);
        };
        int statusColor = state == ClientPhone.CALL_ENDED ? 0xFFFF8A80 : 0xFFAAB3C2;
        List<FormattedCharSequence> statusLines = ui.font.split(status, ui.w - 16);
        for (FormattedCharSequence line : statusLines) {
            ui.g.drawString(ui.font, line, cx - ui.font.width(line) / 2, y, statusColor, false);
            y += 10;
        }
        y += 4;

        // Bottom: the buttons.
        int buttons = ui.bottom() - 30;
        if (state == ClientPhone.CALL_RINGING && incoming) {
            bigButton(ui, ui.x + ui.w / 4 - 12, buttons, 0xFFE5484D, "✕", () -> ClientPhone.send(PhoneActionPayload.Action.CALL_DECLINE));
            bigButton(ui, ui.x + ui.w * 3 / 4 - 12, buttons, 0xFF2EAD5B, "✆", () -> ClientPhone.send(PhoneActionPayload.Action.CALL_ACCEPT));
        } else if (state != ClientPhone.CALL_ENDED) {
            bigButton(ui, cx - 12, buttons, 0xFFE5484D, "✕", () -> ClientPhone.send(PhoneActionPayload.Action.CALL_END));
        } else {
            ui.button(cx - 40, buttons + 4, 80, 16, Component.translatable(LCPhoneLang.UI_CLOSE), 0xFF3A4150, 0xFFFFFFFF,
                    () -> screen.remove(this));
        }

        // Middle: transcript, then options or the text field of a player call.
        List<Component> options = ClientPhone.texts(call, "options");
        boolean talk = state == ClientPhone.CALL_ACTIVE && call.getBoolean("player");
        int optionsH = state == ClientPhone.CALL_ACTIVE ? (talk ? 22 : options.size() * 18) : 0;
        int listBottom = buttons - 6 - optionsH;
        int top = ui.beginScroll("lines", ui.x, y, ui.w, Math.max(10, listBottom - y));
        int ly = top;
        for (CompoundTag line : ClientPhone.list(call, "lines")) {
            ly = bubble(ui, ClientPhone.text(line, "text"), line.getBoolean("mine"), ly) + 3;
        }
        ui.endScroll(ly);
        if (state == ClientPhone.CALL_ACTIVE && updated) {
            ui.scrollToEnd("lines");
        }
        int oy = listBottom + 2;
        if (talk) {
            ui.field("say", ui.x + 6, oy, ui.w - 12, Component.translatable(LCPhoneLang.UI_CALL_SAY), 200, text -> {
                if (!text.isBlank()) {
                    ClientPhone.send(PhoneActionPayload.Action.CALL_SAY, text.strip());
                    setField("say", "");
                }
            });
        } else if (state == ClientPhone.CALL_ACTIVE) {
            for (int i = 0; i < options.size(); i++) {
                final int index = i;
                ui.button(ui.x + 8, oy, ui.w - 16, 15, options.get(i), 0xFF323A49, 0xFFFFFFFF,
                        () -> ClientPhone.send(PhoneActionPayload.Action.CALL_OPTION, index));
                oy += 18;
            }
        }
    }

    private static int seconds(CompoundTag call) {
        Minecraft minecraft = Minecraft.getInstance();
        long answered = call.getLong("answered");
        if (minecraft.level == null || answered <= 0) {
            return 0;
        }
        return (int) Math.max(0L, (minecraft.level.getGameTime() - answered) / 20L);
    }

    private static int bubble(PhoneUi ui, Component text, boolean mine, int y) {
        int max = ui.w * 3 / 4;
        List<FormattedCharSequence> lines = ui.font.split(text, max - 10);
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, ui.font.width(line));
        }
        int bw = width + 10;
        int bh = lines.size() * 10 + 6;
        int bx = mine ? ui.right() - 6 - bw : ui.x + 6;
        ui.round(bx, y, bw, bh, 5, mine ? 0xFF2F6FE4 : 0xFF333B4A);
        for (int i = 0; i < lines.size(); i++) {
            ui.g.drawString(ui.font, lines.get(i), bx + 5, y + 4 + i * 10, 0xFFFFFFFF, false);
        }
        return y + bh;
    }

    private static void bigButton(PhoneUi ui, int x, int y, int color, String glyph, Runnable action) {
        boolean hover = ui.hover(x, y, 24, 24);
        ui.round(x, y, 24, 24, 12, hover ? PhoneUi.brighten(color) : color);
        ui.center(glyph, x + 12, y + 8, 0xFFFFFFFF);
        ui.hit(x, y, 24, 24, action);
    }
}
