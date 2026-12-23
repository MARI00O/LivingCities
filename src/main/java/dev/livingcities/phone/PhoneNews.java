package dev.livingcities.phone;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.time.GameCalendar;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The News app (Stage 11): a feed of city events, the weather, sales and the property market, generated every
 * in-game day, plus players' achievements (a home bought, a wedding, a baby, a promotion, a finished quest, a new
 * business) and status posts written by players.
 */
public final class PhoneNews {
    private static final int MAX_POST = 140;
    private static final long POST_COOLDOWN = 200L;
    private static final Map<UUID, Long> LAST_POST = new HashMap<>();

    private PhoneNews() {
    }

    public static CompoundTag state(ServerPlayer player) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        ListTag list = new ListTag();
        for (PhoneSavedData.NewsPost post : PhoneService.data(server).news()) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("id", post.id());
            tag.putLong("day", post.day());
            tag.putLong("time", post.time());
            tag.putInt("kind", post.kind());
            tag.putString("author", post.author());
            PhoneNbt.put(tag, "text", post.text(), server);
            tag.putBoolean("new", post.id() > profile.newsSeen);
            list.add(tag);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("posts", list);
        tag.putLong("today", GameCalendar.day(server));
        return tag;
    }

    /** City news of a new day (once per day, also after a restart). */
    public static void onNewDay(MinecraftServer server, long day) {
        PhoneSavedData data = PhoneService.data(server);
        if (data.newsDay() == day) {
            return;
        }
        data.setNewsDay(day);
        int count = LCGameplayConfig.PHONE.newsPerDay.get();
        if (count <= 0) {
            return;
        }
        ServerLevel level = server.overworld();
        RandomSource random = level.getRandom();
        long time = level.getGameTime();
        List<CityRecord> cities = CityRegistry.data(server).cities();
        // The weather report comes first.
        Component weather = Component.translatable(level.isThundering() ? LCPhoneLang.NEWS_WEATHER_STORM
                : level.isRaining() ? LCPhoneLang.NEWS_WEATHER_RAIN : LCPhoneLang.pick(LCPhoneLang.NEWS_WEATHER_SUN, random),
                Math.round(14 + random.nextInt(14)));
        data.post(day, time, PhoneSavedData.NewsKind.WEATHER, "", weather);
        for (int i = 1; i < count; i++) {
            Component city = cities.isEmpty() ? Component.translatable(LCPhoneLang.NEWS_OUR_TOWN)
                    : cityName(server, cities.get(random.nextInt(cities.size())));
            int roll = random.nextInt(3);
            if (roll == 0 || cities.isEmpty() && roll == 2) {
                data.post(day, time, PhoneSavedData.NewsKind.CITY, "",
                        Component.translatable(LCPhoneLang.pick(LCPhoneLang.NEWS_CITY, random), city));
            } else if (roll == 1) {
                Component shop = randomShop(server, random);
                data.post(day, time, PhoneSavedData.NewsKind.SALE, "",
                        Component.translatable(LCPhoneLang.NEWS_SALE, shop, 10 + random.nextInt(5) * 5, city));
            } else {
                data.post(day, time, PhoneSavedData.NewsKind.MARKET, "",
                        Component.translatable(LCPhoneLang.pick(LCPhoneLang.NEWS_MARKET, random), city, 1 + random.nextInt(9)));
            }
        }
        data.setDirty();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PhoneService.sendBadges(player);
        }
    }

    /** A city name in the language of the host (the first player online); the feed is shared by everybody. */
    private static Component cityName(MinecraftServer server, CityRecord city) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        String language = players.isEmpty() ? "en_us" : dev.livingcities.citizen.name.CitizenNames.languageOf(players.get(0));
        return Component.literal(city.name(language));
    }

    private static Component randomShop(MinecraftServer server, RandomSource random) {
        List<Component> names = new ArrayList<>();
        server.registryAccess().registry(LCDatapackRegistries.SHOP).ifPresent(registry -> {
            for (ShopDefinition shop : registry) {
                names.add(shop.name());
            }
        });
        return names.isEmpty() ? Component.translatable(LCPhoneLang.SHOP_ELECTRONICS) : names.get(random.nextInt(names.size()));
    }

    /** A status post by a player. */
    public static void postStatus(ServerPlayer player, String raw) {
        String text = raw.strip();
        if (text.isEmpty()) {
            return;
        }
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        Long last = LAST_POST.get(player.getUUID());
        if (last != null && now - last < POST_COOLDOWN) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.NEWS_TOO_FAST), false);
            return;
        }
        LAST_POST.put(player.getUUID(), now);
        if (text.length() > MAX_POST) {
            text = text.substring(0, MAX_POST);
        }
        PhoneSavedData data = PhoneService.data(server);
        data.post(GameCalendar.day(server), now, PhoneSavedData.NewsKind.STATUS, player.getGameProfile().getName(), Component.literal(text));
        data.setDirty();
        PhoneService.profile(player).newsSeen = data.latestNewsId();
        PhoneService.send(player, "news", state(player));
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                PhoneService.sendBadges(other);
                PhoneService.refreshIfViewing(other, PhoneApp.NEWS);
            }
        }
    }

    /**
     * A player's achievement for the feed (called by other systems). Friends see it in their News app and get a
     * notification.
     */
    public static void achievement(MinecraftServer server, UUID player, Component text) {
        PhoneSavedData data = PhoneService.data(server);
        PhoneProfile profile = data.existing(player);
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        String name = online != null ? online.getGameProfile().getName() : profile != null ? profile.name : "";
        if (name.isEmpty()) {
            return;
        }
        data.post(GameCalendar.day(server), server.overworld().getGameTime(), PhoneSavedData.NewsKind.ACHIEVEMENT, name, text);
        data.setDirty();
        if (profile != null) {
            profile.newsSeen = data.latestNewsId();
        }
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (!other.getUUID().equals(player)) {
                PhoneService.notify(server, other.getUUID(), Component.translatable(LCPhoneLang.NOTIFY_ACHIEVEMENT, name), text, PhoneApp.NEWS, "");
                PhoneService.refreshIfViewing(other, PhoneApp.NEWS);
            }
        }
    }

    /** A citizen's name for the shared feed (in the host's language). */
    public static Component citizenName(MinecraftServer server, dev.livingcities.citizen.CitizenRecord record) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        String language = players.isEmpty() ? "en_us" : dev.livingcities.citizen.name.CitizenNames.languageOf(players.get(0));
        return Component.literal(record.displayName(server.registryAccess(), language));
    }

    public static void onServerStopped() {
        LAST_POST.clear();
    }
}
