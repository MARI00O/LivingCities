package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * The News app: the city feed (events, weather, sales, the property market), friends' achievements and status posts,
 * newest first, with a field to write a post (Stage 11).
 */
public final class NewsView extends PhoneView {
    /** Post kinds, as in {@code PhoneSavedData.NewsKind}. */
    private static final int KIND_ACHIEVEMENT = 4;
    private static final int KIND_STATUS = 5;
    private static final int[] KIND_COLORS = {0xFFD94848, 0xFF3BA0E0, 0xFFF08A24, 0xFFC2554B, 0xFFE0A21B, 0xFF5B8DEF};
    private static final int MAX_POST = 140;

    public NewsView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.NEWS;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.NEWS);
        int y = ui.header(Component.translatable(PhoneApp.NEWS.translationKey()), accent);
        CompoundTag data = ClientPhone.channel("news");
        if (data == null) {
            ui.loading(y);
            return;
        }
        // The compose field on top, like a social feed.
        int fieldW = ui.w - 34;
        ui.round(ui.x + 4, y + 3, ui.w - 8, 18, 6, PhoneUi.CARD);
        ui.field("post", ui.x + 8, y + 8, fieldW - 4, Component.translatable(LCPhoneLang.UI_NEWS_WRITE), MAX_POST, text -> post());
        ContactsView.roundIcon(ui, ui.right() - 22, y + 4, accent, "➤", this::post);
        y += 25;
        List<CompoundTag> posts = ClientPhone.list(data, "posts");
        if (posts.isEmpty()) {
            ui.empty(y, Component.translatable(LCPhoneLang.UI_NEWS_NONE));
            return;
        }
        int top = ui.beginScroll("posts", ui.x, y, ui.w, ui.bottom() - y);
        int cy = top;
        // Newest first.
        for (int i = posts.size() - 1; i >= 0; i--) {
            cy = post(ui, posts.get(i), cy) + 5;
        }
        ui.endScroll(cy);
    }

    private int post(PhoneUi ui, CompoundTag post, int y) {
        int kind = Math.max(0, Math.min(LCPhoneLang.UI_NEWS_KINDS.length - 1, post.getInt("kind")));
        int color = KIND_COLORS[kind];
        int x = ui.x + 6;
        int w = ui.w - 12;
        String author = post.getString("author");
        boolean personal = (kind == KIND_ACHIEVEMENT || kind == KIND_STATUS) && !author.isEmpty();
        Component text = ClientPhone.text(post, "text");
        int textX = x + (personal ? 26 : 8);
        List<FormattedCharSequence> lines = ui.split(text, x + w - 6 - textX);
        int h = 24 + lines.size() * 10;
        ui.round(x, y, w, h, 6, PhoneUi.CARD);
        ui.round(x, y, 4, h, 2, color);
        if (personal) {
            ui.avatar(x + 7, y + 5, 16, null, 0, null, Component.literal(author), PhoneUi.colorOf(author));
        }
        Component head = personal ? Component.literal(author) : Component.translatable(LCPhoneLang.UI_NEWS_KINDS[kind]);
        ui.line(head, textX, y + 4, x + w - textX - 40, personal ? PhoneUi.TEXT : color);
        Component time = PhoneUi.ago(post.getLong("time"));
        int tw = Math.round(ui.font.width(time) * 0.75F);
        ui.small(time, x + w - 6 - tw, y + 5, PhoneUi.SUB);
        if (personal) {
            ui.small(Component.translatable(LCPhoneLang.UI_NEWS_KINDS[kind]), textX, y + 14, color);
        }
        int ly = y + (personal ? 23 : 15);
        for (FormattedCharSequence line : lines) {
            ui.g.drawString(ui.font, line, textX, ly, PhoneUi.TEXT, false);
            ly += 10;
        }
        if (post.getBoolean("new")) {
            ui.round(x + w - 8, y + h - 8, 4, 4, 2, accent());
        }
        return y + Math.max(h, ly - y + 3);
    }

    private static int accent() {
        return PhoneUi.accent(PhoneApp.NEWS);
    }

    private void post() {
        String text = fieldValue("post").strip();
        if (!text.isEmpty()) {
            ClientPhone.send(PhoneActionPayload.Action.NEWS_POST, text);
            setField("post", "");
        }
    }
}
