package dev.livingcities.phone;

import dev.livingcities.citizen.CitizenId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everything one player's phone remembers (Stage 11), kept by the server so it works on any phone item and for LAN
 * guests: the phone number, conversations, call log, hidden contacts, saved map places, location sharing, settings,
 * planned meetings with citizens, online orders on their way and money sent while the player was offline.
 */
public final class PhoneProfile {
    public static final int MAX_CALLS = 40;
    public static final int MAX_PINS = 24;
    public static final int MAX_THREADS = 80;
    public static final int WALLPAPERS = 6;
    public static final int RINGTONES = 5;

    /** A call in the log; {@code type} 0 outgoing, 1 incoming, 2 missed. */
    public record CallEntry(String key, Component name, long time, int type, int seconds) {
    }

    /** A saved map place. */
    public record Pin(String name, BlockPos pos) {
    }

    /**
     * A meeting with a citizen at a place and time (game time window). {@code thread} is the conversation it was agreed
     * in; {@code reminded} is set once the reminder was sent.
     */
    public static final class Meetup {
        final CitizenId citizen;
        final BlockPos pos;
        final long start;
        final long end;
        boolean reminded;

        Meetup(CitizenId citizen, BlockPos pos, long start, long end) {
            this.citizen = citizen;
            this.pos = pos;
            this.start = start;
            this.end = end;
        }

        public CitizenId citizen() {
            return citizen;
        }

        public BlockPos pos() {
            return pos;
        }

        public long start() {
            return start;
        }

        public long end() {
            return end;
        }
    }

    /** Delivery modes of online orders. */
    public static final int DELIVERY_MAILBOX = 0;
    public static final int DELIVERY_COURIER = 1;

    /** An online order on its way. {@code property} is the home whose mailbox receives it (mailbox delivery). */
    public static final class Order {
        final long id;
        final List<ItemStack> items;
        final int mode;
        final String property;
        final long due;
        final long total;
        /** A courier is already walking to the player (not saved: a new one comes after a restart). */
        transient boolean courierOut;

        Order(long id, List<ItemStack> items, int mode, String property, long due, long total) {
            this.id = id;
            this.items = items;
            this.mode = mode;
            this.property = property;
            this.due = due;
            this.total = total;
        }

        public long id() {
            return id;
        }

        public List<ItemStack> items() {
            return items;
        }

        public int mode() {
            return mode;
        }

        public String property() {
            return property;
        }

        public long due() {
            return due;
        }

        public long total() {
            return total;
        }
    }

    final UUID owner;
    String name;
    String number = "";
    final Map<String, PhoneThread> threads = new LinkedHashMap<>();
    final List<CallEntry> calls = new ArrayList<>();
    final Set<String> hidden = new LinkedHashSet<>();
    final List<Pin> pins = new ArrayList<>();
    /** Players who may see this player's live position, until the game time. */
    final Map<UUID, Long> sharingWith = new HashMap<>();
    int wallpaper;
    int ringtone;
    /** Phone interface language: empty = the game language, otherwise {@code en_us} or {@code ru_ru}. */
    String language = "";
    boolean notifications = true;
    boolean sounds = true;
    /** File name of a gallery photo used as the wallpaper (resolved on the client), or empty. */
    String photoWallpaper = "";
    final List<Meetup> meetups = new ArrayList<>();
    final List<Order> orders = new ArrayList<>();
    long nextOrderId = 1L;
    /** Money sent while the player was offline: sender name and amount in cents. */
    final List<Map.Entry<String, Long>> pendingMoney = new ArrayList<>();
    /** Day of the last friendly call per contact key (friendship from calls once a day). */
    final Map<String, Long> callDays = new HashMap<>();
    /** Last day citizens texted this player on their own. */
    long textDay = -1L;
    boolean starterGiven;
    long ambulanceReadyAt;
    /** Id of the newest news post the player has seen. */
    int newsSeen;

    PhoneProfile(UUID owner, String name) {
        this.owner = owner;
        this.name = name;
    }

    public UUID owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public String number() {
        return number;
    }

    public int wallpaper() {
        return wallpaper;
    }

    public int ringtone() {
        return ringtone;
    }

    public String language() {
        return language;
    }

    public boolean notifications() {
        return notifications;
    }

    public boolean sounds() {
        return sounds;
    }

    public String photoWallpaper() {
        return photoWallpaper;
    }

