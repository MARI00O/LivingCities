package dev.livingcities.client.phone;

import dev.livingcities.client.citizen.CityWardrobe;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Immediate-mode drawing helpers of the phone screen (Stage 11). Views draw themselves every frame and register click
 * areas while drawing; the screen runs the topmost area under the mouse. Scroll lists clip with the scissor.
 */
public final class PhoneUi {
    public static final int BG = 0xFFF2F3F7;
    public static final int CARD = 0xFFFFFFFF;
    public static final int TEXT = 0xFF16181D;
    public static final int SUB = 0xFF6B7280;
    public static final int LINE = 0xFFE3E5EA;
    public static final int GOOD = 0xFF1F9D55;
    public static final int BAD = 0xFFD64545;
    public static final int BLUE = 0xFF2F6FE4;
    public static final int HEADER = 20;
    public static final int ROW = 26;

    /** A click area. */
    record Hit(int x0, int y0, int x1, int y1, Runnable action) {
        boolean contains(double x, double y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }
    }

    /** A scroll area drawn this frame. */
    record Area(PhoneView.Scroll scroll, int x0, int y0, int x1, int y1) {
    }

    /** A text field drawn this frame. */
    record Field(EditBox box, @Nullable Consumer<String> onEnter) {
    }

    public final GuiGraphics g;
    public final Font font;
    public final int mouseX;
    public final int mouseY;
    final PhoneScreen screen;
    final List<Hit> hits;
    final List<Area> areas;
    final List<Field> fields;
    private final Deque<int[]> clips = new ArrayDeque<>();
    PhoneView view;
    boolean interactive;
    /** The app area of the current view. */
    public int x;
    public int y;
    public int w;
    public int h;
    private PhoneView.Scroll scroll;
    private int scrollTop;

    PhoneUi(PhoneScreen screen, GuiGraphics g, Font font, int mouseX, int mouseY, List<Hit> hits, List<Area> areas, List<Field> fields) {
        this.screen = screen;
        this.g = g;
        this.font = font;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.hits = hits;
        this.areas = areas;
        this.fields = fields;
    }

    public PhoneScreen screen() {
        return screen;
    }

    // ------------------------------------------------------------------------------------------------ geometry

    public int right() {
        return x + w;
    }

    public int bottom() {
        return y + h;
    }

    public boolean hover(int x0, int y0, int width, int height) {
        if (!interactive || mouseX < x0 || mouseX >= x0 + width || mouseY < y0 || mouseY >= y0 + height) {
            return false;
        }
        int[] clip = clips.peekLast();
        return clip == null || mouseX >= clip[0] && mouseX < clip[2] && mouseY >= clip[1] && mouseY < clip[3];
    }

    /** Registers a click area (clipped to the current scroll list). */
    public void hit(int x0, int y0, int width, int height, Runnable action) {
        int ax0 = x0;
        int ay0 = y0;
        int ax1 = x0 + width;
        int ay1 = y0 + height;
        int[] clip = clips.peekLast();
        if (clip != null) {
            ax0 = Math.max(ax0, clip[0]);
            ay0 = Math.max(ay0, clip[1]);
            ax1 = Math.min(ax1, clip[2]);
            ay1 = Math.min(ay1, clip[3]);
        }
        if (ax1 > ax0 && ay1 > ay0) {
            hits.add(new Hit(ax0, ay0, ax1, ay1, () -> {
                Ringtones.click();
                action.run();
            }));
        }
    }

    public void pushClip(int x0, int y0, int x1, int y1) {
        int[] parent = clips.peekLast();
        int[] clip = parent == null ? new int[]{x0, y0, x1, y1}
                : new int[]{Math.max(x0, parent[0]), Math.max(y0, parent[1]), Math.min(x1, parent[2]), Math.min(y1, parent[3])};
        clips.addLast(clip);
        g.enableScissor(clip[0], clip[1], Math.max(clip[0], clip[2]), Math.max(clip[1], clip[3]));
    }

    public void popClip() {
        clips.pollLast();
        g.disableScissor();
    }

    // ------------------------------------------------------------------------------------------------ scrolling

