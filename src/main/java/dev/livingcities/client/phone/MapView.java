package dev.livingcities.client.phone;

import com.mojang.math.Axis;
import dev.livingcities.city.PlotType;
import dev.livingcities.client.quest.ClientQuestCache;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Map app (Stage 11): the nearest city with its plots, the player, homes, jobs, pins, friends who share their
 * location and meetups. Drag to move, wheel to zoom, tap a place for a route or a pin. Location sharing with LAN
 * players lives here too.
 */
public final class MapView extends PhoneView {
    private static final int[] MARKER_COLORS = {0xFFD64545, 0xFF8A5CC7, 0xFF2F6FE4, 0xFF1F9D55, 0xFFF08A24};
    private static final String[] MARKER_GLYPHS = {"⌂", "⚒", "⚑", "☺", "♥"};
    private double centerX;
    private double centerZ;
    private boolean follow = true;
    private float scale = 0.6F;
    private int[] area = new int[4];
    private boolean pressed;
    private double pressX;
    private double pressY;
    private double moved;
    @Nullable
    private double[] selected;
    @Nullable
    private CompoundTag selectedMarker;
    private boolean sharing;

    public MapView(PhoneScreen screen) {
        super(screen);
    }

    @Override
    public PhoneApp app() {
        return PhoneApp.MAP;
    }

    @Override
    public boolean back() {
        if (sharing) {
            sharing = false;
            return true;
        }
        if (selected != null || selectedMarker != null) {
            selected = null;
            selectedMarker = null;
            return true;
        }
        return false;
    }

    void zoom(double amount) {
        scale = Mth.clamp(scale * (amount > 0 ? 1.25F : 0.8F), 0.08F, 6.0F);
    }

    void drag(double dx, double dy) {
        if (!pressed) {
            return;
        }
        moved += Math.abs(dx) + Math.abs(dy);
        if (moved > 3.0D) {
            follow = false;
            centerX -= dx / scale;
            centerZ -= dy / scale;
        }
    }

    /** Mouse released over the map: a short press selects the place under it. */
    void release(double mouseX, double mouseY) {
        if (!pressed) {
            return;
        }
        pressed = false;
        if (moved > 3.0D) {
            return;
        }
        CompoundTag data = ClientPhone.channel("map");
        if (data == null) {
            return;
        }
        // A marker under the mouse?
        for (CompoundTag marker : ClientPhone.list(data, "markers")) {
            double sx = toScreenX(marker.getInt("x") + 0.5D);
            double sy = toScreenY(marker.getInt("z") + 0.5D);
            if (Math.abs(sx - mouseX) <= 6 && Math.abs(sy - mouseY) <= 6) {
                selectedMarker = marker;
                selected = null;
                return;
            }
        }
        selectedMarker = null;
        selected = new double[]{centerX + (mouseX - (area[0] + area[2] / 2.0D)) / scale,
                centerZ + (mouseY - (area[1] + area[3] / 2.0D)) / scale};
    }

    private double toScreenX(double x) {
        return area[0] + area[2] / 2.0D + (x - centerX) * scale;
    }

    private double toScreenY(double z) {
        return area[1] + area[3] / 2.0D + (z - centerZ) * scale;
    }

