package dev.livingcities.client.phone;

import dev.livingcities.client.LCKeyMappings;
import dev.livingcities.client.screen.FeedbackReceiver;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import dev.livingcities.phone.PhoneCase;
import dev.livingcities.phone.PhoneTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The smartphone screen (Stage 11): a phone in the middle of the screen with a status bar, the home screen with app
 * icons and the apps. Apps open with a zoom from their icon, pages inside an app slide in, the bar at the bottom goes
 * home. Everything is drawn by {@link PhoneView}s in immediate mode through {@link PhoneUi}.
 */
public class PhoneScreen extends Screen implements FeedbackReceiver {
    private static final long OPEN_MS = 220L;
    private static final long APP_MS = 200L;
    private static final long SLIDE_MS = 180L;
    private static final int STATUS = 12;
    private static final int HOME_BAR = 10;

    private enum Anim { NONE, ZOOM_IN, ZOOM_OUT, PUSH, POP }

    private final List<PhoneView> stack = new ArrayList<>();
    private final List<PhoneUi.Hit> hits = new ArrayList<>();
    private final List<PhoneUi.Area> areas = new ArrayList<>();
    private final List<PhoneUi.Field> fields = new ArrayList<>();
    private long openedAt;
    private long closingAt = -1L;
    private Anim anim = Anim.NONE;
    private long animAt;
    @Nullable
    private PhoneView animOther;
    private int[] animRect = new int[4];
    private int animColor;
    @Nullable
    private EditBox focused;
    private Component toast = Component.empty();
    private boolean toastGood;
    private long toastAt = -10_000L;
    private boolean keepViewer;
    private int layer;
    private PhoneApp sentApp;
    @Nullable
    private PhoneApp startApp;
    private boolean startInCall;
    /** Screen rectangle of the phone display (this frame). */
    int sx;
    int sy;
    int sw;
    int sh;

