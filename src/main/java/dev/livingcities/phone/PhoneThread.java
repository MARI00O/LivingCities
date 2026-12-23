package dev.livingcities.phone;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A conversation in the Messages app. Keys: {@code c:<citizen uuid>} (a citizen), {@code p:<player uuid>} (a LAN player)
 * or {@code s:<service>} (shop, city, bank).
 */
public final class PhoneThread {
    public static final int MAX_MESSAGES = 60;

    final String key;
    Component title;
    final List<PhoneMessage> messages = new ArrayList<>();
    int unread;

    PhoneThread(String key, Component title) {
        this.key = key;
        this.title = title;
    }

    public String key() {
        return key;
    }

    public Component title() {
        return title;
    }

    public List<PhoneMessage> messages() {
        return messages;
    }

    public int unread() {
        return unread;
    }

    public long lastTime() {
        return messages.isEmpty() ? 0L : messages.get(messages.size() - 1).time();
    }

    void add(PhoneMessage message) {
        messages.add(message);
        while (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
        if (!message.outgoing()) {
            unread++;
        }
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", key);
        tag.putString("title", Component.Serializer.toJson(title, registries));
        tag.putInt("unread", unread);
        ListTag list = new ListTag();
        messages.forEach(message -> list.add(message.save(registries)));
        tag.put("messages", list);
        return tag;
    }

    static PhoneThread load(CompoundTag tag, HolderLookup.Provider registries) {
        Component title = Component.Serializer.fromJson(tag.getString("title"), registries);
        PhoneThread thread = new PhoneThread(tag.getString("key"), title == null ? Component.empty() : title);
        thread.unread = tag.getInt("unread");
        for (Tag entry : tag.getList("messages", Tag.TAG_COMPOUND)) {
            thread.messages.add(PhoneMessage.load((CompoundTag) entry, registries));
        }
        return thread;
    }
}
