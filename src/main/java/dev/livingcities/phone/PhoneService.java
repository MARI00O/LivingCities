package dev.livingcities.phone;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.PhoneStatePayload;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCItems;
import dev.livingcities.time.GameCalendar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of the smartphone (Stage 11): finding the player's phone, opening the screen, battery use, notifications,
 * the app the player looks at and every phone action. The apps themselves live in {@link PhoneContacts},
 * {@link PhoneCalls}, {@link PhoneMessages}, {@link PhoneShop}, {@link PhoneMap}, {@link PhoneNews} and {@link PhoneApps}.
 */
public final class PhoneService {
    /** Players with the phone screen open and the app they look at. */
    private static final Map<UUID, PhoneApp> VIEWERS = new HashMap<>();
    /** Fractional battery use carried over between seconds (tenths of a percent). */
    private static final Map<UUID, Double> DRAIN = new HashMap<>();
    private static final int REFRESH_INTERVAL = 40;
    private static final int STANDBY_INTERVAL = 1200;
    private static long lastDay = Long.MIN_VALUE;

    private PhoneService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(PhoneService::onServerTick);
        bus.addListener(PhoneService::onLogin);
        bus.addListener(PhoneService::onLogout);
        bus.addListener((ServerStoppedEvent event) -> {
            VIEWERS.clear();
            DRAIN.clear();
            lastDay = Long.MIN_VALUE;
            PhoneCalls.onServerStopped();
            PhoneHelpers.onServerStopped();
            PhoneMessages.onServerStopped();
            PhoneNews.onServerStopped();
        });
    }

    public static PhoneSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PhoneSavedData.FACTORY, PhoneSavedData.NAME);
    }

    /** The player's phone profile with a phone number. */
    public static PhoneProfile profile(ServerPlayer player) {
        PhoneSavedData data = data(player.server);
        PhoneProfile profile = data.profile(player.getUUID(), player.getGameProfile().getName());
        if (profile.number.isEmpty()) {
            for (int attempt = 0; attempt < 200 && profile.number.isEmpty(); attempt++) {
                String number = String.format("555-%04d", player.getRandom().nextInt(10_000));
                if (!data.numberTaken(number)) {
                    profile.number = number;
                }
            }
            data.setDirty();
        }
        return profile;
    }

    @Nullable
    public static PhoneProfile existing(MinecraftServer server, UUID player) {
        return data(server).existing(player);
    }

    // ------------------------------------------------------------------------------------------------ the phone item

    /** The phone the player uses: the one in a hand, else the first charged one in the inventory, else any. */
    public static ItemStack findPhone(ServerPlayer player) {
        for (ItemStack hand : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (hand.getItem() instanceof SmartphoneItem) {
                return hand;
            }
        }
        Inventory inventory = player.getInventory();
        ItemStack any = ItemStack.EMPTY;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof SmartphoneItem) {
                if (!SmartphoneItem.state(stack).dead()) {
                    return stack;
                }
                if (any.isEmpty()) {
                    any = stack;
                }
            }
        }
        return any;
    }

    /** Whether the player carries a phone with some battery left. */
    public static boolean hasWorkingPhone(ServerPlayer player) {
        ItemStack phone = findPhone(player);
        return !phone.isEmpty() && !SmartphoneItem.state(phone).dead();
    }

    public static PhoneTier tierOf(ItemStack phone) {
        return phone.getItem() instanceof SmartphoneItem item ? item.tier() : PhoneTier.LITE;
    }

    /** Opens the phone screen (right-click with the phone or the phone key). */
    public static void open(ServerPlayer player, @Nullable ItemStack stack) {
        ItemStack phone = stack != null && stack.getItem() instanceof SmartphoneItem ? stack : findPhone(player);
        if (phone.isEmpty()) {
            feedback(player, Component.translatable(LCPhoneLang.NO_PHONE), false);
            return;
        }
        if (SmartphoneItem.state(phone).dead()) {
            feedback(player, Component.translatable(LCPhoneLang.BATTERY_DEAD), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.4F, 0.5F);
            return;
        }
        VIEWERS.put(player.getUUID(), PhoneApp.HOME);
        CompoundTag tag = homeState(player, phone);
        PhoneCalls.Session call = PhoneCalls.session(player.getUUID());
        if (call != null) {
            tag.putBoolean("inCall", true);
        }
        send(player, "open", tag);
    }

    public static boolean isViewing(UUID player) {
        return VIEWERS.containsKey(player);
    }

    @Nullable
    public static PhoneApp viewing(UUID player) {
        return VIEWERS.get(player);
    }

    /** The phone state the home screen shows: model, case, battery, number, settings and badges. */
    static CompoundTag homeState(ServerPlayer player, ItemStack phone) {
        PhoneProfile profile = profile(player);
        PhoneState state = SmartphoneItem.state(phone);
        CompoundTag tag = new CompoundTag();
        tag.putInt("tier", tierOf(phone).ordinal());
        tag.putInt("case", state.phoneCase());
        tag.putInt("charge", state.charge());
        tag.putString("number", profile.number);
        tag.putString("owner", profile.name);
        tag.put("settings", settingsTag(profile));
        tag.put("badges", badges(player));
        return tag;
    }

    static CompoundTag settingsTag(PhoneProfile profile) {
        CompoundTag settings = new CompoundTag();
        settings.putInt("wallpaper", profile.wallpaper);
        settings.putInt("ringtone", profile.ringtone);
        settings.putString("language", profile.language);
        settings.putBoolean("notifications", profile.notifications);
        settings.putBoolean("sounds", profile.sounds);
        settings.putString("photo", profile.photoWallpaper);
        return settings;
    }

    /** Unread counters of the app icons. */
    static CompoundTag badges(ServerPlayer player) {
        PhoneProfile profile = profile(player);
        CompoundTag tag = new CompoundTag();
        tag.putInt(PhoneApp.MESSAGES.id(), profile.unreadMessages());
        tag.putInt(PhoneApp.PHONE.id(), profile.missedCalls());
        tag.putInt(PhoneApp.NEWS.id(), Math.max(0, data(player.server).latestNewsId() - profile.newsSeen) > 0
                ? Math.min(99, countUnseenNews(player.server, profile)) : 0);
        tag.putInt(PhoneApp.SHOP.id(), profile.orders.size());
        tag.putInt(PhoneApp.BUSINESS.id(), PhoneApps.businessInvites(player));
        return tag;
    }

    private static int countUnseenNews(MinecraftServer server, PhoneProfile profile) {
        int count = 0;
        for (PhoneSavedData.NewsPost post : data(server).news()) {
            if (post.id() > profile.newsSeen && !post.author().equals(profile.name)) {
                count++;
            }
        }
        return count;
    }

    /** Sends fresh badges to the player (HUD counter and open home screen). */
    static void sendBadges(ServerPlayer player) {
        send(player, "badges", badges(player));
    }

    // ------------------------------------------------------------------------------------------------ sending

    public static void send(ServerPlayer player, String channel, CompoundTag data) {
        LCNetwork.sendToPlayer(player, new PhoneStatePayload(channel, data));
    }

    public static void feedback(ServerPlayer player, Component message, boolean success) {
        LCNetwork.sendToPlayer(player, new FeedbackPayload(message, success));
    }

    /**
     * Shows a notification banner on the player's screen (with the message tone) if they carry a charged phone and
     * notifications are on. {@code app} and {@code key} tell the client what tapping the banner opens.
     */
    public static void notify(MinecraftServer server, UUID target, Component title, Component text, PhoneApp app, String key) {
        ServerPlayer player = server.getPlayerList().getPlayer(target);
        if (player == null) {
            return;
        }
        sendBadges(player);
        if (!hasWorkingPhone(player)) {
            return;
        }
        PhoneProfile profile = profile(player);
        if (!profile.notifications) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        PhoneNbt.put(tag, "title", title, server);
        PhoneNbt.put(tag, "text", text, server);
        tag.putInt("app", app.ordinal());
        tag.putString("key", key);
        tag.putBoolean("sound", profile.sounds);
        send(player, "notify", tag);
        if (profile.sounds) {
            // People nearby hear the phone buzz.
            player.level().playSound(player, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.35F, 1.6F);
        }
    }

    /** Re-sends the data of the app the player looks at, if it is {@code app}. */
    static void refreshIfViewing(ServerPlayer player, PhoneApp app) {
        if (VIEWERS.get(player.getUUID()) == app) {
            sendApp(player, app);
        }
    }

    /** Sends the data of an app. */
    static void sendApp(ServerPlayer player, PhoneApp app) {
        switch (app) {
            case HOME, CAMERA, GALLERY -> send(player, "home", homeState(player, findPhone(player)));
            case PHONE -> {
                send(player, "contacts", PhoneContacts.state(player));
                send(player, "calls", PhoneCalls.logState(player));
            }
            case MESSAGES -> send(player, "threads", PhoneMessages.threadsState(player));
            case BANK -> {
                BankService.sync(player);
                send(player, "bank", PhoneApps.bankState(player));
            }
            case SHOP -> send(player, "shop", PhoneShop.state(player));
            case HOMES -> send(player, "homes", PhoneApps.homesState(player));
            case JOBS -> send(player, "jobs", PhoneApps.jobsState(player));
            case MAP -> send(player, "map", PhoneMap.state(player));
            case BUSINESS -> send(player, "business", PhoneApps.businessState(player));
            case NEWS -> {
                send(player, "news", PhoneNews.state(player));
                PhoneProfile profile = profile(player);
                profile.newsSeen = data(player.server).latestNewsId();
                sendBadges(player);
            }
            case SETTINGS -> send(player, "settings", PhoneApps.settingsState(player));
        }
    }

    // ------------------------------------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer player, PhoneActionPayload p) {
        PhoneActionPayload.Action action = p.action();
        if (action == PhoneActionPayload.Action.OPEN) {
            open(player, null);
            return;
        }
        if (action == PhoneActionPayload.Action.CLOSE) {
            VIEWERS.remove(player.getUUID());
            return;
        }
        // Answering or declining a call works as long as the phone works; everything else needs the screen open.
        if (!hasWorkingPhone(player)) {
            VIEWERS.remove(player.getUUID());
            send(player, "dead", new CompoundTag());
            return;
        }
        if (!VIEWERS.containsKey(player.getUUID()) && action != PhoneActionPayload.Action.CALL_ACCEPT
                && action != PhoneActionPayload.Action.CALL_DECLINE) {
            return;
        }
        PhoneProfile profile = profile(player);
        data(player.server).setDirty();
        switch (action) {
            case APP -> {
                PhoneApp app = PhoneApp.byOrdinal(p.a());
                VIEWERS.put(player.getUUID(), app);
                sendApp(player, app);
            }
            case CALL -> PhoneCalls.dial(player, p.text());
            case CALL_OPTION -> PhoneCalls.option(player, p.a());
            case CALL_ACCEPT -> {
                VIEWERS.put(player.getUUID(), PhoneApp.PHONE);
                PhoneCalls.accept(player);
            }
            case CALL_DECLINE -> PhoneCalls.decline(player);
            case CALL_END -> PhoneCalls.hangUp(player);
            case CALL_SAY -> PhoneCalls.say(player, p.text());
            case THREAD -> PhoneMessages.openThread(player, p.text());
            case MSG_SEND -> PhoneMessages.send(player, p.text(), p.extra());
            case MSG_ANSWER -> PhoneMessages.answer(player, p.text(), p.a(), p.amount() != 0L);
            case MSG_ROUTE -> PhoneMessages.route(player, p.text(), p.a());
            case MSG_SHARE_LOCATION -> PhoneMap.shareFromThread(player, p.text());
            case MSG_INVITE_HOME -> PhoneMessages.inviteHome(player, p.text());
            case THREAD_DELETE -> {
                profile.threads.remove(p.text());
                sendApp(player, PhoneApp.MESSAGES);
                sendBadges(player);
            }
            case CONTACT_HIDE -> {
                if (!p.text().isEmpty() && profile.hidden.size() < 500) {
                    profile.hidden.add(p.text());
                }
                send(player, "contacts", PhoneContacts.state(player));
            }
            case CONTACT_UNHIDE_ALL -> {
                profile.hidden.clear();
                send(player, "contacts", PhoneContacts.state(player));
            }
            case BANK_TRANSFER, BANK_SAVINGS_IN, BANK_SAVINGS_OUT, BANK_LOAN, BANK_REPAY, BANK_PAY_FINE -> PhoneApps.bankAction(player, p);
            case SHOP_ORDER -> PhoneShop.order(player, p.text(), p.a(), p.extra());
            case SHOP_FURNITURE -> {
                VIEWERS.remove(player.getUUID());
                dev.livingcities.furniture.FurnitureService.openStore(player, null);
            }
            case PROPERTY -> {
                VIEWERS.remove(player.getUUID());
                dev.livingcities.property.PropertyService.openFromPhone(player, Math.max(0, Math.min(2, p.a())));
            }
            case JOBS_CENTER -> {
                VIEWERS.remove(player.getUUID());
                dev.livingcities.job.JobService.openCenterFromPhone(player);
            }
            case JOBS_ROUTE -> PhoneApps.jobRoute(player, p.text());
            case BUSINESS -> {
                VIEWERS.remove(player.getUUID());
                dev.livingcities.business.BusinessService.open(player, dev.livingcities.property.PropertyId.parse(p.text()));
            }
            case ROUTE -> PhoneMap.route(player, p.text(), p.extra());
            case PIN_ADD -> PhoneMap.addPin(player, p.text(), p.extra());
            case PIN_REMOVE -> PhoneMap.removePin(player, p.a());
            case SHARE -> PhoneMap.share(player, p.text(), p.a());
            case NEWS_POST -> PhoneNews.postStatus(player, p.text());
            case SETTINGS -> PhoneApps.applySettings(player, p.a(), p.amount(), p.text(), p.extra());
            case CASE_ON -> PhoneApps.putOnCase(player, p.a());
            case CASE_OFF -> PhoneApps.takeOffCase(player);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ ticking

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        PhoneCalls.tick(server, now);
        PhoneHelpers.tick(server, now);
        PhoneMessages.tickReplies(server, now);
        if (now % 20L == 0L) {
            drainViewers(server);
            PhoneMessages.tickMeetups(server, now);
            PhoneShop.tick(server, now);
            PhoneMap.tick(server, now);
        }
        if (now % REFRESH_INTERVAL == 0L) {
            for (Map.Entry<UUID, PhoneApp> entry : Map.copyOf(VIEWERS).entrySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null) {
                    VIEWERS.remove(entry.getKey());
                } else if (entry.getValue() == PhoneApp.MAP) {
                    send(player, "map", PhoneMap.state(player));
                }
            }
        }
        if (now % STANDBY_INTERVAL == 0L) {
            standby(server);
        }
        long day = GameCalendar.day(server);
        if (day != lastDay) {
            boolean first = lastDay == Long.MIN_VALUE;
            lastDay = day;
            PhoneNews.onNewDay(server, day);
            if (!first) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    PhoneMessages.dailyTexts(player, day);
                }
            }
        }
    }

    /** Battery use of open phones, once per second. */
    private static void drainViewers(MinecraftServer server) {
        double base = LCGameplayConfig.PHONE.drainPerMinute.get() * 10.0D / 60.0D;
        for (UUID id : java.util.List.copyOf(VIEWERS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                continue;
            }
            double rate = base * (PhoneCalls.session(id) != null ? LCGameplayConfig.PHONE.callDrainFactor.get() : 1.0D);
            drain(player, rate);
        }
        // A call keeps using the battery while the screen is closed, too.
        for (UUID id : PhoneCalls.callers()) {
            if (!VIEWERS.containsKey(id)) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    drain(player, base * LCGameplayConfig.PHONE.callDrainFactor.get());
                }
            }
        }
    }

    /** Standby use of the phone in the inventory, once a minute. */
    private static void standby(MinecraftServer server) {
        double perMinute = LCGameplayConfig.PHONE.standbyPerDay.get() * 10.0D * STANDBY_INTERVAL / GameCalendar.TICKS_PER_DAY;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!VIEWERS.containsKey(player.getUUID()) && !player.isCreative()) {
                drain(player, perMinute);
            }
        }
    }

    /** Uses battery (tenths of a percent, before the model's multiplier). Creative players' phones never run down. */
    private static void drain(ServerPlayer player, double amount) {
        if (player.isCreative() || amount <= 0.0D) {
            return;
        }
        ItemStack phone = findPhone(player);
        if (phone.isEmpty()) {
            return;
        }
        PhoneState state = SmartphoneItem.state(phone);
        if (state.dead()) {
            return;
        }
        double total = DRAIN.getOrDefault(player.getUUID(), 0.0D) + amount * tierOf(phone).drain();
        int whole = (int) total;
        DRAIN.put(player.getUUID(), total - whole);
        if (whole <= 0) {
            return;
        }
        PhoneState next = state.withCharge(state.charge() - whole);
        phone.set(LCDataComponents.PHONE.get(), next);
        if (next.dead()) {
            VIEWERS.remove(player.getUUID());
            PhoneCalls.onPhoneDied(player);
            send(player, "dead", new CompoundTag());
            player.displayClientMessage(Component.translatable(LCPhoneLang.BATTERY_DIED), true);
        } else if (state.percent() > 10 && next.percent() <= 10) {
            player.displayClientMessage(Component.translatable(LCPhoneLang.BATTERY_LOW, next.percent()), true);
        }
    }

    /** Test helper: uses battery as if the screen had been open for the given number of seconds. */
    static void drainForTest(ServerPlayer player, int seconds) {
        double rate = LCGameplayConfig.PHONE.drainPerMinute.get() * 10.0D / 60.0D;
        for (int i = 0; i < seconds; i++) {
            drain(player, rate);
        }
    }

    // ------------------------------------------------------------------------------------------------ login

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.server;
        PhoneProfile profile = profile(player);
        if (!profile.starterGiven) {
            profile.starterGiven = true;
            if (LCGameplayConfig.PHONE.starterPhone.get()) {
                ItemStack phone = new ItemStack(LCItems.SMARTPHONE_LITE.get());
                if (!player.getInventory().add(phone)) {
                    player.drop(phone, false);
                }
                player.sendSystemMessage(Component.translatable(LCPhoneLang.STARTER_PHONE, Component.keybind(LCPhoneLang.KEY_PHONE)));
            }
        }
        // Money friends sent while the player was away.
        if (!profile.pendingMoney.isEmpty()) {
            for (Map.Entry<String, Long> money : java.util.List.copyOf(profile.pendingMoney)) {
                BankService.credit(player, money.getValue(), TransactionType.TRANSFER_IN, money.getKey());
                PhoneMessages.system(server, player.getUUID(), PhoneMessages.THREAD_BANK,
                        Component.translatable(LCPhoneLang.BANK_OFFLINE_RECEIVED, money.getKey(), Money.text(money.getValue(), player)));
            }
            profile.pendingMoney.clear();
        }
        data(server).setDirty();
        PhoneMessages.dailyTexts(player, GameCalendar.day(server));
        sendBadges(player);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VIEWERS.remove(player.getUUID());
            DRAIN.remove(player.getUUID());
            PhoneCalls.onLogout(player);
        }
    }
}