    /**
     * Starts a scroll list; returns the Y where its content starts (already moved by the scroll offset). Finish with
     * {@link #endScroll(int)} passing the Y after the last row.
     */
    public int beginScroll(String id, int x0, int y0, int width, int height) {
        PhoneView.Scroll s = view.scroll(id);
        s.height = height;
        s.max = Math.max(0, s.content - height);
        if (s.stick) {
            s.target = s.max;
        }
        s.target = Mth.clamp(s.target, 0.0F, s.max);
        s.pos += (s.target - s.pos) * 0.45F;
        if (Math.abs(s.target - s.pos) < 0.5F) {
            s.pos = s.target;
        }
        areas.add(new Area(s, x0, y0, x0 + width, y0 + height));
        pushClip(x0, y0, x0 + width, y0 + height);
        scroll = s;
        scrollTop = y0;
        s.x1 = x0 + width;
        return y0 - Math.round(s.pos);
    }

    public void endScroll(int endY) {
        PhoneView.Scroll s = scroll;
        popClip();
        if (s == null) {
            return;
        }
        s.content = endY + Math.round(s.pos) - scrollTop;
        if (s.content > s.height) {
            int track = s.height - 4;
            int bar = Math.max(12, track * s.height / s.content);
            int barY = scrollTop + 2 + Math.round((track - bar) * (s.pos / Math.max(1.0F, s.max)));
            g.fill(s.x1 - 3, barY, s.x1 - 1, barY + bar, 0x55000000);
        }
        scroll = null;
    }

    /** Scrolls a list of the current view to its end (chat threads). */
    public void scrollToEnd(String id) {
        PhoneView.Scroll s = view.scroll(id);
        s.target = Float.MAX_VALUE;
        s.stick = true;
    }

    // ------------------------------------------------------------------------------------------------ drawing

    public static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5D;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0D, r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    public void round(int x0, int y0, int width, int height, int r, int color) {
        roundRect(g, x0, y0, width, height, r, color);
    }

    public void fill(int x0, int y0, int width, int height, int color) {
        g.fill(x0, y0, x0 + width, y0 + height, color);
    }

    public static String ellipsize(Font font, Component text, int width) {
        return ellipsize(font, text.getString(), width);
    }

    public static String ellipsize(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    public void text(Component text, int x0, int y0, int color) {
        g.drawString(font, text, x0, y0, color, false);
    }

    public void text(String text, int x0, int y0, int color) {
        g.drawString(font, text, x0, y0, color, false);
    }

    /** One line, cut with "…" to fit. */
    public void line(Component text, int x0, int y0, int width, int color) {
        if (font.width(text) <= width) {
            g.drawString(font, text, x0, y0, color, false);
        } else {
            g.drawString(font, ellipsize(font, text, width), x0, y0, color, false);
        }
    }

    public void center(Component text, int cx, int y0, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y0, color, false);
    }

