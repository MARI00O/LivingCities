package dev.livingcities.phone;

import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.family.FamilyNeed;
import dev.livingcities.family.FamilyService;
import dev.livingcities.family.Household;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.quest.QuestDefinition;
import dev.livingcities.quest.QuestService;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.function.Function;

/**
 * The Messages app (Stage 11): conversations with citizens (small talk, invitations, requests for help that start
 * quests), with LAN players (chat, shared locations, invitations home) and notices of the bank, the shop and the city.
 */
public final class PhoneMessages {
    public static final String THREAD_BANK = "s:bank";
    public static final String THREAD_SHOP = "s:shop";
    public static final String THREAD_CITY = "s:city";

    private static final int MAX_TEXT = 300;
    private static final double MEET_RADIUS = 7.0D;

    /** A text a citizen sends a bit later (replies, texts spread over the day). */
    private record Pending(UUID player, CitizenId citizen, long due, Function<ServerPlayer, PhoneMessage> message) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();
    /** The conversation each player has open. */
    private static final Map<UUID, String> OPEN = new HashMap<>();

    private PhoneMessages() {
    }

    // ------------------------------------------------------------------------------------------------ adding messages

    static Component threadTitle(ServerPlayer player, String key) {
        return switch (key) {
            case THREAD_BANK -> Component.translatable(LCPhoneLang.THREAD_BANK);
            case THREAD_SHOP -> Component.translatable(LCPhoneLang.THREAD_SHOP);
            case THREAD_CITY -> Component.translatable(LCPhoneLang.THREAD_CITY);
            default -> PhoneContacts.name(player, key);
        };
    }

    private static Component serviceTitle(String key) {
        return switch (key) {
            case THREAD_BANK -> Component.translatable(LCPhoneLang.THREAD_BANK);
            case THREAD_SHOP -> Component.translatable(LCPhoneLang.THREAD_SHOP);
            default -> Component.translatable(LCPhoneLang.THREAD_CITY);
        };
    }

    /** A notice from the bank, the shop or the city (works for offline players, too). */
    public static void system(MinecraftServer server, UUID player, String thread, Component text) {
        PhoneProfile profile = PhoneService.data(server).existing(player);
        if (profile == null) {
            return;
        }
        Component title = serviceTitle(thread);
        deliver(server, profile, thread, title, PhoneMessage.text(server.overworld().getGameTime(), false, text));
    }

    /** Adds a message to a conversation of the profile owner, notifies them and refreshes their screen. */
    static void deliver(MinecraftServer server, PhoneProfile profile, String key, Component title, PhoneMessage message) {
        PhoneThread thread = profile.thread(key, title);
        thread.add(message);
        PhoneService.data(server).setDirty();
        ServerPlayer player = server.getPlayerList().getPlayer(profile.owner);
        if (player == null) {
            return;
        }
        if (!message.outgoing()) {
            if (key.equals(OPEN.get(profile.owner)) && PhoneService.viewing(profile.owner) == PhoneApp.MESSAGES) {
                thread.unread = 0;
            } else {
                PhoneService.notify(server, profile.owner, thread.title, message.text(), PhoneApp.MESSAGES, key);
            }
        }
        refresh(player, key);
    }

    private static void refresh(ServerPlayer player, String key) {
        if (PhoneService.viewing(player.getUUID()) != PhoneApp.MESSAGES) {
            return;
        }
        if (key.equals(OPEN.get(player.getUUID()))) {
            sendThread(player, key);
        } else {
            PhoneService.send(player, "threads", threadsState(player));
        }
    }

    private static PhoneMessage citizenText(MinecraftServer server, Component text) {
        return PhoneMessage.text(server.overworld().getGameTime(), false, text);
    }

    private static void fromCitizen(ServerPlayer player, CitizenRecord record, PhoneMessage message) {
        deliver(player.server, PhoneService.profile(player), PhoneContacts.citizenKey(record.id()),
                DialogueService.nameOf(player.server, record, player), message);
    }