    @Override
    public void render(PhoneUi ui) {
        int accent = PhoneUi.accent(PhoneApp.MAP);
        CompoundTag data = ClientPhone.channel("map");
        Component title = data != null && data.contains("city") ? Component.literal(data.getString("city"))
                : Component.translatable(PhoneApp.MAP.translationKey());
        int y = ui.header(title, accent);
        if (data == null) {
            ui.loading(y);
            return;
        }
        if (sharing) {
            share(ui, y, accent, data);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        double px = minecraft.player != null ? minecraft.player.getX() : data.getInt("x");
        double pz = minecraft.player != null ? minecraft.player.getZ() : data.getInt("z");
        float yaw = minecraft.player != null ? minecraft.player.getYRot() : data.getFloat("yaw");
        if (follow) {
            centerX = px;
            centerZ = pz;
        }
        int panel = selected != null || selectedMarker != null ? 58 : 40;
        area = new int[]{ui.x, y, ui.w, ui.bottom() - panel - y};
        ui.pushClip(area[0], area[1], area[0] + area[2], area[1] + area[3]);
        ui.fill(area[0], area[1], area[2], area[3], 0xFFE4EADF);
        // Faint grid every 16 blocks when zoomed in.
        if (scale >= 1.0F) {
            int step = 16;
            double left = centerX - area[2] / 2.0D / scale;
            double topZ = centerZ - area[3] / 2.0D / scale;
            for (int gx = (int) Math.floor(left / step) * step; toScreenX(gx) < area[0] + area[2]; gx += step) {
                ui.fill((int) toScreenX(gx), area[1], 1, area[3], 0x10000000);
            }
            for (int gz = (int) Math.floor(topZ / step) * step; toScreenY(gz) < area[1] + area[3]; gz += step) {
                ui.fill(area[0], (int) toScreenY(gz), area[2], 1, 0x10000000);
            }
        }
        for (CompoundTag city : ClientPhone.list(data, "cities")) {
            box(ui, city, 0xFFD5D9DE);
        }
        for (CompoundTag plot : ClientPhone.list(data, "plots")) {
            box(ui, plot, plotColor(plot.getInt("type")));
        }
        for (CompoundTag city : ClientPhone.list(data, "cities")) {
            int cx = (int) toScreenX((city.getInt("x0") + city.getInt("x1")) / 2.0D);
            int cy = (int) toScreenY(city.getInt("z0")) - 10;
            ui.center(city.getString("name"), cx, Math.max(area[1] + 2, cy), 0xFF4A5060);
        }
        // Route to the asked place.
        if (minecraft.level != null) {
            ClientQuestCache.Waypoint marker = ClientQuestCache.marker(minecraft.level.getGameTime());
            if (marker != null) {
                dotted(ui, toScreenX(px), toScreenY(pz), toScreenX(marker.pos().getX() + 0.5D), toScreenY(marker.pos().getZ() + 0.5D),
                        ClientQuestCache.isRoute(marker) ? 0xFF2F6FE4 : 0xFFE8A33A);
                int mx = (int) toScreenX(marker.pos().getX() + 0.5D);
                int my = (int) toScreenY(marker.pos().getZ() + 0.5D);
                ui.round(mx - 3, my - 3, 7, 7, 3, 0xFF2F6FE4);
            }
        }
        for (CompoundTag marker : ClientPhone.list(data, "markers")) {
            int type = Math.max(0, Math.min(4, marker.getInt("type")));
            int mx = (int) toScreenX(marker.getInt("x") + 0.5D);
            int my = (int) toScreenY(marker.getInt("z") + 0.5D);
            boolean chosen = marker == selectedMarker || selectedMarker != null && same(marker, selectedMarker);
            ui.round(mx - 5, my - 5, 11, 11, 5, chosen ? 0xFF16181D : 0xFFFFFFFF);
            ui.round(mx - 4, my - 4, 9, 9, 4, MARKER_COLORS[type]);
            ui.smallCenter(MARKER_GLYPHS[type], mx + 1, my - 3, 0xFFFFFFFF);
        }
        if (selected != null) {
            int sx = (int) toScreenX(selected[0]);
            int sy = (int) toScreenY(selected[1]);
            ui.fill(sx - 4, sy, 9, 1, 0xFF16181D);
            ui.fill(sx, sy - 4, 1, 9, 0xFF16181D);
        }
        // The player: an arrow in the facing direction.
        int ax = (int) toScreenX(px);
        int ay = (int) toScreenY(pz);
        ui.round(ax - 5, ay - 5, 11, 11, 5, 0x552F6FE4);
        ui.g.pose().pushPose();
        ui.g.pose().translate(ax + 0.5F, ay + 0.5F, 0.0F);
        float angle = (float) Math.toDegrees(Math.atan2(Mth.cos(yaw * Mth.DEG_TO_RAD), -Mth.sin(yaw * Mth.DEG_TO_RAD)));
        ui.g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        ui.g.drawString(ui.font, "➤", -3, -4, 0xFF1D4FBF, false);
        ui.g.pose().popPose();
        // Press on the map (selection happens on release).
        ui.hit(area[0], area[1], area[2], area[3], () -> {
            pressed = true;
            moved = 0.0D;
            pressX = ui.mouseX;
            pressY = ui.mouseY;
        });
        ui.popClip();
        // Map buttons.
        ContactsView.roundIcon(ui, area[0] + area[2] - 20, area[1] + 4, follow ? PhoneUi.BLUE : 0xFF8A93A3, "◎", () -> follow = true);
        ContactsView.roundIcon(ui, area[0] + area[2] - 20, area[1] + 22, 0xFF8A93A3, "+", () -> zoom(1));
        ContactsView.roundIcon(ui, area[0] + area[2] - 20, area[1] + 40, 0xFF8A93A3, "−", () -> zoom(-1));
        if (!data.getBoolean("overworld")) {
            ui.round(area[0] + 6, area[1] + 6, area[2] - 32, 24, 5, 0xEEFFFFFF);
            ui.wrap(Component.translatable(LCPhoneLang.UI_MAP_OVERWORLD), area[0] + 10, area[1] + 9, area[2] - 40, PhoneUi.BAD);
        }
        panel(ui, ui.bottom() - panel, panel, accent, data);
    }

    private static boolean same(CompoundTag a, CompoundTag b) {
        return a.getInt("type") == b.getInt("type") && a.getInt("x") == b.getInt("x") && a.getInt("z") == b.getInt("z");
    }

    private void panel(PhoneUi ui, int y, int height, int accent, CompoundTag data) {
        ui.fill(ui.x, y, ui.w, height, PhoneUi.CARD);
        ui.fill(ui.x, y, ui.w, 1, PhoneUi.LINE);
        int x = ui.x + 6;
        int w = ui.w - 12;
        int half = (w - 4) / 2;
        if (selectedMarker != null) {
            CompoundTag marker = selectedMarker;
            Component label = ClientPhone.text(marker, "label");
            ui.line(label, x, y + 4, w, PhoneUi.TEXT);
            ui.small(Component.literal(marker.getInt("x") + ", " + marker.getInt("y") + ", " + marker.getInt("z") + "  · "
                    + distance(marker.getInt("x"), marker.getInt("z")) + " m"), x, y + 14, PhoneUi.SUB);
            String target = marker.getInt("x") + " " + marker.getInt("y") + " " + marker.getInt("z");
            int index = marker.getInt("index");
            ui.primary(x, y + 24, index >= 0 ? half : w, Component.translatable(LCPhoneLang.UI_ROUTE), accent,
                    () -> ClientPhone.send(PhoneActionPayload.Action.ROUTE, target, label.getString()));
            if (index >= 0) {
                ui.button(x + half + 4, y + 24, half, 16, Component.translatable(LCPhoneLang.UI_DELETE), 0xFFE6E8ED, PhoneUi.BAD, () -> {
                    ClientPhone.send(PhoneActionPayload.Action.PIN_REMOVE, index);
                    selectedMarker = null;
                });
            }
            return;
        }
        if (selected != null) {
            int sx = (int) Math.floor(selected[0]);
            int sz = (int) Math.floor(selected[1]);
            ui.small(Component.literal(sx + ", " + sz + "  · " + distance(sx, sz) + " m"), x, y + 4, PhoneUi.SUB);
            ui.field("pin", x, y + 13, w, Component.translatable(LCPhoneLang.UI_MAP_PIN_NAME), 32, null);
            String target = sx + " " + sz;
            ui.primary(x, y + 33, half, Component.translatable(LCPhoneLang.UI_ROUTE), accent,
                    () -> ClientPhone.send(PhoneActionPayload.Action.ROUTE, target, fieldValue("pin")));
            ui.secondary(x + half + 4, y + 33, half, Component.translatable(LCPhoneLang.UI_MAP_PIN), () -> {
                ClientPhone.send(PhoneActionPayload.Action.PIN_ADD, target, fieldValue("pin"));
                setField("pin", "");
                selected = null;
            });
            return;
        }
        ui.small(Component.translatable(LCPhoneLang.UI_MAP_HINT), x, y + 4, PhoneUi.SUB);
        ui.secondary(x, y + 18, half, Component.translatable(LCPhoneLang.UI_MAP_PIN_HERE),
                () -> ClientPhone.send(PhoneActionPayload.Action.PIN_ADD, "", ""));
        int shares = ClientPhone.list(data, "sharing").size();
        ui.primary(x + half + 4, y + 18, half, Component.translatable(LCPhoneLang.UI_MAP_SHARE).append(shares > 0 ? " (" + shares + ")" : ""),
                accent, () -> sharing = true);
    }

    private void share(PhoneUi ui, int y, int accent, CompoundTag data) {
        int x = ui.x + 6;
        int w = ui.w - 12;
        int minutes = data.getInt("shareMinutes");
        y += 4;
        y += ui.wrap(Component.translatable(LCPhoneLang.UI_MAP_SHARE_HINT, minutes), x, y, w, PhoneUi.SUB) + 4;
        List<CompoundTag> sharingNow = ClientPhone.list(data, "sharing");
        List<CompoundTag> players = ClientPhone.list(data, "players");
        if (players.isEmpty()) {
            ui.wrap(Component.translatable(LCPhoneLang.UI_MAP_NO_PLAYERS), x, y + 6, w, PhoneUi.SUB);
        }
        for (CompoundTag player : players) {
            String name = player.getString("name");
            String key = player.getString("key");
            CompoundTag active = null;
            for (CompoundTag share : sharingNow) {
                if (ClientPhone.text(share, "name").getString().equals(name)) {
                    active = share;
                }
            }
            ui.fill(ui.x, y, ui.w, 22, PhoneUi.CARD);
            ui.line(Component.literal(name), x, y + 3, w - 70, PhoneUi.TEXT);
            if (active != null) {
                int left = Math.max(0, active.getInt("seconds") - ClientPhone.age("map"));
                ui.small(Component.translatable(LCPhoneLang.UI_MAP_SHARING_LEFT, PhoneUi.duration(left)), x, y + 13, PhoneUi.GOOD);
                ui.button(ui.right() - 62, y + 4, 56, 14, Component.translatable(LCPhoneLang.UI_MAP_STOP), 0xFFE6E8ED, PhoneUi.BAD,
                        () -> ClientPhone.send(PhoneActionPayload.Action.SHARE, 0, 0L, key, ""));
            } else {
                ui.button(ui.right() - 62, y + 4, 56, 14, Component.translatable(LCPhoneLang.UI_MAP_SHARE_BUTTON), accent, 0xFFFFFFFF,
                        () -> ClientPhone.send(PhoneActionPayload.Action.SHARE, minutes, 0L, key, ""));
            }
            y += 23;
        }
    }

    private static int distance(double x, double z) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        return (int) Math.round(Math.sqrt(minecraft.player.distanceToSqr(x + 0.5D, minecraft.player.getY(), z + 0.5D)));
    }