    public List<Pin> pins() {
        return pins;
    }

    public List<CallEntry> calls() {
        return calls;
    }

    public List<Meetup> meetups() {
        return meetups;
    }

    public List<Order> orders() {
        return orders;
    }

    public Set<String> hidden() {
        return hidden;
    }

    public Map<UUID, Long> sharingWith() {
        return sharingWith;
    }

    @Nullable
    public PhoneThread thread(String key) {
        return threads.get(key);
    }

    /** The conversation, created with the title when missing (the title is refreshed otherwise). */
    PhoneThread thread(String key, Component title) {
        PhoneThread thread = threads.computeIfAbsent(key, k -> new PhoneThread(k, title));
        if (!title.getString().isEmpty()) {
            thread.title = title;
        }
        if (threads.size() > MAX_THREADS) {
            threads.values().stream().min(Comparator.comparingLong(PhoneThread::lastTime))
                    .ifPresent(oldest -> threads.remove(oldest.key));
        }
        return thread;
    }

    /** Conversations, the most recent first. */
    public List<PhoneThread> threads() {
        List<PhoneThread> list = new ArrayList<>(threads.values());
        list.sort(Comparator.comparingLong(PhoneThread::lastTime).reversed());
        return list;
    }

    public int unreadMessages() {
        int total = 0;
        for (PhoneThread thread : threads.values()) {
            total += thread.unread;
        }
        return total;
    }

    public int missedCalls() {
        int missed = 0;
        for (CallEntry call : calls) {
            if (call.type() == 2) {
                missed++;
            }
        }
        return missed;
    }

    void logCall(CallEntry entry) {
        calls.add(0, entry);
        while (calls.size() > MAX_CALLS) {
            calls.remove(calls.size() - 1);
        }
    }

    boolean isEmpty() {
        return threads.isEmpty() && calls.isEmpty() && pins.isEmpty() && orders.isEmpty() && pendingMoney.isEmpty()
                && number.isEmpty() && !starterGiven;
    }