    private static void later(ServerPlayer player, CitizenRecord record, long delay, Function<ServerPlayer, PhoneMessage> message) {
        PENDING.add(new Pending(player.getUUID(), record.id(), player.server.overworld().getGameTime() + Math.max(1L, delay), message));
    }

    // ------------------------------------------------------------------------------------------------ app data

    public static CompoundTag threadsState(ServerPlayer player) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        OPEN.remove(player.getUUID());
        ListTag list = new ListTag();
        for (PhoneThread thread : profile.threads()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("key", thread.key);
            PhoneNbt.put(tag, "title", thread.title, server);
            if (!thread.messages.isEmpty()) {
                PhoneMessage last = thread.messages.get(thread.messages.size() - 1);
                PhoneNbt.put(tag, "last", last.text(), server);
                tag.putBoolean("lastMine", last.outgoing());
            }
            tag.putLong("time", thread.lastTime());
            tag.putInt("unread", thread.unread);
            tag.putInt("type", typeOf(thread.key));
            CitizenId citizen = PhoneContacts.citizenOf(thread.key);
            if (citizen != null) {
                CitizenManager.get(server, citizen).ifPresent(record -> record.writePortrait(tag));
            }
            list.add(tag);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("threads", list);
        return tag;
    }

    private static int typeOf(String key) {
        if (key.startsWith("c:")) {
            return PhoneContacts.TYPE_CITIZEN;
        }
        if (key.startsWith("p:")) {
            return PhoneContacts.TYPE_PLAYER;
        }
        return PhoneContacts.TYPE_SERVICE;
    }

    /** Opens a conversation (creating it for a known contact) and marks it read. */
    public static void openThread(ServerPlayer player, String key) {
        PhoneProfile profile = PhoneService.profile(player);
        if (profile.thread(key) == null && !canWrite(player, key)) {
            return;
        }
        PhoneService.data(player.server).setDirty();
        sendThread(player, key);
        PhoneService.sendBadges(player);
    }