    private void box(PhoneUi ui, CompoundTag tag, int color) {
        int x0 = (int) Math.floor(toScreenX(tag.getInt("x0")));
        int y0 = (int) Math.floor(toScreenY(tag.getInt("z0")));
        int x1 = (int) Math.ceil(toScreenX(tag.getInt("x1") + 1));
        int y1 = (int) Math.ceil(toScreenY(tag.getInt("z1") + 1));
        if (x1 < area[0] || y1 < area[1] || x0 > area[0] + area[2] || y0 > area[1] + area[3]) {
            return;
        }
        ui.g.fill(x0, y0, Math.max(x0 + 1, x1), Math.max(y0 + 1, y1), color);
        if (x1 - x0 > 6 && y1 - y0 > 6) {
            int edge = 0x22000000;
            ui.g.fill(x0, y0, x1, y0 + 1, edge);
            ui.g.fill(x0, y1 - 1, x1, y1, edge);
            ui.g.fill(x0, y0, x0 + 1, y1, edge);
            ui.g.fill(x1 - 1, y0, x1, y1, edge);
        }
    }

    private static void dotted(PhoneUi ui, double x0, double y0, double x1, double y1, int color) {
        double length = Math.hypot(x1 - x0, y1 - y0);
        int steps = (int) Math.min(400, length / 4.0D);
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : i / (double) steps;
            int x = (int) Math.round(Mth.lerp(t, x0, x1));
            int y = (int) Math.round(Mth.lerp(t, y0, y1));
            ui.g.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    private static int plotColor(int ordinal) {
        PlotType[] types = PlotType.values();
        if (ordinal < 0 || ordinal >= types.length) {
            return 0xFFDDDDDD;
        }
        return switch (types[ordinal]) {
            case HOUSE_SMALL, HOUSE_MEDIUM, HOUSE_LARGE -> 0xFFEBD9BB;
            case APARTMENT_BUILDING, SKYSCRAPER -> 0xFFD3CBE3;
            case SHOP, CAFE, HOTEL, GAS_STATION -> 0xFFF6D2A6;
            case BANK, CITY_HALL -> 0xFFBCD2F0;
            case SCHOOL -> 0xFFF2E59E;
            case HOSPITAL -> 0xFFF3BDBD;
            case POLICE_STATION -> 0xFFB9C6F2;
            case FIRE_STATION -> 0xFFF2C4A4;
            case JOB_CENTER, REAL_ESTATE_AGENCY -> 0xFFDAC6EE;
            case WAREHOUSE, FACTORY -> 0xFFCACACA;
            case PARK -> 0xFFAFD9A1;
            case SQUARE -> 0xFFE4E2D4;
            case PARKING_LOT -> 0xFFC2C6CB;
        };
    }
}