    // ------------------------------------------------------------------------------------------------ saving

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", owner);
        tag.putString("name", name);
        tag.putString("number", number);
        ListTag threadList = new ListTag();
        threads.values().forEach(thread -> threadList.add(thread.save(registries)));
        tag.put("threads", threadList);
        ListTag callList = new ListTag();
        for (CallEntry call : calls) {
            CompoundTag entry = new CompoundTag();
            entry.putString("key", call.key());
            entry.putString("name", Component.Serializer.toJson(call.name(), registries));
            entry.putLong("time", call.time());
            entry.putInt("type", call.type());
            entry.putInt("seconds", call.seconds());
            callList.add(entry);
        }
        tag.put("calls", callList);
        ListTag hiddenList = new ListTag();
        hidden.forEach(key -> hiddenList.add(StringTag.valueOf(key)));
        tag.put("hidden", hiddenList);
        ListTag pinList = new ListTag();
        for (Pin pin : pins) {
            CompoundTag entry = new CompoundTag();
            entry.putString("name", pin.name());
            entry.put("pos", NbtUtils.writeBlockPos(pin.pos()));
            pinList.add(entry);
        }
        tag.put("pins", pinList);
        ListTag shareList = new ListTag();
        sharingWith.forEach((player, until) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            entry.putLong("until", until);
            shareList.add(entry);
        });
        tag.put("sharing", shareList);
        CompoundTag settings = new CompoundTag();
        settings.putInt("wallpaper", wallpaper);
        settings.putInt("ringtone", ringtone);
        settings.putString("language", language);
        settings.putBoolean("notifications", notifications);
        settings.putBoolean("sounds", sounds);
        settings.putString("photo", photoWallpaper);
        tag.put("settings", settings);
        ListTag meetupList = new ListTag();
        for (Meetup meetup : meetups) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("citizen", meetup.citizen.uuid());
            entry.put("pos", NbtUtils.writeBlockPos(meetup.pos));
            entry.putLong("start", meetup.start);
            entry.putLong("end", meetup.end);
            entry.putBoolean("reminded", meetup.reminded);
            meetupList.add(entry);
        }
        tag.put("meetups", meetupList);
        ListTag orderList = new ListTag();
        for (Order order : orders) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("id", order.id);
            ListTag items = new ListTag();
            for (ItemStack stack : order.items) {
                if (!stack.isEmpty()) {
                    items.add(stack.save(registries));
                }
            }
            entry.put("items", items);
            entry.putInt("mode", order.mode);
            entry.putString("property", order.property);
            entry.putLong("due", order.due);
            entry.putLong("total", order.total);
            orderList.add(entry);
        }
        tag.put("orders", orderList);
        tag.putLong("nextOrder", nextOrderId);
        ListTag moneyList = new ListTag();
        for (Map.Entry<String, Long> money : pendingMoney) {
            CompoundTag entry = new CompoundTag();
            entry.putString("from", money.getKey());
            entry.putLong("amount", money.getValue());
            moneyList.add(entry);
        }
        tag.put("money", moneyList);
        CompoundTag days = new CompoundTag();
        callDays.forEach(days::putLong);
        tag.put("callDays", days);
        tag.putLong("textDay", textDay);
        tag.putBoolean("starter", starterGiven);
        tag.putLong("ambulance", ambulanceReadyAt);
        tag.putInt("newsSeen", newsSeen);
        return tag;
    }

    static PhoneProfile load(CompoundTag tag, HolderLookup.Provider registries) {
        PhoneProfile profile = new PhoneProfile(tag.getUUID("owner"), tag.getString("name"));
        profile.number = tag.getString("number");
        for (Tag entry : tag.getList("threads", Tag.TAG_COMPOUND)) {
            PhoneThread thread = PhoneThread.load((CompoundTag) entry, registries);
            profile.threads.put(thread.key, thread);
        }
        for (Tag raw : tag.getList("calls", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Component name = Component.Serializer.fromJson(entry.getString("name"), registries);
            profile.calls.add(new CallEntry(entry.getString("key"), name == null ? Component.empty() : name,
                    entry.getLong("time"), entry.getInt("type"), entry.getInt("seconds")));
        }
        for (Tag raw : tag.getList("hidden", Tag.TAG_STRING)) {
            profile.hidden.add(raw.getAsString());
        }
        for (Tag raw : tag.getList("pins", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            NbtUtils.readBlockPos(entry, "pos").ifPresent(pos -> profile.pins.add(new Pin(entry.getString("name"), pos)));
        }
        for (Tag raw : tag.getList("sharing", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            profile.sharingWith.put(entry.getUUID("player"), entry.getLong("until"));
        }
        CompoundTag settings = tag.getCompound("settings");
        profile.wallpaper = Math.floorMod(settings.getInt("wallpaper"), WALLPAPERS);
        profile.ringtone = Math.floorMod(settings.getInt("ringtone"), RINGTONES);
        profile.language = settings.getString("language");
        profile.notifications = !settings.contains("notifications") || settings.getBoolean("notifications");
        profile.sounds = !settings.contains("sounds") || settings.getBoolean("sounds");
        profile.photoWallpaper = settings.getString("photo");
        for (Tag raw : tag.getList("meetups", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            BlockPos pos = NbtUtils.readBlockPos(entry, "pos").orElse(BlockPos.ZERO);
            Meetup meetup = new Meetup(new CitizenId(entry.getUUID("citizen")), pos, entry.getLong("start"), entry.getLong("end"));
            meetup.reminded = entry.getBoolean("reminded");
            profile.meetups.add(meetup);
        }
        for (Tag raw : tag.getList("orders", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            List<ItemStack> items = new ArrayList<>();
            for (Tag item : entry.getList("items", Tag.TAG_COMPOUND)) {
                ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) item);
                if (!stack.isEmpty()) {
                    items.add(stack);
                }
            }
            profile.orders.add(new Order(entry.getLong("id"), items, entry.getInt("mode"), entry.getString("property"),
                    entry.getLong("due"), entry.getLong("total")));
        }
        profile.nextOrderId = Math.max(1L, tag.getLong("nextOrder"));
        for (Tag raw : tag.getList("money", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            profile.pendingMoney.add(Map.entry(entry.getString("from"), entry.getLong("amount")));
        }
        CompoundTag days = tag.getCompound("callDays");
        for (String key : days.getAllKeys()) {
            profile.callDays.put(key, days.getLong(key));
        }
        profile.textDay = tag.contains("textDay") ? tag.getLong("textDay") : -1L;
        profile.starterGiven = tag.getBoolean("starter");
        profile.ambulanceReadyAt = tag.getLong("ambulance");
        profile.newsSeen = tag.getInt("newsSeen");
        return profile;
    }
}