    private static void sendThread(ServerPlayer player, String key) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        PhoneThread thread = profile.thread(key, profile.thread(key) == null ? threadTitle(player, key) : Component.empty());
        thread.unread = 0;
        OPEN.put(player.getUUID(), key);
        CompoundTag tag = new CompoundTag();
        tag.putString("key", key);
        PhoneNbt.put(tag, "title", thread.title, server);
        tag.putInt("type", typeOf(key));
        tag.putBoolean("canWrite", canWrite(player, key));
        UUID other = PhoneContacts.playerOf(key);
        tag.putBoolean("canInvite", other != null && homeOf(player) != null);
        tag.putBoolean("online", other != null && server.getPlayerList().getPlayer(other) != null);
        CitizenId citizen = PhoneContacts.citizenOf(key);
        if (citizen != null) {
            CitizenManager.get(server, citizen).ifPresent(record -> record.writePortrait(tag));
        }
        ListTag list = new ListTag();
        for (PhoneMessage message : thread.messages) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("time", message.time());
            entry.putBoolean("mine", message.outgoing());
            PhoneNbt.put(entry, "text", message.text(), server);
            entry.putInt("kind", message.kind().ordinal());
            entry.putInt("state", message.state());
            entry.putBoolean("place", placeOf(message) != null);
            list.add(entry);
        }
        tag.put("messages", list);
        PhoneService.send(player, "thread", tag);
    }

    @Nullable
    private static dev.livingcities.property.PropertyInfo homeOf(ServerPlayer player) {
        Household household = FamilyService.existing(player.server, player.getUUID());
        return household == null ? null : FamilyService.homeInfo(player.server, household);
    }

    private static boolean canWrite(ServerPlayer player, String key) {
        if (PhoneContacts.knownCitizen(player, key) != null) {
            return true;
        }
        UUID other = PhoneContacts.playerOf(key);
        return other != null && !other.equals(player.getUUID())
                && (player.server.getPlayerList().getPlayer(other) != null || PhoneService.existing(player.server, other) != null);
    }

    // ------------------------------------------------------------------------------------------------ writing

    public static void send(ServerPlayer player, String key, String raw) {
        String text = raw.strip();
        if (text.isEmpty() || !canWrite(player, key)) {
            return;
        }
        if (text.length() > MAX_TEXT) {
            text = text.substring(0, MAX_TEXT);
        }
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        PhoneProfile profile = PhoneService.profile(player);
        Component body = Component.literal(text);
        UUID other = PhoneContacts.playerOf(key);
        if (other != null) {
            deliver(server, profile, key, threadTitle(player, key), PhoneMessage.text(now, true, body));
            PhoneProfile target = PhoneService.data(server).existing(other);
            if (target == null) {
                ServerPlayer online = server.getPlayerList().getPlayer(other);
                if (online == null) {
                    return;
                }
                target = PhoneService.profile(online);
            }
            deliver(server, target, PhoneContacts.playerKey(player.getUUID()), Component.literal(player.getGameProfile().getName()),
                    PhoneMessage.text(now, false, body));
            return;
        }
        CitizenRecord record = PhoneContacts.knownCitizen(player, key);
        if (record == null) {
            return;
        }
        deliver(server, profile, key, threadTitle(player, key), PhoneMessage.text(now, true, body));
        RelationshipData data = SocialService.relationship(player, record);
        PhoneCalls.friendlyContact(player, record, data, key);
        // Several texts in a row get one answer.
        PENDING.removeIf(pending -> pending.player().equals(player.getUUID()) && pending.citizen().equals(record.id())
                && pending.due() > now && pending.message() instanceof ReplyMarker);
        boolean question = text.contains("?");
        long delay = 40 + player.getRandom().nextInt(120) + untilAwake(server);
        if (data.isAngry(now)) {
            return;
        }
        PENDING.add(new Pending(player.getUUID(), record.id(), now + delay, (ReplyMarker) reader -> {
            RelationshipData current = SocialService.relationship(reader, record);
            String[] lines = current.level().isRomantic() ? LCPhoneLang.MSG_REPLY_LOVE
                    : question ? LCPhoneLang.MSG_REPLY_QUESTION : LCPhoneLang.MSG_REPLY;
            return citizenText(reader.server, Component.translatable(LCPhoneLang.pick(lines, reader.getRandom()), reader.getGameProfile().getName()));
        }));
    }

    /** Marks a pending text as a reply (replaced by the next one if the player keeps writing). */
    @FunctionalInterface
    private interface ReplyMarker extends Function<ServerPlayer, PhoneMessage> {
    }

    /** Ticks until citizens wake up (0 during the day). */
    private static long untilAwake(MinecraftServer server) {
        long dayTime = server.overworld().getDayTime();
        double hour = GameCalendar.hourOf(dayTime);
        if (hour >= 6.5D && hour < 23.0D) {
            return 0L;
        }
        double wait = hour >= 23.0D ? 24.0D - hour + 6.5D : 6.5D - hour;
        return Math.round(wait * 1000.0D);
    }

    /** After a call the citizen did not pick up at night: an apology in the morning. */
    static void missedCallText(ServerPlayer player, CitizenRecord record) {
        later(player, record, untilAwake(player.server) + 100 + player.getRandom().nextInt(400),
                reader -> citizenText(reader.server, Component.translatable(LCPhoneLang.MSG_MISSED_CALL)));
    }

    /** A citizen asks for help by text: the message has Accept / Decline buttons. */
    static void questOffer(ServerPlayer player, CitizenRecord record, ResourceLocation quest) {
        QuestDefinition definition = QuestService.definition(player.server, quest);
        if (definition == null) {
            return;
        }
        long now = player.server.overworld().getGameTime();
        fromCitizen(player, record, PhoneMessage.text(now, false, definition.description()));
        Component text = Component.translatable(LCPhoneLang.MSG_QUEST, definition.title(), QuestService.rewardText(definition.reward(), player));
        fromCitizen(player, record, new PhoneMessage(now, false, text, PhoneMessage.Kind.QUEST, quest.toString(), PhoneMessage.OPEN));
    }

    /** A meeting agreed on the phone: remembered, with the place in the conversation. */
    static void arrangeMeetup(ServerPlayer player, CitizenRecord record, BlockPos pos, Component place, long start, long end) {
        PhoneProfile profile = PhoneService.profile(player);
        profile.meetups.removeIf(meetup -> meetup.citizen.equals(record.id()));
        profile.meetups.add(new PhoneProfile.Meetup(record.id(), pos.immutable(), start, end));
        Component text = Component.translatable(LCPhoneLang.MSG_MEET_AGREED, place);
        fromCitizen(player, record, new PhoneMessage(player.server.overworld().getGameTime(), false, text, PhoneMessage.Kind.INVITE,
                inviteData(pos, start, end), PhoneMessage.ACCEPTED));
    }

    private static String inviteData(BlockPos pos, long start, long end) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ() + "," + start + "," + end;
    }

    @Nullable
    private static BlockPos placeOf(PhoneMessage message) {
        if (message.kind() != PhoneMessage.Kind.INVITE && message.kind() != PhoneMessage.Kind.LOCATION) {
            return null;
        }
        String[] parts = message.data().split(",");
        if (parts.length < 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static PhoneMessage message(PhoneProfile profile, String key, int index) {
        PhoneThread thread = profile.thread(key);
        return thread == null || index < 0 || index >= thread.messages.size() ? null : thread.messages.get(index);
    }

    /** Accept or decline a citizen's request for help or invitation. */
    public static void answer(ServerPlayer player, String key, int index, boolean accept) {
        PhoneProfile profile = PhoneService.profile(player);
        PhoneMessage message = message(profile, key, index);
        CitizenRecord record = PhoneContacts.knownCitizen(player, key);
        if (message == null || !message.actionable() || record == null) {
            return;
        }
        PhoneThread thread = profile.thread(key);
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        if (!accept) {
            thread.messages.set(index, message.withState(PhoneMessage.DECLINED));
            deliver(server, profile, key, thread.title, PhoneMessage.text(now, true, Component.translatable(LCPhoneLang.MSG_DECLINE_REPLY)));
            later(player, record, 60, reader -> citizenText(reader.server, Component.translatable(LCPhoneLang.MSG_DECLINED_ANSWER)));
            return;
        }
        if (message.kind() == PhoneMessage.Kind.QUEST) {
            ResourceLocation id = ResourceLocation.tryParse(message.data());
            QuestService.AcceptResult result = id == null ? null : QuestService.acceptRemote(player, record, id);
            if (result == null || result.error() != null) {
                thread.messages.set(index, message.withState(PhoneMessage.EXPIRED));
                PhoneService.feedback(player, result == null || result.error() == null
                        ? Component.translatable(LCPhoneLang.MSG_QUEST_GONE) : result.error(), false);
                sendThread(player, key);
                return;
            }
            thread.messages.set(index, message.withState(PhoneMessage.ACCEPTED));
            deliver(server, profile, key, thread.title, PhoneMessage.text(now, true, Component.translatable(LCPhoneLang.MSG_ACCEPT_REPLY)));
            later(player, record, 40, reader -> citizenText(reader.server, Component.translatable(LCPhoneLang.MSG_QUEST_THANKS)));
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.MSG_QUEST_STARTED, result.title()), true);
            QuestService.sync(player);
            return;
        }
        // An invitation: x,y,z,start,end
        String[] parts = message.data().split(",");
        BlockPos pos = placeOf(message);
        if (pos == null || parts.length < 5) {
            return;
        }
        long end = Long.parseLong(parts[4].trim());
        if (now > end) {
            thread.messages.set(index, message.withState(PhoneMessage.EXPIRED));
            sendThread(player, key);
            return;
        }
        long start = Long.parseLong(parts[3].trim());
        thread.messages.set(index, message.withState(PhoneMessage.ACCEPTED));
        profile.meetups.removeIf(meetup -> meetup.citizen.equals(record.id()));
        profile.meetups.add(new PhoneProfile.Meetup(record.id(), pos, start, end));
        deliver(server, profile, key, thread.title, PhoneMessage.text(now, true, Component.translatable(LCPhoneLang.MSG_ACCEPT_REPLY)));
        later(player, record, 40, reader -> citizenText(reader.server, Component.translatable(LCPhoneLang.MSG_MEET_SEE_YOU)));
        PhoneMap.routeTo(player, pos, thread.title);
    }

    /** "Show the way" under a shared location or an invitation. */
    public static void route(ServerPlayer player, String key, int index) {
        PhoneProfile profile = PhoneService.profile(player);
        PhoneMessage message = message(profile, key, index);
        BlockPos pos = message == null ? null : placeOf(message);
        if (pos != null) {
            PhoneMap.routeTo(player, pos, profile.thread(key).title);
        }
    }

    /** Invites a LAN player home from the conversation (the family lets them in). */
    public static void inviteHome(ServerPlayer player, String key) {
        UUID other = PhoneContacts.playerOf(key);
        ServerPlayer guest = other == null ? null : player.server.getPlayerList().getPlayer(other);
        if (guest == null) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.MSG_PLAYER_OFFLINE), false);
            return;
        }
        Component error = FamilyService.inviteVisitor(player, guest.getGameProfile().getName());
        if (error != null) {
            PhoneService.feedback(player, error, false);
            return;
        }
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        Component text = Component.translatable(LCPhoneLang.MSG_INVITED_HOME, player.getGameProfile().getName());
        var info = homeOf(player);
        String data = info == null ? "" : info.entrance().getX() + "," + info.entrance().getY() + "," + info.entrance().getZ();
        deliver(server, PhoneService.profile(player), key, threadTitle(player, key),
                new PhoneMessage(now, true, text, PhoneMessage.Kind.LOCATION, data, PhoneMessage.OPEN));
        deliver(server, PhoneService.profile(guest), PhoneContacts.playerKey(player.getUUID()), Component.literal(player.getGameProfile().getName()),
                new PhoneMessage(now, false, text, PhoneMessage.Kind.LOCATION, data, PhoneMessage.OPEN));
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.MSG_INVITE_SENT, guest.getGameProfile().getName()), true);
    }

    /** A shared location in a player conversation (both sides). */
    static void shareLocation(ServerPlayer player, UUID other, BlockPos pos) {
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        String data = pos.getX() + "," + pos.getY() + "," + pos.getZ();
        Component text = Component.translatable(LCPhoneLang.MSG_LOCATION, player.getGameProfile().getName(), pos.getX(), pos.getY(), pos.getZ());
        String key = PhoneContacts.playerKey(other);
        deliver(server, PhoneService.profile(player), key, threadTitle(player, key),
                new PhoneMessage(now, true, text, PhoneMessage.Kind.LOCATION, data, PhoneMessage.OPEN));
        PhoneProfile target = PhoneService.data(server).existing(other);
        if (target != null) {
            deliver(server, target, PhoneContacts.playerKey(player.getUUID()), Component.literal(player.getGameProfile().getName()),
                    new PhoneMessage(now, false, text, PhoneMessage.Kind.LOCATION, data, PhoneMessage.OPEN));
        }
    }

    // ------------------------------------------------------------------------------------------------ texts from citizens

    /**
     * Citizens who are friends text the player on their own during the day: small talk, an invitation to meet or a
     * request for help; family members mention what they need. Runs once per player and day.
     */
    public static void dailyTexts(ServerPlayer player, long day) {
        PhoneProfile profile = PhoneService.profile(player);
        if (profile.textDay == day) {
            return;
        }
        profile.textDay = day;
        PhoneService.data(player.server).setDirty();
        MinecraftServer server = player.server;
        RandomSource random = player.getRandom();
        int max = LCGameplayConfig.PHONE.maxTextsPerDay.get();
        double chance = LCGameplayConfig.PHONE.textChance.get();
        if (max <= 0) {
            return;
        }
        List<CitizenRecord> friends = new ArrayList<>();
        Household household = FamilyService.existing(server, player.getUUID());
        if (household != null) {
            for (Household.Member member : household.members()) {
                CitizenManager.get(server, member.id()).ifPresent(friends::add);
            }
        }
        for (Entry<CitizenId, RelationshipData> entry : SocialService.data(server).relationshipsOf(player.getUUID()).entrySet()) {
            if (entry.getValue().level().atLeast(Relationship.FRIEND) && !profile.hidden.contains(PhoneContacts.citizenKey(entry.getKey()))) {
                CitizenManager.get(server, entry.getKey()).filter(record -> !record.temporary() && !record.passerby()
                        && !friends.contains(record)).ifPresent(friends::add);
            }
        }
        java.util.Collections.shuffle(friends, new java.util.Random(random.nextLong()));
        int sent = 0;
        for (CitizenRecord record : friends) {
            if (sent >= max) {
                break;
            }
            if (!PhoneContacts.knows(player, record)) {
                continue;
            }
            FamilyNeed need = FamilyService.pressingNeed(player, record);
            if (need != null) {
                String line = switch (need) {
                    case FOOD -> LCPhoneLang.MSG_FAMILY_FOOD;
                    case FUN -> LCPhoneLang.MSG_FAMILY_FUN;
                    case ATTENTION -> LCPhoneLang.MSG_FAMILY_ATTENTION;
                };
                later(player, record, 200 + random.nextInt(4000), reader -> citizenText(reader.server, Component.translatable(line)));
                sent++;
                continue;
            }
            if (random.nextDouble() >= chance) {
                continue;
            }
            long delay = 300 + random.nextInt(9000);
            double roll = random.nextDouble();
            if (roll < 0.25D && record.ageGroup() != dev.livingcities.citizen.AgeGroup.CHILD) {
                later(player, record, delay, reader -> invitation(reader, record));
            } else if (roll < 0.5D) {
                later(player, record, delay, reader -> {
                    ResourceLocation quest = QuestService.remoteOffer(reader, record, reader.getRandom());
                    if (quest == null) {
                        return smallTalk(reader);
                    }
                    questOffer(reader, record, quest);
                    return null;
                });
            } else {
                later(player, record, delay, PhoneMessages::smallTalk);
            }
            sent++;
        }
    }

    private static PhoneMessage smallTalk(ServerPlayer reader) {
        return citizenText(reader.server, Component.translatable(LCPhoneLang.pick(LCPhoneLang.MSG_SMALLTALK, reader.getRandom()),
                reader.getGameProfile().getName()));
    }

    @Nullable
    private static PhoneMessage invitation(ServerPlayer reader, CitizenRecord record) {
        PhoneCalls.Meeting place = PhoneCalls.meetingPlace(reader.server, record);
        if (place == null) {
            return smallTalk(reader);
        }
        long now = reader.server.overworld().getGameTime();
        long start = now + 1000L + reader.getRandom().nextInt(1000);
        long end = start + LCGameplayConfig.PHONE.meetupWindowTicks.get();
        Component text = Component.translatable(LCPhoneLang.MSG_INVITE, place.label());
        return new PhoneMessage(now, false, text, PhoneMessage.Kind.INVITE, inviteData(place.pos(), start, end), PhoneMessage.OPEN);
    }

    public static void tickReplies(MinecraftServer server, long now) {
        if (PENDING.isEmpty() || now % 10L != 0L) {
            return;
        }
        List<Pending> due = new ArrayList<>();
        Iterator<Pending> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            if (now >= pending.due()) {
                iterator.remove();
                due.add(pending);
            }
        }
        for (Pending pending : due) {
            ServerPlayer player = server.getPlayerList().getPlayer(pending.player());
            CitizenRecord record = CitizenManager.get(server, pending.citizen()).orElse(null);
            if (player == null || record == null) {
                continue;
            }
            PhoneMessage message = pending.message().apply(player);
            if (message != null) {
                fromCitizen(player, record, message);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ meetings

    /** Reminders, citizens walking to the place, and the meeting itself (once a second). */
    public static void tickMeetups(MinecraftServer server, long now) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PhoneProfile profile = PhoneService.existing(server, player.getUUID());
            if (profile == null || profile.meetups.isEmpty()) {
                continue;
            }
            Iterator<PhoneProfile.Meetup> iterator = profile.meetups.iterator();
            List<Runnable> after = new ArrayList<>();
            while (iterator.hasNext()) {
                PhoneProfile.Meetup meetup = iterator.next();
                CitizenRecord record = CitizenManager.get(server, meetup.citizen).orElse(null);
                if (record == null) {
                    iterator.remove();
                    continue;
                }
                CitizenEntity entity = CitizenManager.entity(server, meetup.citizen).orElse(null);
                if (now >= meetup.start - 300 && now <= meetup.end && entity != null && entity.visit() == null
                        && entity.talkingWith().isEmpty() && record.activity() != CitizenActivity.SLEEPING) {
                    entity.setVisit(new CitizenVisit(meetup.pos).setReach(2.5D).setLookAt(player.getUUID()).setStayUntil(meetup.end));
                }
                if (!meetup.reminded && now >= meetup.start - 200) {
                    meetup.reminded = true;
                    after.add(() -> fromCitizen(player, record, citizenText(server, Component.translatable(LCPhoneLang.MSG_MEET_REMINDER))));
                }
                boolean there = player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
                        && player.blockPosition().distSqr(meetup.pos) <= MEET_RADIUS * MEET_RADIUS;
                if (there && now >= meetup.start - 400) {
                    iterator.remove();
                    after.add(() -> meetupDone(player, record, entity));
                } else if (now > meetup.end) {
                    iterator.remove();
                    after.add(() -> {
                        SocialService.relationship(player, record).addFriendship(-2);
                        fromCitizen(player, record, citizenText(server, Component.translatable(LCPhoneLang.MSG_MEET_MISSED)));
                        if (entity != null) {
                            entity.setVisit(null);
                        }
                    });
                }
            }
            after.forEach(Runnable::run);
        }
    }

    private static void meetupDone(ServerPlayer player, CitizenRecord record, @Nullable CitizenEntity entity) {
        MinecraftServer server = player.server;
        RelationshipData data = SocialService.relationship(player, record);
        data.addFriendship(LCGameplayConfig.PHONE.meetupFriendship.get());
        SocialService.data(server).setDirty();
        record.adjustMood(5);
        FamilyService.onSocial(player, record, 15);
        Component name = DialogueService.nameOf(server, record, player);
        DialogueService.chat(player, name, Component.translatable(LCPhoneLang.MEET_HELLO, player.getGameProfile().getName()));
        player.displayClientMessage(Component.translatable(LCPhoneLang.MEET_DONE, name, LCGameplayConfig.PHONE.meetupFriendship.get()), true);
        if (entity != null) {
            entity.setVisit(new CitizenVisit(entity.blockPosition()).setLookAt(player.getUUID())
                    .setStayUntil(server.overworld().getGameTime() + 400));
        }
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    public static void onServerStopped() {
        PENDING.clear();
        OPEN.clear();
    }

    /** Test helper: delivers every pending text now. */
    static void flushForTest(MinecraftServer server) {
        long far = Long.MAX_VALUE / 4;
        List<Pending> copy = List.copyOf(PENDING);
        PENDING.clear();
        for (Pending pending : copy) {
            PENDING.add(new Pending(pending.player(), pending.citizen(), 0L, pending.message()));
        }
        tickReplies(server, far - far % 10L);
    }
}
