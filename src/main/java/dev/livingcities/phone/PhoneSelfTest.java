package dev.livingcities.phone;

import com.mojang.authlib.GameProfile;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.quest.QuestService;
import dev.livingcities.registry.LCItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * {@code /lc phone selftest}: checks the phone with a made-up player (a fake player that is not online): the item
 * data and battery, the profile save/load round trip, contacts, calls to the police, the taxi and the ambulance,
 * messages and offline LAN chat, bank transfers to an offline player, the online shop, map pins, the news feed,
 * settings and cases, and quests by phone. Works from the console; removes everything it made.
 */
public final class PhoneSelfTest {
    private static final UUID PLAYER = UUID.nameUUIDFromBytes("livingcities-selftest-phone-player".getBytes());
    private static final UUID FRIEND = UUID.nameUUIDFromBytes("livingcities-selftest-phone-friend".getBytes());
    private static final String PLAYER_NAME = "PhoneSelfTest";
    private static final String FRIEND_NAME = "PhoneSelfFriend";

    private PhoneSelfTest() {
    }

    public static List<String> run(MinecraftServer server) {
        List<String> log = new ArrayList<>();
        int[] failures = {0};
        ServerLevel level = server.overworld();
        PhoneSavedData data = PhoneService.data(server);
        data.removeProfile(PLAYER);
        data.removeProfile(FRIEND);
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(PLAYER, PLAYER_NAME));
        BlockPos spawn = level.getSharedSpawnPos();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        player.moveTo(spawn.getX() + 0.5D, y, spawn.getZ() + 0.5D);
        player.getInventory().clearContent();
        try {
            items(log, failures);
            ItemStack phone = new ItemStack(LCItems.SMARTPHONE_LITE.get());
            player.getInventory().add(phone);
            phone = PhoneService.findPhone(player);
            check(log, failures, phone.getItem() == LCItems.SMARTPHONE_LITE.get() && PhoneService.hasWorkingPhone(player), "phone found in the inventory");

            PhoneProfile profile = PhoneService.profile(player);
            check(log, failures, profile.number.matches("555-\\d{4}"), "phone number assigned: " + profile.number);

            // Battery: one minute with the screen open uses drainPerMinute x 1.5 (Lite).
            int before = SmartphoneItem.state(phone).charge();
            PhoneService.drainForTest(player, 60);
            int used = before - SmartphoneItem.state(phone).charge();
            int expected = (int) Math.round(LCGameplayConfig.PHONE.drainPerMinute.get() * 10.0D * PhoneTier.LITE.drain());
            check(log, failures, Math.abs(used - expected) <= 1, "battery use per minute " + used + " (expected " + expected + ")");
            SmartphoneItem.setState(phone, SmartphoneItem.state(phone).withCharge(1));
            PhoneService.drainForTest(player, 30);
            check(log, failures, !PhoneService.hasWorkingPhone(player), "an empty battery switches the phone off");
            SmartphoneItem.setState(phone, SmartphoneItem.state(phone).withCharge(PhoneState.FULL));

            // Contacts.
            CompoundTag contacts = PhoneContacts.state(player);
            check(log, failures, contacts.getList("contacts", Tag.TAG_COMPOUND).size() >= 3, "contacts list has police, ambulance and taxi");

            calls(server, player, log, failures);
            money(server, player, profile, log, failures);
            shop(server, player, profile, log, failures);
            messages(server, player, profile, log, failures);

            // Map pins and coordinates.
            PhoneMap.addPin(player, "100 70 -40", "Test pin");
            check(log, failures, profile.pins.size() == 1 && profile.pins.get(0).pos().equals(new BlockPos(100, 70, -40)), "map pin saved");
            CompoundTag map = PhoneMap.state(player);
            check(log, failures, map.getList("markers", Tag.TAG_COMPOUND).size() >= 1, "map shows the pin as a marker");
            PhoneMap.removePin(player, 0);
            check(log, failures, profile.pins.isEmpty(), "map pin removed");
            check(log, failures, PhoneMap.parse(player, "12, 64, -7") != null && PhoneMap.parse(player, "x y") == null, "coordinates parsed");

            // Settings and cases.
            PhoneApps.applySettings(player, 3, 2, "ru_ru", "01|");
            check(log, failures, profile.wallpaper == 3 && profile.ringtone == 2 && profile.language.equals("ru_ru")
                    && !profile.notifications && profile.sounds, "settings saved");
            PhoneApps.applySettings(player, -1, 0, "xx", "11|photo_1.png");
            check(log, failures, profile.photoWallpaper.equals("photo_1.png") && profile.language.isEmpty(), "photo wallpaper and game language");
            player.getInventory().add(new ItemStack(LCItems.phoneCase(PhoneCase.RED).get()));
            PhoneApps.putOnCase(player, PhoneCase.RED.ordinal());
            check(log, failures, SmartphoneItem.state(phone).phoneCase() == PhoneCase.RED.ordinal()
                    && countCases(player) == 0, "red case put on the phone");
            PhoneApps.takeOffCase(player);
            check(log, failures, SmartphoneItem.state(phone).phoneCase() == -1 && countCases(player) == 1, "case taken off and back in the inventory");

            // News.
            PhoneSavedData scratch = new PhoneSavedData();
            scratch.post(1L, 10L, PhoneSavedData.NewsKind.CITY, "", Component.literal("city"));
            scratch.post(1L, 11L, PhoneSavedData.NewsKind.ACHIEVEMENT, PLAYER_NAME, Component.literal("home"));
            PhoneSavedData loaded = scratch.roundTrip(server.registryAccess());
            check(log, failures, loaded.news().size() == 2 && loaded.latestNewsId() == 2
                    && loaded.news().get(0).author().equals(PLAYER_NAME), "news feed saved and loaded");
            PhoneNews.postStatus(player, "Hello from the self-test");
            check(log, failures, data.news().stream().anyMatch(post -> post.author().equals(PLAYER_NAME)), "status post in the feed");

            // Quests by phone.
            CitizenRecord citizen = anyCitizen(server);
            if (citizen == null) {
                log.add("SKIP no citizen in the world: quests by phone and meeting places not checked");
            } else {
                ResourceLocation quest = QuestService.remoteOffer(player, citizen, RandomSource.create(7L));
                log.add("OK   quest a citizen could ask for by phone: " + (quest == null ? "none right now" : quest));
                PhoneCalls.Meeting place = PhoneCalls.meetingPlace(server, citizen);
                check(log, failures, place != null || CityRegistry.data(server).cities().isEmpty(), "meeting place found for a citizen");
            }

            // Save / load.
            PhoneSavedData copy = data.roundTrip(server.registryAccess());
            PhoneProfile reloaded = copy.existing(PLAYER);
            check(log, failures, reloaded != null && reloaded.number.equals(profile.number) && reloaded.threads.size() == profile.threads.size()
                    && reloaded.calls.size() == profile.calls.size() && reloaded.wallpaper == profile.wallpaper
                    && reloaded.pendingMoney.size() == profile.pendingMoney.size(), "profile saved and loaded");
            PhoneProfile friend = copy.existing(FRIEND);
            check(log, failures, friend != null && !friend.pendingMoney.isEmpty() && !friend.threads.isEmpty(), "friend's offline money and message saved");
        } catch (RuntimeException e) {
            failures[0]++;
            log.add("FAIL exception: " + e);
        } finally {
            PhoneCalls.clearForTest(PLAYER);
            PhoneHelpers.cancelForTest(server, PLAYER);
            player.getInventory().clearContent();
            data.removeProfile(PLAYER);
            data.removeProfile(FRIEND);
            data.removeNewsBy(PLAYER_NAME);
        }
        log.add(failures[0] == 0 ? "PASS phone self-test" : "FAIL phone self-test: " + failures[0] + " problem(s)");
        return log;
    }

    private static void items(List<String> log, int[] failures) {
        PhoneState state = PhoneState.NEW;
        check(log, failures, state.charge() == PhoneState.FULL && state.percent() == 100 && state.phoneCase() == -1, "new phone is fully charged");
        check(log, failures, new PhoneState(5000, 99).charge() == PhoneState.FULL && new PhoneState(5, 99).phoneCase() == -1, "phone data is clamped");
        check(log, failures, PhoneTier.PRO.drain() < PhoneTier.PLUS.drain() && PhoneTier.PLUS.drain() < PhoneTier.LITE.drain()
                && PhoneTier.PRO.express() && !PhoneTier.LITE.express(), "better models last longer and get express delivery");
        check(log, failures, PhoneTier.LITE.chargerState() == 1 && PhoneTier.PRO.chargerState() == PhoneChargerBlock.PHONE.getPossibleValues().size() - 1,
                "charger shows every model");
        check(log, failures, LCItems.phoneCases().size() == PhoneCase.values().length, "one case item per colour");
    }

    private static void calls(MinecraftServer server, ServerPlayer player, List<String> log, int[] failures) {
        PhoneProfile profile = PhoneService.profile(player);
        PhoneCalls.dial(player, PhoneContacts.POLICE);
        PhoneCalls.Session session = PhoneCalls.session(player.getUUID());
        check(log, failures, session != null && session.state() == PhoneCalls.STATE_DIALING, "calling the police");
        PhoneCalls.connectNowForTest(player);
        session = PhoneCalls.session(player.getUUID());
        check(log, failures, session != null && session.state() == PhoneCalls.STATE_ACTIVE && !PhoneCalls.optionsForTest(player).isEmpty(),
                "police answer with a menu: " + PhoneCalls.optionsForTest(player));
        PhoneCalls.hangUp(player);
        check(log, failures, PhoneCalls.session(player.getUUID()) == null && !profile.calls.isEmpty() && profile.calls.get(0).type() == 0,
                "call ended and logged");

        PhoneCalls.dial(player, PhoneContacts.TAXI);
        PhoneCalls.connectNowForTest(player);
        List<PhoneCalls.Destination> destinations = PhoneCalls.taxiDestinations(player);
        int expectedOptions = destinations.size() + 1;
        check(log, failures, PhoneCalls.optionsForTest(player).size() == expectedOptions, "taxi offers " + destinations.size() + " destination(s)");
        if (!destinations.isEmpty()) {
            PhoneCalls.Destination first = destinations.get(0);
            long fare = LCGameplayConfig.PHONE.taxiBaseFare.get()
                    + Math.round(Math.sqrt(first.pos().distSqr(player.blockPosition())) * LCGameplayConfig.PHONE.taxiPerBlock.get());
            check(log, failures, first.fare() == fare, "taxi fare is base + distance");
        }
        PhoneCalls.hangUp(player);

        BankService.adminSet(player, 1_000_000L);
        PhoneCalls.dial(player, PhoneContacts.AMBULANCE);
        PhoneCalls.connectNowForTest(player);
        long balance = BankService.account(player).checking();
        PhoneCalls.option(player, 0);
        long fee = LCGameplayConfig.PHONE.ambulanceFee.get();
        check(log, failures, BankService.account(player).checking() == balance - fee && profile.ambulanceReadyAt > 0,
                "ambulance charged " + fee + " and has a cooldown");
        PhoneCalls.hangUp(player);
        PhoneCalls.dial(player, PhoneContacts.AMBULANCE);
        PhoneCalls.connectNowForTest(player);
        long again = BankService.account(player).checking();
        PhoneCalls.option(player, 0);
        check(log, failures, BankService.account(player).checking() == again, "second ambulance call during the cooldown is free of charge (not sent)");
        PhoneCalls.hangUp(player);
        PhoneHelpers.cancelForTest(server, player.getUUID());

        PhoneCalls.dial(player, PhoneContacts.playerKey(FRIEND));
        check(log, failures, PhoneCalls.session(player.getUUID()) == null && profile.calls.get(0).key().equals(PhoneContacts.playerKey(FRIEND)),
                "an offline player cannot be reached");
    }

    private static void money(MinecraftServer server, ServerPlayer player, PhoneProfile profile, List<String> log, int[] failures) {
        PhoneSavedData data = PhoneService.data(server);
        data.profile(FRIEND, FRIEND_NAME);
        BankService.adminSet(player, 500_000L);
        PhoneApps.bankAction(player, new PhoneActionPayload(PhoneActionPayload.Action.BANK_TRANSFER, 0, 12_345L, FRIEND_NAME, ""));
        PhoneProfile friend = data.existing(FRIEND);
        check(log, failures, BankService.account(player).checking() == 500_000L - 12_345L && friend != null
                && friend.pendingMoney.size() == 1 && friend.pendingMoney.get(0).getValue() == 12_345L, "money sent to an offline player waits for them");
        PhoneApps.bankAction(player, new PhoneActionPayload(PhoneActionPayload.Action.BANK_TRANSFER, 0, 10_000_000L, FRIEND_NAME, ""));
        check(log, failures, friend != null && friend.pendingMoney.size() == 1, "transfer without enough money is refused");
    }

    private static void shop(MinecraftServer server, ServerPlayer player, PhoneProfile profile, List<String> log, int[] failures) {
        List<PhoneShop.Category> catalog = PhoneShop.catalog(server);
        check(log, failures, catalog.size() >= 2 && catalog.get(0).items().size() == 4 + PhoneCase.values().length,
                "online catalog: " + catalog.size() + " categories, electronics first");
        BankService.adminSet(player, 100_000L);
        long price = catalog.get(0).items().get(3).price() * 2 + LCGameplayConfig.PHONE.deliveryFee.get();
        PhoneShop.order(player, "0:3:2", PhoneProfile.DELIVERY_COURIER, "");
        check(log, failures, profile.orders.size() == 1 && BankService.account(player).checking() == 100_000L - price
                && profile.orders.get(0).items().get(0).getCount() == 2, "courier order paid (" + price + ")");
        PhoneShop.order(player, "0:3:2", PhoneProfile.DELIVERY_MAILBOX, "nowhere");
        check(log, failures, profile.orders.size() == 1, "mailbox delivery needs one of the player's homes");
        PhoneShop.order(player, "0:99:1", PhoneProfile.DELIVERY_COURIER, "");
        check(log, failures, profile.orders.size() == 1, "unknown items are refused");
        PhoneShop.tick(server, profile.orders.get(0).due() + 1);
        check(log, failures, profile.orders.size() == 1, "courier waits while the player is offline");
        profile.orders.clear();
    }

    private static void messages(MinecraftServer server, ServerPlayer player, PhoneProfile profile, List<String> log, int[] failures) {
        PhoneMessages.system(server, player.getUUID(), PhoneMessages.THREAD_BANK, Component.literal("Bank notice"));
        PhoneThread bank = profile.thread(PhoneMessages.THREAD_BANK);
        check(log, failures, bank != null && bank.unread == 1, "bank notice arrives unread");
        PhoneMessages.send(player, PhoneContacts.playerKey(FRIEND), "Hi there!");
        PhoneProfile friend = PhoneService.data(server).existing(FRIEND);
        PhoneThread mine = profile.thread(PhoneContacts.playerKey(FRIEND));
        PhoneThread theirs = friend == null ? null : friend.thread(PhoneContacts.playerKey(PLAYER));
        check(log, failures, mine != null && mine.messages.get(mine.messages.size() - 1).outgoing()
                && theirs != null && theirs.unread == 1, "text to an offline LAN player is kept for them");
        CompoundTag threads = PhoneMessages.threadsState(player);
        check(log, failures, threads.getList("threads", Tag.TAG_COMPOUND).size() >= 2, "conversation list");
        check(log, failures, profile.unreadMessages() >= 1, "unread counter for the Messages icon");
    }

    private static int countCases(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof PhoneCaseItem) {
                count += player.getInventory().getItem(i).getCount();
            }
        }
        return count;
    }

    private static CitizenRecord anyCitizen(MinecraftServer server) {
        for (CitizenRecord record : CitizenManager.all(server)) {
            if (!record.temporary() && !record.passerby() && record.isCityResident()) {
                return record;
            }
        }
        return null;
    }

    private static void check(List<String> log, int[] failures, boolean ok, String what) {
        if (!ok) {
            failures[0]++;
        }
        log.add((ok ? "OK   " : "FAIL ") + what);
    }
}
