package dev.livingcities.phone;

import com.mojang.logging.LogUtils;
import dev.livingcities.data.SchemaVersions;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phones of a world ({@code data/livingcities_phone.dat}, Stage 11): one {@link PhoneProfile} per player UUID and the
 * shared news feed of the city (events and players' achievements).
 */
public final class PhoneSavedData extends SavedData {
    public static final String NAME = "livingcities_phone";
    public static final Factory<PhoneSavedData> FACTORY = new Factory<>(PhoneSavedData::new, PhoneSavedData::load);
    public static final int MAX_NEWS = 80;

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * A post in the News app.
     *
     * @param kind   {@link NewsKind} ordinal
     * @param author player name for achievements and status posts, or empty for city news
     */
    public record NewsPost(int id, long day, long time, int kind, String author, Component text) {
    }

    /** Kinds of news posts. */
    public enum NewsKind {
        CITY,
        WEATHER,
        SALE,
        MARKET,
        ACHIEVEMENT,
        STATUS;

        public static NewsKind byOrdinal(int ordinal) {
            NewsKind[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : CITY;
        }
    }

    private final Map<UUID, PhoneProfile> profiles = new LinkedHashMap<>();
    private final List<NewsPost> news = new ArrayList<>();
    private int nextNewsId = 1;
    private long newsDay = -1L;

    public PhoneSavedData() {
    }

    static PhoneSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PhoneSavedData data = new PhoneSavedData();
        int schema = tag.contains("schema") ? tag.getInt("schema") : 1;
        if (schema > SchemaVersions.PHONE) {
            LOGGER.warn("Phone data uses schema {} from a newer LivingCities version (this version knows {})", schema, SchemaVersions.PHONE);
        }
        for (Tag entry : tag.getList("profiles", Tag.TAG_COMPOUND)) {
            try {
                PhoneProfile profile = PhoneProfile.load((CompoundTag) entry, registries);
                data.profiles.put(profile.owner, profile);
            } catch (RuntimeException e) {
                LOGGER.error("Skipping unreadable phone profile", e);
            }
        }
        for (Tag raw : tag.getList("news", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Component text = Component.Serializer.fromJson(entry.getString("text"), registries);
            data.news.add(new NewsPost(entry.getInt("id"), entry.getLong("day"), entry.getLong("time"), entry.getInt("kind"),
                    entry.getString("author"), text == null ? Component.empty() : text));
        }
        data.nextNewsId = Math.max(1, tag.getInt("nextNews"));
        data.newsDay = tag.contains("newsDay") ? tag.getLong("newsDay") : -1L;
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", SchemaVersions.PHONE);
        ListTag list = new ListTag();
        for (PhoneProfile profile : profiles.values()) {
            if (!profile.isEmpty()) {
                list.add(profile.save(registries));
            }
        }
        tag.put("profiles", list);
        ListTag newsList = new ListTag();
        for (NewsPost post : news) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("id", post.id());
            entry.putLong("day", post.day());
            entry.putLong("time", post.time());
            entry.putInt("kind", post.kind());
            entry.putString("author", post.author());
            entry.putString("text", Component.Serializer.toJson(post.text(), registries));
            newsList.add(entry);
        }
        tag.put("news", newsList);
        tag.putInt("nextNews", nextNewsId);
        tag.putLong("newsDay", newsDay);
        return tag;
    }

    /** Phone data changes all the time (messages, battery-free state), so it is written with every save. */
    @Override
    public boolean isDirty() {
        return !profiles.isEmpty() || !news.isEmpty() || super.isDirty();
    }

    public PhoneProfile profile(UUID owner, String name) {
        PhoneProfile profile = profiles.computeIfAbsent(owner, id -> new PhoneProfile(id, name));
        if (!name.isEmpty() && !name.equals(profile.name)) {
            profile.name = name;
        }
        return profile;
    }

    @Nullable
    public PhoneProfile existing(UUID owner) {
        return profiles.get(owner);
    }

    public Collection<PhoneProfile> profiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    /** Removes the posts of an author (self-test clean-up). */
    void removeNewsBy(String author) {
        news.removeIf(post -> post.author().equals(author));
        setDirty();
    }

    /** Forgets a profile (self-test clean-up). */
    void removeProfile(UUID owner) {
        profiles.remove(owner);
        setDirty();
    }

    /** Whether another player already has this number. */
    boolean numberTaken(String number) {
        for (PhoneProfile profile : profiles.values()) {
            if (number.equals(profile.number)) {
                return true;
            }
        }
        return false;
    }

    NewsPost post(long day, long time, NewsKind kind, String author, Component text) {
        NewsPost post = new NewsPost(nextNewsId++, day, time, kind.ordinal(), author, text);
        news.add(0, post);
        while (news.size() > MAX_NEWS) {
            news.remove(news.size() - 1);
        }
        return post;
    }

    public List<NewsPost> news() {
        return Collections.unmodifiableList(news);
    }

    public int latestNewsId() {
        return news.isEmpty() ? 0 : news.get(0).id();
    }

    long newsDay() {
        return newsDay;
    }

    void setNewsDay(long day) {
        newsDay = day;
    }

    /** Test helper: a copy made by saving and loading again. */
    PhoneSavedData roundTrip(HolderLookup.Provider registries) {
        return load(save(new CompoundTag(), registries), registries);
    }
}
