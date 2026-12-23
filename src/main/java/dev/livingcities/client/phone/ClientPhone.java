package dev.livingcities.client.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.network.s2c.PhoneStatePayload;
import dev.livingcities.phone.PhoneApp;
import dev.livingcities.phone.PhoneTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client copy of the phone data (Stage 11). The server sends every app's data on its own channel when the app opens
 * and when it changes; screens read it from here and rebuild when {@link #revision()} changes. It also drives the
 * parts that live outside the phone screen: the ringtone, notification banners and the taxi ride fade.
 */
public final class ClientPhone {
    /** Call states, as in {@code PhoneCalls}. */
    public static final int CALL_DIALING = 0;
    public static final int CALL_RINGING = 1;
    public static final int CALL_ACTIVE = 2;
    public static final int CALL_ENDED = 3;

    private static final Map<String, CompoundTag> CHANNELS = new HashMap<>();
    private static final Map<String, Long> RECEIVED = new HashMap<>();
    private static final Deque<Notice> NOTICES = new ArrayDeque<>();
    private static final Map<String, Component> PARSED = new LinkedHashMap<>(256, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return size() > 1500;
        }
    };
    private static CompoundTag home = new CompoundTag();
    @Nullable
    private static CompoundTag call;
    private static long callUpdatedAt;
    private static int revision;
    private static int rideTicks;
    private static int rideTotal;
    private static Component rideLabel = Component.empty();
    private static long ticks;

    /** A notification banner. */
    public record Notice(Component title, Component text, int app, String key, long shownAt) {
    }

    private ClientPhone() {
    }

    // ------------------------------------------------------------------------------------------------ receiving

    public static void handle(PhoneStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        CompoundTag data = payload.data();
        revision++;
        switch (payload.channel()) {
            case "open" -> {
                home = data.copy();
                PhoneCamera.stop(false);
                if (minecraft.screen instanceof PhoneScreen screen) {
                    screen.refresh();
                } else if (minecraft.screen == null || data.getBoolean("inCall")) {
                    minecraft.setScreen(new PhoneScreen(data.getBoolean("inCall") && call != null));
                }
            }
            case "home" -> home = data.copy();
            case "badges" -> home.put("badges", data.copy());
            case "settings" -> {
                CHANNELS.put("settings", data.copy());
                CompoundTag settings = home.getCompound("settings");
                for (String key : List.of("wallpaper", "ringtone", "language", "notifications", "sounds", "photo")) {
                    Tag value = data.get(key);
                    if (value != null) {
                        settings.put(key, value.copy());
                    }
                }
                home.put("settings", settings);
                home.putInt("case", data.getInt("case"));
                home.putInt("charge", data.getInt("charge"));
            }
            case "call" -> onCall(minecraft, data);
            case "notify" -> {
                Notice notice = new Notice(text(data, "title"), text(data, "text"), data.getInt("app"), data.getString("key"), ticks);
                NOTICES.addLast(notice);
                while (NOTICES.size() > 4) {
                    NOTICES.removeFirst();
                }
                if (data.getBoolean("sound")) {
                    Ringtones.messageTone();
                }
            }
            case "ride" -> {
                rideTotal = Math.max(1, data.getInt("ticks"));
                rideTicks = rideTotal;
                rideLabel = text(data, "label");
                if (minecraft.screen instanceof PhoneScreen) {
                    minecraft.setScreen(null);
                }
            }
            case "dead" -> {
                Ringtones.stop();
                PhoneCamera.stop(false);
                if (minecraft.screen instanceof PhoneScreen) {
                    minecraft.setScreen(null);
                }
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(Component.translatable(LCPhoneLang.BATTERY_DEAD).withStyle(ChatFormatting.RED), true);
                }
            }
            default -> {
                CHANNELS.put(payload.channel(), data.copy());
                RECEIVED.put(payload.channel(), ticks);
            }
        }
    }

    private static void onCall(Minecraft minecraft, CompoundTag data) {
        CompoundTag old = call;
        call = data.copy();
        callUpdatedAt = ticks;
        int state = data.getInt("state");
        boolean incoming = !data.getBoolean("outgoing");
        if (state == CALL_RINGING && incoming) {
            Ringtones.startRinging(data.getInt("ringtone"));
        } else if (state == CALL_DIALING || (state == CALL_RINGING && !incoming)) {
            Ringtones.startRingback();
        } else {
            Ringtones.stop();
            if (state == CALL_ENDED && (old == null || old.getInt("state") != CALL_ENDED)) {
                Ringtones.hangUpTone();
            }
        }
        if (minecraft.screen instanceof PhoneScreen screen) {
            screen.onCall();
        }
    }

    public static void tick() {
        ticks++;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (rideTicks > 0) {
            rideTicks--;
        }
        while (!NOTICES.isEmpty() && ticks - NOTICES.peekFirst().shownAt() > 100) {
            NOTICES.removeFirst();
        }
        if (call != null && call.getInt("state") == CALL_ENDED && ticks - callUpdatedAt > 60) {
            call = null;
            revision++;
        }
        Ringtones.tick();
        PhoneCamera.tick();
    }

    public static void clear() {
        CHANNELS.clear();
        NOTICES.clear();
        PARSED.clear();
        home = new CompoundTag();
        call = null;
        rideTicks = 0;
        revision++;
        Ringtones.stop();
        PhoneCamera.stop(false);
        PhotoStore.release();
        PhoneLanguage.clear();
    }

    // ------------------------------------------------------------------------------------------------ reading

    public static int revision() {
        return revision;
    }

    public static long ticks() {
        return ticks;
    }

    @Nullable
    public static CompoundTag channel(String name) {
        return CHANNELS.get(name);
    }

    /** Seconds since a channel's data arrived (for countdowns). */
    public static int age(String name) {
        Long at = RECEIVED.get(name);
        return at == null ? 0 : (int) ((ticks - at) / 20L);
    }

    public static void forget(String name) {
        CHANNELS.remove(name);
    }

    public static CompoundTag home() {
        return home;
    }

    public static CompoundTag settings() {
        return home.getCompound("settings");
    }

    public static PhoneTier tier() {
        return PhoneTier.byOrdinal(home.getInt("tier"));
    }

    /** Battery 0–100 %. */
    public static int battery() {
        return home.contains("charge") ? Math.max(0, Math.min(100, (home.getInt("charge") + 5) / 10)) : 100;
    }

    public static int badge(PhoneApp app) {
        return home.getCompound("badges").getInt(app.id());
    }

    @Nullable
    public static CompoundTag call() {
        return call;
    }

    public static boolean ringing() {
        return call != null && call.getInt("state") == CALL_RINGING && !call.getBoolean("outgoing");
    }

    @Nullable
    public static Notice notice() {
        return NOTICES.peekFirst();
    }

    public static void dismissNotice() {
        NOTICES.pollFirst();
    }

    /** 0 → 1 → 0 darkness of the taxi ride fade. */
    public static float rideFade(float partialTick) {
        if (rideTicks <= 0) {
            return 0.0F;
        }
        float t = 1.0F - (rideTicks - partialTick) / rideTotal;
        return t < 0.5F ? Math.min(1.0F, t * 2.6F) : Math.min(1.0F, (1.0F - t) * 2.6F);
    }

    public static Component rideLabel() {
        return rideLabel;
    }

    public static HolderLookup.Provider registries() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null ? minecraft.level.registryAccess() : RegistryAccess.EMPTY;
    }

    /** A component sent as JSON (parsed once and cached). */
    public static Component text(CompoundTag tag, String key) {
        return parse(tag.getString(key));
    }

    public static Component parse(String json) {
        if (json.isEmpty()) {
            return Component.empty();
        }
        Component cached = PARSED.get(json);
        if (cached != null) {
            return cached;
        }
        Component component;
        try {
            component = Component.Serializer.fromJson(json, registries());
        } catch (RuntimeException e) {
            component = Component.literal(json);
        }
        if (component == null) {
            component = Component.empty();
        }
        PARSED.put(json, component);
        return component;
    }

    public static List<CompoundTag> list(@Nullable CompoundTag tag, String key) {
        List<CompoundTag> out = new ArrayList<>();
        if (tag != null) {
            ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                out.add(list.getCompound(i));
            }
        }
        return out;
    }

    public static List<Component> texts(@Nullable CompoundTag tag, String key) {
        List<Component> out = new ArrayList<>();
        if (tag != null) {
            ListTag list = tag.getList(key, Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                out.add(parse(list.getString(i)));
            }
        }
        return out;
    }

    public static ItemStack stack(CompoundTag tag, String key) {
        return tag.contains(key) ? ItemStack.parseOptional(registries(), tag.getCompound(key)) : ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------------------------------------ sending

    public static void send(PhoneActionPayload.Action action) {
        LCNetwork.sendToServer(PhoneActionPayload.of(action));
    }

    public static void send(PhoneActionPayload.Action action, int a) {
        LCNetwork.sendToServer(PhoneActionPayload.of(action, a));
    }

    public static void send(PhoneActionPayload.Action action, String text) {
        LCNetwork.sendToServer(PhoneActionPayload.of(action, text));
    }

    public static void send(PhoneActionPayload.Action action, String text, String extra) {
        LCNetwork.sendToServer(PhoneActionPayload.of(action, text, extra));
    }

    public static void send(PhoneActionPayload.Action action, int a, long amount, String text, String extra) {
        LCNetwork.sendToServer(new PhoneActionPayload(action, a, amount, text, extra));
    }

    /** The phone key: answers a ringing call, otherwise asks the server to open the phone. */
    public static void phoneKey() {
        Minecraft minecraft = Minecraft.getInstance();
        if (PhoneCamera.active()) {
            PhoneCamera.stop(true);
            return;
        }
        if (minecraft.screen instanceof PhoneScreen screen) {
            screen.onClose();
            return;
        }
        if (minecraft.screen != null || minecraft.player == null) {
            return;
        }
        if (ringing()) {
            send(PhoneActionPayload.Action.CALL_ACCEPT);
            minecraft.setScreen(new PhoneScreen(true));
            send(PhoneActionPayload.Action.OPEN);
            return;
        }
        send(PhoneActionPayload.Action.OPEN);
    }
}