    public PhoneScreen(boolean inCall) {
        super(Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_TITLE));
        this.startInCall = inCall;
    }

    public PhoneScreen(PhoneApp app) {
        super(Component.translatable(dev.livingcities.lang.LCPhoneLang.UI_TITLE));
        this.startApp = app;
    }

    @Override
    protected void init() {
        if (stack.isEmpty()) {
            openedAt = System.currentTimeMillis();
            stack.add(new HomeView(this));
            sentApp = PhoneApp.HOME;
            if (startApp != null && startApp != PhoneApp.HOME) {
                PhoneView view = create(startApp);
                if (view != null) {
                    stack.add(view);
                }
            }
            if (startInCall && ClientPhone.call() != null) {
                stack.add(new CallView(this));
            }
            sendApp();
            top().shown();
        }
    }

    // ------------------------------------------------------------------------------------------------ navigation

    PhoneView top() {
        return stack.get(stack.size() - 1);
    }

    boolean animating() {
        return anim != Anim.NONE || closingAt >= 0 || System.currentTimeMillis() - openedAt < OPEN_MS;
    }

    @Nullable
    PhoneView create(PhoneApp app) {
        return switch (app) {
            case HOME -> null;
            case PHONE -> new ContactsView(this);
            case MESSAGES -> new MessagesView(this);
            case BANK -> new BankView(this);
            case SHOP -> new ShopView(this);
            case HOMES -> new HomesView(this);
            case JOBS -> new JobsView(this);
            case MAP -> new MapView(this);
            case BUSINESS -> new BusinessView(this);
            case NEWS -> new NewsView(this);
            case CAMERA -> null;
            case GALLERY -> new GalleryView(this);
            case SETTINGS -> new SettingsView(this);
        };
    }

    /** Opens an app from its icon. */
    public void openApp(PhoneApp app, int x, int y, int size) {
        if (animating()) {
            return;
        }
        if (app == PhoneApp.CAMERA) {
            keepViewer = true;
            PhoneCamera.start();
            return;
        }
        PhoneView view = create(app);
        if (view == null) {
            return;
        }
        while (stack.size() > 1) {
            stack.remove(stack.size() - 1);
        }
        unfocus();
        animOther = top();
        stack.add(view);
        anim = Anim.ZOOM_IN;
        animAt = System.currentTimeMillis();
        animRect = new int[]{x, y, size, size};
        animColor = view.background();
        sendApp();
        view.shown();
    }

    /** Opens a page inside the current app. */
    public void push(PhoneView view) {
        unfocus();
        animOther = top();
        stack.add(view);
        anim = Anim.PUSH;
        animAt = System.currentTimeMillis();
        sendApp();
        view.shown();
    }

    public void back() {
        if (animating()) {
            return;
        }
        if (top().back()) {
            return;
        }
        if (stack.size() <= 1) {
            onClose();
            return;
        }
        unfocus();
        PhoneView leaving = stack.remove(stack.size() - 1);
        animOther = leaving;
        boolean toHome = stack.size() == 1;
        anim = toHome ? Anim.ZOOM_OUT : Anim.POP;
        animAt = System.currentTimeMillis();
        animColor = leaving.background();
        if (toHome) {
            animRect = ((HomeView) stack.get(0)).iconRect(leaving.app(), sx, sy, sw, sh);
        }
        sendApp();
        top().shown();
    }

    public void goHome() {
        if (animating() || stack.size() <= 1) {
            return;
        }
        PhoneApp app = stack.get(1).app();
        PhoneView leaving = top();
        while (stack.size() > 1) {
            stack.remove(stack.size() - 1);
        }
        unfocus();
        animOther = leaving;
        anim = Anim.ZOOM_OUT;
        animAt = System.currentTimeMillis();
        animColor = leaving.background();
        animRect = ((HomeView) stack.get(0)).iconRect(app, sx, sy, sw, sh);
        sendApp();
    }

    /** Removes a page without animation (an ended call). */
    void remove(PhoneView view) {
        if (stack.size() > 1 && stack.contains(view)) {
            boolean wasTop = top() == view;
            stack.remove(view);
            if (animOther == view) {
                anim = Anim.NONE;
                animOther = null;
            }
            if (wasTop) {
                sendApp();
                top().shown();
            }
        }
    }

    private void sendApp() {
        PhoneApp app = top().app();
        if (app != sentApp || app != PhoneApp.HOME) {
            sentApp = app;
            ClientPhone.send(PhoneActionPayload.Action.APP, app.ordinal());
        }
    }

    /** New "open" data while the screen is open. */
    void refresh() {
        if (ClientPhone.call() != null) {
            onCall();
        }
    }

    /** A call changed: show the call page. */
    void onCall() {
        CompoundTag call = ClientPhone.call();
        if (call == null) {
            return;
        }
        int state = call.getInt("state");
        if (state != ClientPhone.CALL_ENDED && !(top() instanceof CallView)) {
            stack.removeIf(view -> view instanceof CallView);
            push(new CallView(this));
        }
    }

    public void openThread(String key) {
        if (!(top() instanceof MessagesView) && !(top() instanceof ThreadView)) {
            while (stack.size() > 1) {
                stack.remove(stack.size() - 1);
            }
            stack.add(new MessagesView(this));
        }
        if (top() instanceof ThreadView thread && thread.key().equals(key)) {
            return;
        }
        push(new ThreadView(this, key));
    }

    void openFromNotice(ClientPhone.Notice notice) {
        PhoneApp app = PhoneApp.byOrdinal(notice.app());
        ClientPhone.dismissNotice();
        if (app == PhoneApp.MESSAGES && !notice.key().isEmpty()) {
            openThread(notice.key());
            return;
        }
        if (app == PhoneApp.HOME || top().app() == app) {
            return;
        }
        PhoneView view = create(app);
        if (view != null) {
            while (stack.size() > 1) {
                stack.remove(stack.size() - 1);
            }
            push(view);
        }
    }

    /** Leaves the screen without telling the server the phone was put away (Camera). */
    void keepViewer() {
        keepViewer = true;
    }

    // ------------------------------------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float open = openProgress();
        int alpha = Math.round(0x70 * open);
        g.fillGradient(0, 0, width, height, alpha << 24, (alpha + 0x10) << 24);
    }

    private float openProgress() {
        long now = System.currentTimeMillis();
        if (closingAt >= 0) {
            return 1.0F - Mth.clamp((now - closingAt) / (float) OPEN_MS, 0.0F, 1.0F);
        }
        return Mth.clamp((now - openedAt) / (float) OPEN_MS, 0.0F, 1.0F);
    }

    private static float ease(float t) {
        float u = 1.0F - t;
        return 1.0F - u * u * u;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (closingAt >= 0 && System.currentTimeMillis() - closingAt > OPEN_MS) {
            minecraft.setScreen(null);
            return;
        }
        PhoneLanguage.push();
        try {
            renderBackground(g, mouseX, mouseY, partialTick);
            draw(g, mouseX, mouseY);
        } finally {
            PhoneLanguage.pop();
        }
    }

    private void draw(GuiGraphics g, int mouseX, int mouseY) {
        hits.clear();
        areas.clear();
        fields.clear();
        int ph = Math.min(height - 16, 340);
        int pw = Math.min(width - 10, Math.max(Math.round(ph * 0.5F), Math.min(150, ph)));
        float open = ease(openProgress());
        int px = (width - pw) / 2;
        int py = (height - ph) / 2 + Math.round((1.0F - open) * (height - (height - ph) / 2.0F));
        PhoneTier tier = ClientPhone.tier();
        PhoneCase phoneCase = PhoneCase.byOrdinal(ClientPhone.home().getInt("case"));
        if (!ClientPhone.home().contains("case")) {
            phoneCase = null;
        }
        // Body: case rim, frame, display.
        int frame = tier.frame();
        if (phoneCase != null) {
            PhoneUi.roundRect(g, px - 3, py - 3, pw + 6, ph + 6, 17, phoneCase.color());
            PhoneUi.roundRect(g, px - 3, py + 40, 2, 20, 1, PhoneUi.brighten(phoneCase.color()));
        } else {
            PhoneUi.roundRect(g, px + pw, py + 50, 2, 24, 1, PhoneUi.brighten(frame));
            PhoneUi.roundRect(g, px - 2, py + 44, 2, 16, 1, PhoneUi.brighten(frame));
        }
        PhoneUi.roundRect(g, px, py, pw, ph, 14, frame);
        int bezel = tier == PhoneTier.LITE ? 6 : 4;
        int topBezel = tier == PhoneTier.LITE ? 14 : bezel;
        int bottomBezel = tier == PhoneTier.LITE ? 14 : bezel;
        sx = px + bezel;
        sy = py + topBezel;
        sw = pw - bezel * 2;
        sh = ph - topBezel - bottomBezel;
        if (tier == PhoneTier.LITE) {
            PhoneUi.roundRect(g, px + pw / 2 - 12, py + 6, 24, 3, 1, 0xFF15171A);
            PhoneUi.roundRect(g, px + pw / 2 - 5, py + ph - 11, 10, 8, 3, PhoneUi.brighten(frame));
        }
        g.fill(sx, sy, sx + sw, sy + sh, 0xFF000000);

        boolean interactive = !animating();
        PhoneUi ui = new PhoneUi(this, g, font, mouseX, mouseY, hits, areas, fields);
        ui.interactive = interactive;
        ui.pushClip(sx, sy, sx + sw, sy + sh);
        long now = System.currentTimeMillis();
        PhoneView current = top();
        switch (anim) {
            case NONE -> renderView(ui, current, 0, 1.0F);
            case ZOOM_IN, ZOOM_OUT -> {
                float t = Mth.clamp((now - animAt) / (float) APP_MS, 0.0F, 1.0F);
                float e = ease(t);
                PhoneView home = stack.get(0);
                renderView(ui, home, 0, 1.0F);
                float k = anim == Anim.ZOOM_IN ? e : 1.0F - e;
                int rx = Math.round(Mth.lerp(k, animRect[0], sx));
                int ry = Math.round(Mth.lerp(k, animRect[1], sy));
                int rw = Math.round(Mth.lerp(k, animRect[2], sw));
                int rh = Math.round(Mth.lerp(k, animRect[3], sh));
                PhoneUi.roundRect(g, rx, ry, rw, rh, Math.round(Mth.lerp(k, 6, 0)), animColor);
                if (anim == Anim.ZOOM_IN && t > 0.7F) {
                    renderView(ui, current, 0, 1.0F);
                }
                if (t >= 1.0F) {
                    anim = Anim.NONE;
                    animOther = null;
                }
            }
            case PUSH, POP -> {
                float t = Mth.clamp((now - animAt) / (float) SLIDE_MS, 0.0F, 1.0F);
                float e = ease(t);
                PhoneView other = animOther == null ? current : animOther;
                if (anim == Anim.PUSH) {
                    renderView(ui, other, -Math.round(e * sw * 0.3F), 1.0F);
                    g.fill(sx, sy, sx + sw, sy + sh, Math.round(e * 0x40) << 24);
                    renderView(ui, current, Math.round((1.0F - e) * sw), 1.0F);
                } else {
                    renderView(ui, current, -Math.round((1.0F - e) * sw * 0.3F), 1.0F);
                    g.fill(sx, sy, sx + sw, sy + sh, Math.round((1.0F - e) * 0x40) << 24);
                    renderView(ui, other, Math.round(e * sw), 1.0F);
                }
                if (t >= 1.0F) {
                    anim = Anim.NONE;
                    animOther = null;
                }
            }
        }
        boolean light = current.darkBackground() || current instanceof HomeView && anim == Anim.NONE;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 900.0F);
        statusBar(ui, light);
        homeBar(ui, light);
        notice(ui);
        toast(ui);
        ui.popClip();
        cornerMask(g, sx, sy, sw, sh, tier == PhoneTier.LITE ? 3 : 10, frame);
        if (tier != PhoneTier.LITE) {
            // Front camera.
            if (tier == PhoneTier.PRO) {
                PhoneUi.roundRect(g, sx + sw / 2 - 14, sy + 2, 28, 8, 4, 0xFF000000);
            } else {
                PhoneUi.roundRect(g, sx + sw / 2 - 3, sy + 3, 6, 6, 3, 0xFF000000);
            }
        }
        g.pose().popPose();
        layer = 0;
    }

    private void renderView(PhoneUi ui, PhoneView view, int offset, float alpha) {
        // Each page draws above the one before (item icons have depth).
        ui.g.pose().pushPose();
        ui.g.pose().translate(0.0F, 0.0F, layer++ * 250.0F);
        try {
            renderPage(ui, view, offset);
        } finally {
            ui.g.pose().popPose();
        }
    }

    private void renderPage(PhoneUi ui, PhoneView view, int offset) {
        ui.view = view;
        ui.x = sx + offset;
        ui.y = sy + STATUS;
        ui.w = sw;
        ui.h = sh - STATUS - HOME_BAR;
        boolean interactive = ui.interactive;
        if (offset != 0) {
            ui.interactive = false;
        }
        if (view instanceof HomeView) {
            ui.y = sy;
            ui.h = sh;
            view.render(ui);
        } else {
            ui.g.fill(ui.x, sy, ui.x + sw, sy + sh, view.background());
            if (!view.darkBackground()) {
                ui.g.fill(ui.x, sy, ui.x + sw, sy + STATUS, PhoneUi.CARD);
            }
            view.render(ui);
        }
        ui.interactive = interactive;
    }

    private void statusBar(PhoneUi ui, boolean light) {
        int color = light ? 0xFFFFFFFF : PhoneUi.TEXT;
        String clock = clock();
        ui.text(clock, sx + 8, sy + 2, color);
        int battery = ClientPhone.battery();
        int bx = sx + sw - 22;
        int by = sy + 3;
        ui.g.fill(bx, by, bx + 14, by + 7, color);
        ui.g.fill(bx + 1, by + 1, bx + 13, by + 6, light ? 0xFF000000 : 0xFFFFFFFF);
        ui.g.fill(bx + 14, by + 2, bx + 15, by + 5, color);
        int fill = Math.max(1, Math.round(11 * battery / 100.0F));
        int level = battery <= 15 ? PhoneUi.BAD : battery <= 30 ? 0xFFE8A33A : light ? 0xFFFFFFFF : PhoneUi.TEXT;
        ui.g.fill(bx + 2, by + 2, bx + 1 + fill, by + 5, level);
        String percent = battery + "%";
        ui.smallCenter(percent, bx - 10, by + 1, color);
        // Signal bars.
        int gx = bx - 33;
        for (int i = 0; i < 4; i++) {
            ui.g.fill(gx + i * 3, by + 6 - (i + 1) * 2 + 1, gx + i * 3 + 2, by + 7, color);
        }
    }

    private String clock() {
        if (minecraft == null || minecraft.level == null) {
            return "--:--";
        }
        long time = Math.floorMod(minecraft.level.getDayTime(), 24000L);
        int hour = (int) ((time / 1000L + 6L) % 24L);
        int minute = (int) (time % 1000L * 60L / 1000L);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute);
    }

    private void homeBar(PhoneUi ui, boolean light) {
        int bw = Math.min(50, sw / 3);
        int bx = sx + (sw - bw) / 2;
        int by = sy + sh - 6;
        boolean hover = ui.hover(sx + sw / 4, sy + sh - HOME_BAR, sw / 2, HOME_BAR);
        int color = light ? 0xDDFFFFFF : 0xFF2A2D33;
        if (!(top() instanceof HomeView) && !top().darkBackground()) {
            ui.g.fill(sx, sy + sh - HOME_BAR, sx + sw, sy + sh, PhoneUi.CARD);
        }
        PhoneUi.roundRect(ui.g, bx, by + (hover ? -1 : 0), bw, 3, 1, color);
        ui.hit(sx + sw / 4, sy + sh - HOME_BAR, sw / 2, HOME_BAR, this::goHome);
    }

    private void notice(PhoneUi ui) {
        ClientPhone.Notice notice = ClientPhone.notice();
        if (notice == null) {
            return;
        }
        long age = ClientPhone.ticks() - notice.shownAt();
        float slide = Mth.clamp(age / 5.0F, 0.0F, 1.0F);
        if (age > 90) {
            slide = Mth.clamp((100 - age) / 10.0F, 0.0F, 1.0F);
        }
        int nh = 30;
        int nx = sx + 4;
        int ny = sy + 14 - Math.round((1.0F - ease(slide)) * (nh + 16));
        int nw = sw - 8;
        PhoneUi.roundRect(ui.g, nx, ny, nw, nh, 7, 0xF2FFFFFF);
        ui.line(notice.title(), nx + 6, ny + 5, nw - 12, PhoneUi.TEXT);
        ui.line(notice.text(), nx + 6, ny + 16, nw - 12, PhoneUi.SUB);
        ui.hit(nx, ny, nw, nh, () -> openFromNotice(notice));
    }

    private void toast(PhoneUi ui) {
        long age = System.currentTimeMillis() - toastAt;
        if (age > 3500L || toast.getString().isEmpty()) {
            return;
        }
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(toast, sw - 24);
        int th = lines.size() * 10 + 8;
        int ty = sy + sh - HOME_BAR - th - 8;
        PhoneUi.roundRect(ui.g, sx + 6, ty, sw - 12, th, 6, toastGood ? 0xEE1F7A47 : 0xEEB23A3A);
        for (int i = 0; i < lines.size(); i++) {
            ui.g.drawString(font, lines.get(i), sx + 12, ty + 4 + i * 10, 0xFFFFFFFF, false);
        }
        ui.hit(sx + 6, ty, sw - 12, th, () -> toastAt = -10_000L);
    }

    /** Paints the frame colour over the display corners, so they look round. */
    private static void cornerMask(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5D;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0D, r * r - dy * dy)));
            if (inset > 0) {
                g.fill(x, y + i, x + inset, y + i + 1, color);
                g.fill(x + w - inset, y + i, x + w, y + i + 1, color);
                g.fill(x, y + h - i - 1, x + inset, y + h - i, color);
                g.fill(x + w - inset, y + h - i - 1, x + w, y + h - i, color);
            }
        }
    }

    /** The wallpaper texture: a photo from the gallery or one of the built-in pictures. */
    static void wallpaper(PhoneUi ui, int x, int y, int w, int h) {
        CompoundTag settings = ClientPhone.settings();
        String photo = settings.getString("photo");
        if (!photo.isEmpty()) {
            PhotoStore.Photo texture = PhotoStore.texture(photo);
            if (texture != null) {
                // Cover: crop the photo to the display's shape.
                float scale = Math.max(w / (float) texture.width(), h / (float) texture.height());
                int uw = Math.round(w / scale);
                int vh = Math.round(h / scale);
                int u = (texture.width() - uw) / 2;
                int v = (texture.height() - vh) / 2;
                ui.g.blit(texture.texture(), x, y, w, h, u, v, uw, vh, texture.width(), texture.height());
                return;
            }
        }
        int index = Math.floorMod(settings.getInt("wallpaper"), 6);
        ResourceLocation texture = dev.livingcities.LivingCities.id("textures/gui/phone/wallpaper_" + index + ".png");
        ui.g.blit(texture, x, y, w, h, 0.0F, 0.0F, 90, 160, 90, 160);
    }

    // ------------------------------------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (animating()) {
            return true;
        }
        EditBox clicked = null;
        for (PhoneUi.Field field : fields) {
            EditBox box = field.box();
            if (mouseX >= box.getX() - 4 && mouseX < box.getX() + box.getWidth() + 4 && mouseY >= box.getY() - 4
                    && mouseY < box.getY() + 12) {
                clicked = box;
            }
        }
        if (clicked != null) {
            if (focused != clicked) {
                unfocus();
                focused = clicked;
                clicked.setFocused(true);
            }
            clicked.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        unfocus();
        if (button == 1) {
            back();
            return true;
        }
        if (button != 0) {
            return true;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            PhoneUi.Hit hit = hits.get(i);
            if (hit.contains(mouseX, mouseY)) {
                hit.action().run();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (int i = areas.size() - 1; i >= 0; i--) {
            PhoneUi.Area area = areas.get(i);
            if (mouseX >= area.x0() && mouseX < area.x1() && mouseY >= area.y0() && mouseY < area.y1()) {
                PhoneView.Scroll scroll = area.scroll();
                scroll.target = Mth.clamp(scroll.target - (float) scrollY * 24.0F, 0.0F, scroll.max);
                scroll.stick = scroll.target >= scroll.max;
                return true;
            }
        }
        if (top() instanceof MapView map) {
            map.zoom(scrollY);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (top() instanceof MapView map) {
            map.release(mouseX, mouseY);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (top() instanceof MapView map && focused == null) {
            map.drag(dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focused != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                unfocus();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                for (PhoneUi.Field field : fields) {
                    if (field.box() == focused && field.onEnter() != null) {
                        field.onEnter().accept(focused.getValue());
                        return true;
                    }
                }
                unfocus();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_TAB) {
                focusNext();
                return true;
            }
            focused.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (top() instanceof ContactsView contacts && contacts.typeKey(keyCode)) {
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE && stack.size() <= 1) {
                onClose();
            } else {
                back();
            }
            return true;
        }
        if (LCKeyMappings.PHONE.matches(keyCode, scanCode) || minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (focused != null) {
            return focused.charTyped(codePoint, modifiers);
        }
        if (top() instanceof ContactsView contacts) {
            return contacts.typeChar(codePoint);
        }
        return false;
    }

    private void focusNext() {
        if (fields.isEmpty()) {
            return;
        }
        int index = 0;
        for (int i = 0; i < fields.size(); i++) {
            if (fields.get(i).box() == focused) {
                index = (i + 1) % fields.size();
            }
        }
        unfocus();
        focused = fields.get(index).box();
        focused.setFocused(true);
    }

    void unfocus() {
        if (focused != null) {
            focused.setFocused(false);
            focused = null;
        }
    }

    /** Focuses a field of the top view (after it was drawn once). */
    void focus(EditBox box) {
        unfocus();
        focused = box;
        box.setFocused(true);
    }

    @Override
    public void showFeedback(Component message, boolean success) {
        toast = message;
        toastGood = success;
        toastAt = System.currentTimeMillis();
    }

    @Override
    public void onClose() {
        if (closingAt < 0) {
            closingAt = System.currentTimeMillis();
            unfocus();
        }
    }

    @Override
    public void removed() {
        if (!keepViewer) {
            ClientPhone.send(PhoneActionPayload.Action.CLOSE);
        }
        PhotoStore.releaseExcept(ClientPhone.settings().getString("photo"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