    public void center(String text, int cx, int y0, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y0, color, false);
    }

    public void rightText(Component text, int x1, int y0, int color) {
        g.drawString(font, text, x1 - font.width(text), y0, color, false);
    }

    public void rightText(String text, int x1, int y0, int color) {
        g.drawString(font, text, x1 - font.width(text), y0, color, false);
    }

    /** Wrapped text; returns the height used. */
    public int wrap(Component text, int x0, int y0, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, Math.max(10, width));
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x0, y0 + i * 10, color, false);
        }
        return lines.size() * 10;
    }

    public int wrapHeight(Component text, int width) {
        return font.split(text, Math.max(10, width)).size() * 10;
    }

    /** Small text (scaled down). */
    public void small(Component text, int x0, int y0, int color) {
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    public void smallCenter(String text, int cx, int y0, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, y0, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    public void big(String text, int x0, int y0, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    public void bigCenter(String text, int cx, int y0, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(cx, y0, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    public void blit(ResourceLocation texture, int x0, int y0, int width, int height, int texWidth, int texHeight) {
        g.blit(texture, x0, y0, width, height, 0.0F, 0.0F, texWidth, texHeight, texWidth, texHeight);
    }

    // ------------------------------------------------------------------------------------------------ widgets

    /** A rounded button; returns its width. */
    public void button(int x0, int y0, int width, int height, Component label, int bg, int fg, Runnable action) {
        boolean hover = hover(x0, y0, width, height);
        round(x0, y0, width, height, Math.min(6, height / 2), hover ? brighten(bg) : bg);
        String text = ellipsize(font, label, width - 4);
        g.drawString(font, text, x0 + (width - font.width(text)) / 2, y0 + (height - 8) / 2, fg, false);
        hit(x0, y0, width, height, action);
    }

    public void primary(int x0, int y0, int width, Component label, int accent, Runnable action) {
        button(x0, y0, width, 16, label, accent, 0xFFFFFFFF, action);
    }

    public void secondary(int x0, int y0, int width, Component label, Runnable action) {
        button(x0, y0, width, 16, label, 0xFFE6E8ED, TEXT, action);
    }

    public void disabled(int x0, int y0, int width, Component label) {
        round(x0, y0, width, 16, 6, 0xFFE9EAEE);
        String text = ellipsize(font, label, width - 4);
        g.drawString(font, text, x0 + (width - font.width(text)) / 2, y0 + 4, 0xFFA8ADB7, false);
    }

    /** The app title bar with a back arrow; returns the Y below it. */
    public int header(Component title, int accent) {
        fill(x, y, w, HEADER, CARD);
        fill(x, y + HEADER - 1, w, 1, LINE);
        boolean hover = hover(x, y, 18, HEADER);
        text("‹", x + 6, y + 6, hover ? accent : SUB);
        hit(x, y, 20, HEADER, screen::back);
        line(title, x + 18, y + 6, w - 24, TEXT);
        return y + HEADER;
    }

    /** A segmented control; returns the Y below it. */
    public int tabs(int y0, int selected, IntConsumer select, int accent, Component... labels) {
        int pad = 4;
        int width = w - pad * 2;
        round(x + pad, y0, width, 14, 5, 0xFFE3E5EA);
        int each = width / labels.length;
        for (int i = 0; i < labels.length; i++) {
            int tx = x + pad + i * each;
            int tw = i == labels.length - 1 ? width - each * i : each;
            if (i == selected) {
                round(tx + 1, y0 + 1, tw - 2, 12, 4, CARD);
            }
            String text = ellipsize(font, labels[i], tw - 4);
            int color = i == selected ? accent : SUB;
            g.drawString(font, text, tx + (tw - font.width(text)) / 2, y0 + 3, color, false);
            final int index = i;
            hit(tx, y0, tw, 14, () -> select.accept(index));
        }
        return y0 + 18;
    }

    /** A text field of the current view. */
    public EditBox field(String id, int x0, int y0, int width, Component hint, int maxLength, @Nullable Consumer<String> onEnter) {
        EditBox box = view.field(id, font, maxLength);
        box.setX(x0 + 4);
        box.setY(y0 + 4);
        box.setWidth(width - 8);
        box.setHint(hint.copy().withColor(0xFF9AA0AA));
        boolean focused = box.isFocused();
        round(x0, y0, width, 16, 5, focused ? 0xFFFFFFFF : 0xFFE9EBEF);
        if (focused) {
            fill(x0 + 3, y0 + 15, width - 6, 1, BLUE);
        }
        box.render(g, mouseX, mouseY, 0.0F);
        fields.add(new Field(box, onEnter));
        return box;
    }

    /** A citizen face, a player head or a coloured circle with the initial. */
    public void avatar(int x0, int y0, int size, @Nullable Long look, int profile, @Nullable UUID player, Component name, int color) {
        ResourceLocation skin = null;
        if (look != null) {
            round(x0 - 1, y0 - 1, size + 2, size + 2, 3, 0xFFFFFFFF);
            CityWardrobe.portrait(g, look, profile, x0, y0, size);
            return;
        } else if (player != null) {
            PlayerInfo info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(player);
            skin = info != null ? info.getSkin().texture() : DefaultPlayerSkin.get(player).texture();
        }
        if (skin != null) {
            round(x0 - 1, y0 - 1, size + 2, size + 2, 3, 0xFFFFFFFF);
            PlayerFaceRenderer.draw(g, skin, x0, y0, size, true, false);
            return;
        }
        round(x0, y0, size, size, size / 2, color);
        String initial = name.getString().isEmpty() ? "?" : name.getString().substring(0, 1).toUpperCase();
        center(initial, x0 + size / 2, y0 + (size - 8) / 2, 0xFFFFFFFF);
    }

    public void badge(int cx, int cy, int count) {
        if (count <= 0) {
            return;
        }
        String text = count > 99 ? "99+" : Integer.toString(count);
        int width = Math.max(9, font.width(text) + 4);
        round(cx - width / 2, cy - 5, width, 10, 5, 0xFFE5484D);
        center(text, cx, cy - 4, 0xFFFFFFFF);
    }

    /** A loading placeholder in the app area. */
    public void loading(int y0) {
        int dots = (int) (System.currentTimeMillis() / 300L % 4L);
        center(Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_LOADING).append(".".repeat(dots)), x + w / 2, y0 + 30, SUB);
    }

    public void empty(int y0, Component text) {
        List<FormattedCharSequence> lines = font.split(text, w - 20);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + (w - font.width(lines.get(i))) / 2, y0 + 30 + i * 10, SUB, false);
        }
    }

    public static int brighten(int color) {
        int a = color >>> 24;
        int r = Math.min(255, ((color >> 16) & 0xFF) + 22);
        int gr = Math.min(255, ((color >> 8) & 0xFF) + 22);
        int b = Math.min(255, (color & 0xFF) + 22);
        if (((color >> 16) & 0xFF) > 220 && ((color >> 8) & 0xFF) > 220) {
            r = Math.max(0, ((color >> 16) & 0xFF) - 18);
            gr = Math.max(0, ((color >> 8) & 0xFF) - 18);
            b = Math.max(0, (color & 0xFF) - 18);
        }
        return a << 24 | r << 16 | gr << 8 | b;
    }

    public static int accent(PhoneApp app) {
        return switch (app) {
            case PHONE -> 0xFF2EAD5B;
            case MESSAGES -> 0xFF34A853;
            case BANK -> 0xFF1F6FB2;
            case SHOP -> 0xFFF08A24;
            case HOMES -> 0xFFC2554B;
            case JOBS -> 0xFF8A5CC7;
            case MAP -> 0xFF2C9C8C;
            case BUSINESS -> 0xFF4A5568;
            case NEWS -> 0xFFD94848;
            case CAMERA -> 0xFF3B3F47;
            case GALLERY -> 0xFFE0A21B;
            case SETTINGS -> 0xFF6B7280;
            case HOME -> 0xFF2F6FE4;
        };
    }

    /** Colour for avatar circles from a key. */
    public static int colorOf(String key) {
        int[] colors = {0xFF5B8DEF, 0xFFE86A5C, 0xFF4CB782, 0xFFF0A23B, 0xFF9B6CE0, 0xFF3BB3C3, 0xFFE0609A};
        return colors[Math.floorMod(key.hashCode(), colors.length)];
    }

    /** "5 min ago" for a game time. */
    public static Component ago(long time) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? time : minecraft.level.getGameTime();
        long minutes = Math.max(0L, (now - time) / 1200L);
        if (minutes < 1L) {
            return Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_AGO_NOW);
        }
        if (minutes < 60L) {
            return Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_AGO_MIN, minutes);
        }
        if (minutes < 60L * 24L) {
            return Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_AGO_HOUR, minutes / 60L);
        }
        return Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_AGO_DAY, minutes / 1440L);
    }

    public static String duration(long seconds) {
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }

    public static String money(long cents) {
        return dev.livingcities.economy.Money.format(cents, dev.livingcities.economy.Money.localStyle());
    }

    public static FormattedCharSequence visual(FormattedText text) {
        return Language.getInstance().getVisualOrder(text);
    }

    public List<FormattedCharSequence> split(Component text, int width) {
        return new ArrayList<>(font.split(text, Math.max(10, width)));
    }
}
