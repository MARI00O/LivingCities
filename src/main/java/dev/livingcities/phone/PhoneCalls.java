package dev.livingcities.phone;

import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.family.FamilyNeed;
import dev.livingcities.family.FamilyService;
import dev.livingcities.furniture.NoticeJob;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.JobService;
import dev.livingcities.job.Workplace;
import dev.livingcities.lang.LCLang;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.quest.QuestService;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Phone calls (Stage 11). Citizens answer depending on the time and what they do (asleep at night, sometimes busy at
 * work) and offer a small menu: chat (friendship once a day), meet up, ask whether they need help (a quest arrives by
 * text), sweet talk with a partner, family news. LAN players ring each other's phone and talk through the call screen.
 * The taxi drives the player to their homes, jobs, saved places, cities and friends who share their location; the
 * police take fines and send an officer; the ambulance sends a paramedic who heals the player and people around.
 */
public final class PhoneCalls {
    public static final int STATE_DIALING = 0;
    public static final int STATE_RINGING = 1;
    public static final int STATE_ACTIVE = 2;
    public static final int STATE_ENDED = 3;

    private static final int OPT_CHAT = 1;
    private static final int OPT_MEET = 2;
    private static final int OPT_HELP = 3;
    private static final int OPT_ROMANCE = 4;
    private static final int OPT_FAMILY = 5;
    private static final int OPT_BYE = 6;
    private static final int OPT_POLICE_FINE = 10;
    private static final int OPT_POLICE_SURRENDER = 11;
    private static final int OPT_POLICE_PATROL = 12;
    private static final int OPT_AMBULANCE = 20;
    private static final int OPT_JOB_APPLY = 30;
    private static final int OPT_JOB_ROUTE = 31;
    private static final int OPT_JOB_DETAILS = 32;
    private static final int OPT_TAXI = 100;

    private static final int RING_TICKS = 600;
    private static final int MAX_LINES = 30;
    private static final int MAX_TAXI_DESTINATIONS = 12;
    private static final int RIDE_FADE_TICKS = 30;

    /** A place the taxi can go. */
    record Destination(Component label, BlockPos pos, long fare) {
    }

    private record Option(int id, Component label) {
    }

    private record Line(boolean mine, Component text) {
    }

    private record Vacancy(ResourceLocation id, JobDefinition job, @Nullable Workplace workplace) {
    }

    /** One side of a call. */
    public static final class Session {
        final UUID owner;
        final String key;
        final Component name;
        final boolean outgoing;
        final long started;
        int state;
        long connectAt;
        long answeredAt;
        /** Game time a citizen hangs up on their own (busy), or 0. */
        long autoEndAt;
        @Nullable
        UUID peer;
        final List<Line> lines = new ArrayList<>();
        final List<Option> options = new ArrayList<>();
        final List<Destination> destinations = new ArrayList<>();
        boolean askedHelp;
        boolean askedMeet;
        boolean chatted;
        @Nullable
        Vacancy vacancy;

        Session(UUID owner, String key, Component name, boolean outgoing, long now) {
            this.owner = owner;
            this.key = key;
            this.name = name;
            this.outgoing = outgoing;
            this.started = now;
        }

        public String key() {
            return key;
        }

        public int state() {
            return state;
        }

        void say(boolean mine, Component text) {
            lines.add(new Line(mine, text));
            while (lines.size() > MAX_LINES) {
                lines.remove(0);
            }
        }
    }

    /** A taxi on its way: the ride starts at {@code at}. */
    private record Ride(UUID player, BlockPos from, BlockPos to, Component label, long at, boolean announced) {
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    // Each number serves multiple addresses. Remember only the last board per profession and player.
    private static final Map<UUID, Map<ResourceLocation, Workplace>> BOARD_ADDRESSES = new HashMap<>();
    private static final List<Ride> RIDES = new ArrayList<>();

    private PhoneCalls() {
    }

    @Nullable
    public static Session session(UUID player) {
        return SESSIONS.get(player);
    }

    public static Set<UUID> callers() {
        return Set.copyOf(SESSIONS.keySet());
    }

    // ------------------------------------------------------------------------------------------------ dialing

    public static void dial(ServerPlayer player, String key) {
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        if (SESSIONS.containsKey(player.getUUID())) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.CALL_ALREADY), false);
            return;
        }
        ResourceLocation jobId = NoticeJob.dialedJob(key);
        if (jobId != null) {
            JobDefinition job = JobService.definition(server, jobId);
            if (job == null || !job.listed()) {
                PhoneService.feedback(player, Component.translatable(LCPhoneLang.CALL_UNAVAILABLE), false);
                return;
            }
            Session session = new Session(player.getUUID(), key, job.name(), true, now);
            session.vacancy = new Vacancy(jobId, job, vacancyAddress(player, jobId, job));
            session.connectAt = now + 25;
            SESSIONS.put(player.getUUID(), session);
            sync(player, session);
            return;
        }
        Component name = PhoneContacts.name(player, key);
        if (key.startsWith("svc:")) {
            if (!key.equals(PhoneContacts.POLICE) && !key.equals(PhoneContacts.AMBULANCE) && !key.equals(PhoneContacts.TAXI)) {
                return;
            }
            Session session = new Session(player.getUUID(), key, name, true, now);
            session.connectAt = now + 25;
            SESSIONS.put(player.getUUID(), session);
            sync(player, session);
            return;
        }
        CitizenRecord record = PhoneContacts.knownCitizen(player, key);
        if (record != null) {
            Session session = new Session(player.getUUID(), key, name, true, now);
            session.connectAt = now + 40 + player.getRandom().nextInt(41);
            SESSIONS.put(player.getUUID(), session);
            sync(player, session);
            return;
        }
        UUID other = PhoneContacts.playerOf(key);
        if (other != null && !other.equals(player.getUUID())) {
            Session session = new Session(player.getUUID(), key, name, true, now);
            SESSIONS.put(player.getUUID(), session);
            ServerPlayer target = server.getPlayerList().getPlayer(other);
            if (target == null || !PhoneService.hasWorkingPhone(target)) {
                end(server, session, Component.translatable(LCPhoneLang.CALL_UNAVAILABLE), false);
                return;
            }
            if (SESSIONS.containsKey(other)) {
                end(server, session, Component.translatable(LCPhoneLang.CALL_BUSY), false);
                return;
            }
            Session incoming = new Session(other, PhoneContacts.playerKey(player.getUUID()),
                    Component.literal(player.getGameProfile().getName()), false, now);
            incoming.state = STATE_RINGING;
            incoming.peer = player.getUUID();
            session.peer = other;
            session.connectAt = now + RING_TICKS;
            SESSIONS.put(other, incoming);
            sync(player, session);
            sync(target, incoming);
            return;
        }
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.CALL_UNKNOWN), false);
    }

    /** The other player answers. */
    public static void accept(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.state != STATE_RINGING || session.peer == null) {
            return;
        }
        Session caller = SESSIONS.get(session.peer);
        ServerPlayer other = player.server.getPlayerList().getPlayer(session.peer);
        if (caller == null || other == null) {
            end(player.server, session, Component.translatable(LCPhoneLang.CALL_ENDED), false);
            return;
        }
        long now = player.server.overworld().getGameTime();
        session.state = STATE_ACTIVE;
        session.answeredAt = now;
        caller.state = STATE_ACTIVE;
        caller.answeredAt = now;
        sync(player, session);
        sync(other, caller);
    }

    public static void decline(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.state != STATE_RINGING) {
            return;
        }
        Session caller = session.peer == null ? null : SESSIONS.get(session.peer);
        end(player.server, session, Component.translatable(LCPhoneLang.CALL_DECLINED), false);
        if (caller != null) {
            end(player.server, caller, Component.translatable(LCPhoneLang.CALL_BUSY), false);
        }
    }

    public static void hangUp(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        Session peer = session.peer == null ? null : SESSIONS.get(session.peer);
        end(player.server, session, Component.translatable(LCPhoneLang.CALL_ENDED), false);
        if (peer != null) {
            end(player.server, peer, Component.translatable(LCPhoneLang.CALL_OTHER_HUNG_UP), false);
        }
    }

    /** A line typed in a call between players. */
    public static void say(ServerPlayer player, String text) {
        Session session = SESSIONS.get(player.getUUID());
        String clean = text.strip();
        if (session == null || session.state != STATE_ACTIVE || session.peer == null || clean.isEmpty()) {
            return;
        }
        if (clean.length() > 200) {
            clean = clean.substring(0, 200);
        }
        Session peer = SESSIONS.get(session.peer);
        ServerPlayer other = player.server.getPlayerList().getPlayer(session.peer);
        session.say(true, Component.literal(clean));
        sync(player, session);
        if (peer != null && other != null) {
            peer.say(false, Component.literal(clean));
            sync(other, peer);
        }
    }

    // ------------------------------------------------------------------------------------------------ menu

    public static void option(ServerPlayer player, int index) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.state != STATE_ACTIVE || index < 0 || index >= session.options.size()) {
            return;
        }
        Option option = session.options.get(index);
        session.say(true, option.label());
        MinecraftServer server = player.server;
        if (option.id() >= OPT_TAXI) {
            taxi(player, session, option.id() - OPT_TAXI);
            return;
        }
        switch (option.id()) {
            case OPT_BYE -> {
                session.say(false, Component.translatable(LCPhoneLang.pick(LCPhoneLang.CALL_BYE, player.getRandom())));
                sync(player, session);
                session.autoEndAt = server.overworld().getGameTime() + 30;
                session.options.clear();
                return;
            }
            case OPT_POLICE_FINE -> policeFine(player, session);
            case OPT_POLICE_SURRENDER -> policeSurrender(player, session);
            case OPT_POLICE_PATROL -> policePatrol(player, session);
            case OPT_AMBULANCE -> ambulance(player, session);
            case OPT_JOB_APPLY, OPT_JOB_ROUTE, OPT_JOB_DETAILS -> vacancyOption(player, session, option.id());
            default -> citizenOption(player, session, option.id());
        }
        sync(player, session);
    }

    public static void rememberVacancy(ServerPlayer player, ResourceLocation id, Workplace workplace) {
        BOARD_ADDRESSES.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>()).put(id, workplace);
    }

    @Nullable
    private static Workplace vacancyAddress(ServerPlayer player, ResourceLocation id, JobDefinition job) {
        Workplace saved = BOARD_ADDRESSES.getOrDefault(player.getUUID(), Map.of()).get(id);
        if (saved != null && saved.dimension() == player.level().dimension()) {
            if (saved.city().isEmpty()) {
                return saved;
            }
            CityRecord city = CityRegistry.get(player.server, saved.city().get());
            PlotRecord plot = city == null ? null : city.plot(saved.plot());
            if (plot != null && job.workplaces().contains(plot.type())) {
                return Workplace.ofPlot(city, plot, LCGameplayConfig.JOBS.workAreaMargin.get());
            }
            return null;
        }
        Workplace nearby = JobService.nearestWorkplace(player, job);
        return nearby.city().isPresent() ? nearby : null;
    }

    private static void vacancyMenu(ServerPlayer player, Session session, Vacancy vacancy) {
        JobDefinition job = vacancy.job();
        int rank = JobService.data(player.server).of(player.getUUID()).bestLevel(vacancy.id());
        long wage = job.level(Math.clamp(rank, 0, job.maxLevel())).wage();
        session.say(false, Component.translatable(LCPhoneLang.CALL_JOB_HELLO, job.name(), Money.text(wage, player),
                GameCalendar.formatHour(job.shift().start()), GameCalendar.formatHour(job.shift().end())));
        Workplace workplace = vacancy.workplace();
        if (workplace == null) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_JOB_NO_ADDRESS));
        } else {
            int distance = (int) Math.round(Math.sqrt(workplace.anchor().distSqr(player.blockPosition())));
            session.say(false, Component.translatable(LCLang.FURNITURE_NOTICE_JOB_PLACE,
                    workplace.label(player.server, CitizenNames.languageOf(player)), distance));
            if (LCGameplayConfig.PHONE.remoteJobApplications.get()) {
                session.options.add(new Option(OPT_JOB_APPLY, Component.translatable(LCLang.CENTER_APPLY)));
            } else {
                session.say(false, Component.translatable(LCPhoneLang.UI_JOBS_REMOTE_OFF));
            }
            session.options.add(new Option(OPT_JOB_ROUTE, Component.translatable(LCPhoneLang.OPT_JOB_ROUTE)));
        }
        session.options.add(new Option(OPT_JOB_DETAILS, Component.translatable(LCPhoneLang.OPT_JOB_DETAILS)));
        session.options.add(new Option(OPT_BYE, Component.translatable(LCPhoneLang.OPT_BYE)));
    }

    private static void vacancyOption(ServerPlayer player, Session session, int option) {
        Vacancy vacancy = session.vacancy;
        if (vacancy == null) {
            return;
        }
        Workplace workplace = vacancy.workplace();
        JobDefinition job = vacancy.job();
        if (JobService.definition(player.server, vacancy.id()) != job
                || workplace != null && workplace.dimension() != player.level().dimension()) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_UNAVAILABLE));
            session.options.clear();
            return;
        }
        if (option == OPT_JOB_DETAILS) {
            session.say(false, job.description());
            session.say(false, job.shift().schedule());
            CityRef city = workplace == null ? CityLookup.cityAt(player.serverLevel(), player.blockPosition())
                    : workplace.city().map(CityRef::new).orElseGet(() -> CityLookup.cityAt(player.serverLevel(), workplace.anchor()));
            var checks = JobService.requirements(player, job, city);
            session.say(false, Component.translatable(checks.isEmpty() ? LCLang.CENTER_NO_REQUIREMENTS : LCLang.CENTER_REQUIREMENTS));
            for (var check : checks) {
                session.say(false, Component.literal(check.met() ? "✓ " : "✗ ").append(check.text()));
            }
        } else if (workplace != null && option == OPT_JOB_ROUTE) {
            Component label = job.name().copy().append(" — ").append(workplace.label(player.server, CitizenNames.languageOf(player)));
            PhoneMap.routeTo(player, workplace.anchor(), label);
            session.say(false, Component.translatable(LCLang.FURNITURE_NOTICE_WAYPOINT, job.name()));
        } else if (workplace != null && option == OPT_JOB_APPLY) {
            if (!LCGameplayConfig.PHONE.remoteJobApplications.get()) {
                session.say(false, Component.translatable(LCPhoneLang.UI_JOBS_REMOTE_OFF));
                return;
            }
            Component rejection = JobService.tryApply(player, vacancy.id(), job, workplace);
            if (rejection != null) {
                session.say(false, rejection);
                return;
            }
            session.options.clear();
            session.autoEndAt = player.server.overworld().getGameTime() + 60;
            Component hired = Component.translatable(LCLang.JOB_CENTER_HIRED, job.name());
            session.say(false, hired);
            PhoneService.notify(player.server, player.getUUID(), Component.translatable(LCLang.JOB_TOAST_HIRED),
                    hired, PhoneApp.JOBS, "");
        }
    }

    private static void citizenOption(ServerPlayer player, Session session, int id) {
        CitizenRecord record = PhoneContacts.knownCitizen(player, session.key);
        if (record == null) {
            end(player.server, session, Component.translatable(LCPhoneLang.CALL_ENDED), false);
            return;
        }
        MinecraftServer server = player.server;
        RandomSource random = player.getRandom();
        RelationshipData data = SocialService.relationship(player, record);
        long day = GameCalendar.day(server);
        switch (id) {
            case OPT_CHAT -> {
                session.chatted = true;
                session.say(false, Component.translatable(LCPhoneLang.pick(LCPhoneLang.CALL_CHAT, random)));
                friendlyContact(player, record, data, session.key);
                FamilyService.onTalk(player, record);
                record.adjustMood(2);
            }
            case OPT_MEET -> {
                session.askedMeet = true;
                meet(player, session, record, data);
            }
            case OPT_HELP -> {
                session.askedHelp = true;
                if (data.askedForHelpOn(day)) {
                    session.say(false, Component.translatable(LCPhoneLang.CALL_HELP_ASKED));
                    break;
                }
                data.recordHelpAsked(day);
                ResourceLocation quest = QuestService.remoteOffer(player, record, random);
                if (quest == null || random.nextDouble() >= Math.max(0.5D, LCGameplayConfig.QUESTS.offerChance.get())) {
                    session.say(false, Component.translatable(LCPhoneLang.CALL_HELP_NONE));
                } else {
                    session.say(false, Component.translatable(LCPhoneLang.CALL_HELP_TEXTED));
                    PhoneMessages.questOffer(player, record, quest);
                }
            }
            case OPT_ROMANCE -> {
                session.say(false, Component.translatable(LCPhoneLang.pick(LCPhoneLang.CALL_ROMANCE, random)));
                PhoneProfile profile = PhoneService.profile(player);
                if (profile.callDays.getOrDefault("r:" + session.key, -1L) != day) {
                    profile.callDays.put("r:" + session.key, day);
                    data.addRomance(2);
                    FamilyService.onSocial(player, record, 5);
                }
                record.adjustMood(3);
            }
            case OPT_FAMILY -> {
                FamilyNeed need = FamilyService.pressingNeed(player, record);
                session.say(false, need == null ? Component.translatable(LCPhoneLang.CALL_FAMILY_FINE)
                        : Component.translatable(LCPhoneLang.CALL_FAMILY_NEED, need.component()));
                FamilyService.onTalk(player, record);
            }
            default -> {
            }
        }
        session.options.clear();
        citizenOptions(player, session, record);
    }

    /** Friendship from the first friendly call or text with a citizen per day. */
    static void friendlyContact(ServerPlayer player, CitizenRecord record, RelationshipData data, String key) {
        PhoneProfile profile = PhoneService.profile(player);
        long day = GameCalendar.day(player.server);
        if (profile.callDays.getOrDefault(key, -1L) != day) {
            profile.callDays.put(key, day);
            data.addFriendship(LCGameplayConfig.PHONE.callFriendship.get());
            SocialService.data(player.server).setDirty();
        }
    }

    private static void meet(ServerPlayer player, Session session, CitizenRecord record, RelationshipData data) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        for (PhoneProfile.Meetup meetup : profile.meetups) {
            if (meetup.citizen.equals(record.id())) {
                session.say(false, Component.translatable(LCPhoneLang.CALL_MEET_ALREADY));
                return;
            }
        }
        double chance = 0.45D + data.friendship() / 200.0D + (data.level().isRomantic() ? 0.25D : 0.0D);
        if (record.activity() == CitizenActivity.WORKING || player.getRandom().nextDouble() >= chance) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_MEET_NO));
            return;
        }
        Meeting place = meetingPlace(server, record);
        if (place == null) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_MEET_NO));
            return;
        }
        long now = server.overworld().getGameTime();
        long start = now + 600L;
        long end = start + LCGameplayConfig.PHONE.meetupWindowTicks.get();
        session.say(false, Component.translatable(LCPhoneLang.CALL_MEET_YES, place.label()));
        PhoneMessages.arrangeMeetup(player, record, place.pos(), place.label(), start, end);
    }

    record Meeting(BlockPos pos, Component label) {
    }

    /** Where a citizen likes to meet: the nearest park or square of their city, else their home street. */
    @Nullable
    static Meeting meetingPlace(MinecraftServer server, CitizenRecord record) {
        GlobalPos where = QuestService.positionOf(server, record);
        ServerLevel level = server.getLevel(where.dimension());
        if (level == null) {
            return null;
        }
        CityRecord city = CityRegistry.cityAt(level, where.pos()).orElse(null);
        if (city == null && record.home().isPresent()) {
            city = CityRegistry.cityAt(level, record.home().get().pos()).orElse(null);
        }
        if (city != null) {
            PlotRecord best = null;
            double bestDistance = Double.MAX_VALUE;
            for (PlotRecord plot : city.plots()) {
                if (plot.type() == PlotType.PARK || plot.type() == PlotType.SQUARE) {
                    double distance = plot.bounds().getCenter().distSqr(where.pos());
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = plot;
                    }
                }
            }
            if (best != null) {
                BlockPos center = best.bounds().getCenter();
                BlockPos ground = dev.livingcities.citizen.ai.CitizenPlaces.groundNear(level, center.getX(), center.getZ(), city.baseY());
                return new Meeting(ground != null ? ground : new BlockPos(center.getX(), city.baseY() + 1, center.getZ()),
                        best.type().component());
            }
        }
        BlockPos pos = record.home().map(GlobalPos::pos).orElse(where.pos());
        BlockPos ground = dev.livingcities.citizen.ai.CitizenPlaces.standableNear(level, pos, 6);
        return ground == null ? null : new Meeting(ground, Component.translatable(LCPhoneLang.MEET_PLACE_HOME));
    }

    // ------------------------------------------------------------------------------------------------ services

    private static void serviceOptions(ServerPlayer player, Session session) {
        session.options.clear();
        session.destinations.clear();
        MinecraftServer server = player.server;
        switch (session.key) {
            case PhoneContacts.POLICE -> {
                long fine = CrimeService.fine(server, player.getUUID());
                if (fine > 0) {
                    session.options.add(new Option(OPT_POLICE_FINE, Component.translatable(LCPhoneLang.OPT_POLICE_FINE, Money.text(fine, player))));
                }
                if (CrimeService.isChased(player.getUUID())) {
                    session.options.add(new Option(OPT_POLICE_SURRENDER, Component.translatable(LCPhoneLang.OPT_POLICE_SURRENDER)));
                } else if (!PhoneHelpers.coming(player.getUUID(), PhoneHelpers.Kind.OFFICER)) {
                    session.options.add(new Option(OPT_POLICE_PATROL, Component.translatable(LCPhoneLang.OPT_POLICE_PATROL)));
                }
            }
            case PhoneContacts.AMBULANCE -> {
                if (!PhoneHelpers.coming(player.getUUID(), PhoneHelpers.Kind.PARAMEDIC)) {
                    session.options.add(new Option(OPT_AMBULANCE, Component.translatable(LCPhoneLang.OPT_AMBULANCE,
                            Money.text(LCGameplayConfig.PHONE.ambulanceFee.get(), player))));
                }
            }
            case PhoneContacts.TAXI -> {
                List<Destination> list = taxiDestinations(player);
                for (int i = 0; i < list.size(); i++) {
                    Destination destination = list.get(i);
                    session.destinations.add(destination);
                    session.options.add(new Option(OPT_TAXI + i, Component.translatable(LCPhoneLang.OPT_TAXI,
                            destination.label(), Money.text(destination.fare(), player))));
                }
            }
            default -> {
            }
        }
        session.options.add(new Option(OPT_BYE, Component.translatable(LCPhoneLang.OPT_BYE)));
    }

    private static void policeFine(ServerPlayer player, Session session) {
        long fine = CrimeService.fine(player.server, player.getUUID());
        if (fine <= 0) {
            session.say(false, Component.translatable(LCPhoneLang.POLICE_NO_FINE));
        } else {
            CrimeService.payFine(player, null);
            session.say(false, Component.translatable(LCPhoneLang.POLICE_FINE_PAID, Money.text(fine, player)));
        }
        serviceOptions(player, session);
    }

    private static void policeSurrender(ServerPlayer player, Session session) {
        session.say(false, Component.translatable(LCPhoneLang.POLICE_SURRENDER));
        PhoneHelpers.send(player, PhoneHelpers.Kind.OFFICER, (target, officer) -> {
            if (officer != null) {
                CrimeService.arrest(target, officer);
            } else {
                CrimeService.payFine(target, null);
            }
        });
        serviceOptions(player, session);
    }

    private static void policePatrol(ServerPlayer player, Session session) {
        session.say(false, Component.translatable(LCPhoneLang.POLICE_PATROL));
        PhoneHelpers.send(player, PhoneHelpers.Kind.OFFICER, (target, officer) -> {
            if (officer != null && officer.record() != null) {
                DialogueService.chat(target, DialogueService.nameOf(officer, officer.record(), target),
                        Component.translatable(LCPhoneLang.POLICE_ARRIVED));
            }
        });
        serviceOptions(player, session);
    }

    private static void ambulance(ServerPlayer player, Session session) {
        long now = player.server.overworld().getGameTime();
        PhoneProfile profile = PhoneService.profile(player);
        if (now < profile.ambulanceReadyAt) {
            session.say(false, Component.translatable(LCPhoneLang.AMBULANCE_BUSY, Math.max(1L, (profile.ambulanceReadyAt - now) / 20L)));
            serviceOptions(player, session);
            return;
        }
        long fee = LCGameplayConfig.PHONE.ambulanceFee.get();
        if (fee > 0 && !BankService.charge(player, fee, TransactionType.AMBULANCE, "")) {
            session.say(false, Component.translatable(LCPhoneLang.AMBULANCE_NO_MONEY, Money.text(fee, player)));
            serviceOptions(player, session);
            return;
        }
        profile.ambulanceReadyAt = now + LCGameplayConfig.PHONE.ambulanceCooldownTicks.get();
        session.say(false, Component.translatable(LCPhoneLang.AMBULANCE_SENT));
        PhoneHelpers.send(player, PhoneHelpers.Kind.PARAMEDIC, (target, paramedic) -> heal(target, paramedic));
        serviceOptions(player, session);
    }

    private static void heal(ServerPlayer player, @Nullable CitizenEntity paramedic) {
        for (ServerPlayer patient : player.serverLevel().getPlayers(other -> other.distanceToSqr(player) <= 64.0D)) {
            patient.setHealth(patient.getMaxHealth());
            patient.removeEffect(MobEffects.POISON);
            patient.removeEffect(MobEffects.WITHER);
            patient.removeEffect(MobEffects.HUNGER);
            patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            patient.clearFire();
            patient.displayClientMessage(Component.translatable(LCPhoneLang.AMBULANCE_HEALED), true);
        }
        if (paramedic != null && paramedic.record() != null) {
            DialogueService.chat(player, DialogueService.nameOf(paramedic, paramedic.record(), player),
                    Component.translatable(LCPhoneLang.AMBULANCE_ARRIVED));
        }
    }

    // ------------------------------------------------------------------------------------------------ taxi

    /** Places the taxi goes for this player, nearest first: homes, jobs, saved places, friends sharing, cities. */
    static List<Destination> taxiDestinations(ServerPlayer player) {
        MinecraftServer server = player.server;
        String language = CitizenNames.languageOf(player);
        BlockPos from = player.blockPosition();
        List<Destination> list = new ArrayList<>();
        for (PropertyInfo home : FamilyService.homesOf(server, player.getUUID())) {
            list.add(destination(Component.translatable(LCPhoneLang.TAXI_HOME, home.labelWithCity(language)), home.entrance(), from));
        }
        for (dev.livingcities.job.Employment employment : JobService.data(server).of(player.getUUID()).jobs) {
            dev.livingcities.job.JobDefinition definition = JobService.definition(server, employment.job);
            if (definition != null && employment.workplace.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                list.add(destination(Component.translatable(LCPhoneLang.TAXI_JOB, definition.name()), employment.workplace.anchor(), from));
            }
        }
        for (PhoneProfile.Pin pin : PhoneService.profile(player).pins) {
            list.add(destination(Component.translatable(LCPhoneLang.TAXI_PIN, pin.name()), pin.pos(), from));
        }
        for (PhoneProfile.Pin friend : PhoneMap.friendsSharing(player)) {
            list.add(destination(Component.translatable(LCPhoneLang.TAXI_FRIEND, friend.name()), friend.pos(), from));
        }
        for (CityRecord city : CityRegistry.data(server).cities()) {
            BlockPos center = city.bounds().getCenter();
            list.add(destination(Component.translatable(LCPhoneLang.TAXI_CITY, city.name(language)),
                    new BlockPos(center.getX(), city.baseY() + 1, center.getZ()), from));
        }
        list.removeIf(destination -> destination.pos().distSqr(from) < 24 * 24);
        if (list.size() > MAX_TAXI_DESTINATIONS) {
            list.sort(java.util.Comparator.comparingDouble(destination -> destination.pos().distSqr(from)));
            list = new ArrayList<>(list.subList(0, MAX_TAXI_DESTINATIONS));
        }
        return list;
    }

    private static Destination destination(Component label, BlockPos to, BlockPos from) {
        double distance = Math.sqrt(to.distSqr(from));
        long fare = LCGameplayConfig.PHONE.taxiBaseFare.get() + Math.round(distance * LCGameplayConfig.PHONE.taxiPerBlock.get());
        return new Destination(label, to.immutable(), fare);
    }

    private static void taxi(ServerPlayer player, Session session, int index) {
        if (index < 0 || index >= session.destinations.size()) {
            return;
        }
        for (Ride ride : RIDES) {
            if (ride.player().equals(player.getUUID())) {
                session.say(false, Component.translatable(LCPhoneLang.TAXI_ALREADY));
                sync(player, session);
                return;
            }
        }
        Destination destination = session.destinations.get(index);
        if (!BankService.charge(player, destination.fare(), TransactionType.TAXI, destination.label().getString())) {
            session.say(false, Component.translatable(LCPhoneLang.TAXI_NO_MONEY, Money.text(destination.fare(), player)));
            sync(player, session);
            return;
        }
        long now = player.server.overworld().getGameTime();
        int wait = LCGameplayConfig.PHONE.taxiWaitTicks.get();
        session.say(false, Component.translatable(LCPhoneLang.TAXI_COMING, Math.max(1, wait / 20)));
        session.options.clear();
        session.options.add(new Option(OPT_BYE, Component.translatable(LCPhoneLang.OPT_BYE)));
        session.autoEndAt = now + 60;
        sync(player, session);
        RIDES.add(new Ride(player.getUUID(), player.blockPosition(), destination.pos(), destination.label(), now + wait, false));
    }

    private static void tickRides(MinecraftServer server, long now) {
        Iterator<Ride> iterator = RIDES.iterator();
        List<Ride> next = new ArrayList<>();
        while (iterator.hasNext()) {
            Ride ride = iterator.next();
            if (now < ride.at()) {
                continue;
            }
            iterator.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(ride.player());
            if (player == null) {
                continue;
            }
            if (!ride.announced()) {
                // The taxi pulls up: the screen fades out, the trip itself happens a moment later.
                CompoundTag tag = new CompoundTag();
                PhoneNbt.put(tag, "label", ride.label(), server);
                tag.putInt("ticks", RIDE_FADE_TICKS * 2);
                List<ServerPlayer> riders = riders(player);
                for (ServerPlayer rider : riders) {
                    PhoneService.send(rider, "ride", tag);
                }
                player.displayClientMessage(Component.translatable(LCPhoneLang.TAXI_ARRIVED, ride.label()), true);
                next.add(new Ride(ride.player(), ride.from(), ride.to(), ride.label(), now + RIDE_FADE_TICKS, true));
                continue;
            }
            ServerLevel level = server.overworld();
            BlockPos target = landing(level, ride.to());
            List<ServerPlayer> riders = riders(player);
            for (ServerPlayer rider : riders) {
                if (rider.isPassenger()) {
                    rider.stopRiding();
                }
                double offset = rider == player ? 0.0D : 1.0D;
                rider.teleportTo(level, target.getX() + 0.5D + offset, target.getY(), target.getZ() + 0.5D, rider.getYRot(), rider.getXRot());
                rider.displayClientMessage(Component.translatable(LCPhoneLang.TAXI_DONE, ride.label()), true);
            }
        }
        RIDES.addAll(next);
    }

    /** The player and LAN friends standing right next to them (they ride along for free). */
    private static List<ServerPlayer> riders(ServerPlayer player) {
        List<ServerPlayer> riders = new ArrayList<>();
        riders.add(player);
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other != player && other.distanceToSqr(player) <= 16.0D && !other.isSpectator()) {
                riders.add(other);
            }
        }
        return riders;
    }

    /** A safe spot to step out of the taxi at the destination. */
    private static BlockPos landing(ServerLevel level, BlockPos to) {
        level.getChunk(to.getX() >> 4, to.getZ() >> 4);
        BlockPos stand = dev.livingcities.citizen.ai.CitizenPlaces.standableNear(level, to, 3);
        if (stand != null) {
            return stand;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to.getX(), to.getZ());
        return new BlockPos(to.getX(), Math.max(y, level.getMinBuildHeight() + 1), to.getZ());
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server, long now) {
        if (!RIDES.isEmpty()) {
            tickRides(server, now);
        }
        if (SESSIONS.isEmpty()) {
            return;
        }
        for (Session session : List.copyOf(SESSIONS.values())) {
            if (SESSIONS.get(session.owner) != session) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(session.owner);
            if (player == null) {
                SESSIONS.remove(session.owner);
                continue;
            }
            if (session.autoEndAt > 0 && now >= session.autoEndAt) {
                end(server, session, Component.translatable(LCPhoneLang.CALL_ENDED), false);
                continue;
            }
            if (session.state == STATE_DIALING && session.connectAt > 0 && now >= session.connectAt) {
                if (session.peer != null) {
                    // A player did not answer in time.
                    Session incoming = SESSIONS.get(session.peer);
                    end(server, session, Component.translatable(LCPhoneLang.CALL_NO_ANSWER), false);
                    if (incoming != null) {
                        end(server, incoming, Component.translatable(LCPhoneLang.CALL_MISSED), true);
                    }
                } else {
                    connect(player, session, now);
                }
            }
        }
    }

    /** A citizen or service picks up (or not). */
    private static void connect(ServerPlayer player, Session session, long now) {
        MinecraftServer server = player.server;
        RandomSource random = player.getRandom();
        if (session.vacancy != null) {
            session.state = STATE_ACTIVE;
            session.answeredAt = now;
            vacancyMenu(player, session, session.vacancy);
            sync(player, session);
            return;
        }
        if (session.key.startsWith("svc:")) {
            session.state = STATE_ACTIVE;
            session.answeredAt = now;
            session.say(false, Component.translatable(switch (session.key) {
                case PhoneContacts.POLICE -> LCPhoneLang.POLICE_HELLO;
                case PhoneContacts.AMBULANCE -> LCPhoneLang.AMBULANCE_HELLO;
                default -> PhoneCalls.taxiDestinations(player).isEmpty() ? LCPhoneLang.TAXI_HELLO_NOWHERE : LCPhoneLang.TAXI_HELLO;
            }));
            serviceOptions(player, session);
            sync(player, session);
            return;
        }
        CitizenRecord record = PhoneContacts.knownCitizen(player, session.key);
        if (record == null) {
            end(server, session, Component.translatable(LCPhoneLang.CALL_UNAVAILABLE), false);
            return;
        }
        double hour = GameCalendar.hourOf(server.overworld().getDayTime());
        if (record.activity() == CitizenActivity.SLEEPING || hour >= 23.0D || hour < 6.0D) {
            end(server, session, Component.translatable(LCPhoneLang.CALL_NO_ANSWER), false);
            PhoneMessages.missedCallText(player, record);
            return;
        }
        session.state = STATE_ACTIVE;
        session.answeredAt = now;
        RelationshipData data = SocialService.relationship(player, record);
        if (record.activity() == CitizenActivity.WORKING && random.nextDouble() < 0.4D) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_AT_WORK));
            session.autoEndAt = now + 70;
            sync(player, session);
            return;
        }
        if (data.isAngry(now) || data.friendship() < -30) {
            session.say(false, Component.translatable(LCPhoneLang.CALL_ANGRY));
            session.autoEndAt = now + 60;
            sync(player, session);
            return;
        }
        String[] hello = data.level().isRomantic() ? LCPhoneLang.CALL_HELLO_LOVE
                : data.level().atLeast(Relationship.FRIEND) || FamilyService.isFamilyOf(player, record) ? LCPhoneLang.CALL_HELLO_FRIEND
                : LCPhoneLang.CALL_HELLO;
        session.say(false, Component.translatable(LCPhoneLang.pick(hello, random), player.getGameProfile().getName()));
        citizenOptions(player, session, record);
        sync(player, session);
    }

    private static void citizenOptions(ServerPlayer player, Session session, CitizenRecord record) {
        session.options.clear();
        RelationshipData data = SocialService.relationship(player, record);
        if (!session.chatted) {
            session.options.add(new Option(OPT_CHAT, Component.translatable(LCPhoneLang.OPT_CHAT)));
        }
        if (!session.askedMeet && record.ageGroup() != dev.livingcities.citizen.AgeGroup.CHILD) {
            session.options.add(new Option(OPT_MEET, Component.translatable(LCPhoneLang.OPT_MEET)));
        }
        if (!session.askedHelp) {
            session.options.add(new Option(OPT_HELP, Component.translatable(LCPhoneLang.OPT_HELP)));
        }
        if (data.level().isRomantic() || FamilyService.isFiance(player, record)) {
            session.options.add(new Option(OPT_ROMANCE, Component.translatable(LCPhoneLang.OPT_ROMANCE)));
        }
        if (FamilyService.isFamilyOf(player, record)) {
            session.options.add(new Option(OPT_FAMILY, Component.translatable(LCPhoneLang.OPT_FAMILY)));
        }
        session.options.add(new Option(OPT_BYE, Component.translatable(LCPhoneLang.OPT_BYE)));
    }

    // ------------------------------------------------------------------------------------------------ ending

    /** Ends one side of a call: logs it, tells the client and forgets the session. */
    private static void end(MinecraftServer server, Session session, Component reason, boolean missed) {
        if (SESSIONS.get(session.owner) == session) {
            SESSIONS.remove(session.owner);
        }
        long now = server.overworld().getGameTime();
        int seconds = session.answeredAt > 0 ? (int) ((now - session.answeredAt) / 20L) : 0;
        int type = session.outgoing ? 0 : missed || session.answeredAt == 0 ? 2 : 1;
        PhoneProfile owner = PhoneService.data(server).existing(session.owner);
        if (owner != null) {
            owner.logCall(new PhoneProfile.CallEntry(session.key, session.name, now, type, seconds));
            PhoneService.data(server).setDirty();
        }
        session.state = STATE_ENDED;
        ServerPlayer player = server.getPlayerList().getPlayer(session.owner);
        if (player != null) {
            CompoundTag tag = state(server, session);
            PhoneNbt.put(tag, "reason", reason, server);
            PhoneService.send(player, "call", tag);
            PhoneService.refreshIfViewing(player, PhoneApp.PHONE);
            if (type == 2) {
                PhoneService.notify(server, session.owner, Component.translatable(LCPhoneLang.NOTIFY_MISSED_CALL), session.name,
                        PhoneApp.PHONE, "");
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        BOARD_ADDRESSES.remove(player.getUUID());
        Session session = SESSIONS.remove(player.getUUID());
        RIDES.removeIf(ride -> ride.player().equals(player.getUUID()));
        if (session != null && session.peer != null) {
            Session peer = SESSIONS.get(session.peer);
            if (peer != null) {
                end(player.server, peer, Component.translatable(LCPhoneLang.CALL_OTHER_HUNG_UP), peer.state == STATE_RINGING);
            }
        }
    }

    public static void onPhoneDied(ServerPlayer player) {
        if (SESSIONS.containsKey(player.getUUID())) {
            hangUp(player);
        }
    }

    public static void onServerStopped() {
        BOARD_ADDRESSES.clear();
        SESSIONS.clear();
        RIDES.clear();
    }

    // ------------------------------------------------------------------------------------------------ client data

    private static void sync(ServerPlayer player, Session session) {
        PhoneService.send(player, "call", state(player.server, session));
    }

    private static CompoundTag state(MinecraftServer server, Session session) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", session.key);
        PhoneNbt.put(tag, "name", session.name, server);
        tag.putInt("state", session.state);
        tag.putBoolean("outgoing", session.outgoing);
        tag.putLong("answered", session.answeredAt);
        tag.putBoolean("player", session.peer != null);
        ServerPlayer owner = server.getPlayerList().getPlayer(session.owner);
        if (owner != null) {
            CitizenRecord record = PhoneContacts.citizenOf(session.key) == null ? null : PhoneContacts.knownCitizen(owner, session.key);
            if (record != null) {
                record.writePortrait(tag);
            }
            PhoneProfile profile = PhoneService.existing(server, session.owner);
            tag.putInt("ringtone", profile == null ? 0 : profile.ringtone);
        }
        ListTag lines = new ListTag();
        for (Line line : session.lines) {
            CompoundTag entry = new CompoundTag();
            entry.putBoolean("mine", line.mine());
            PhoneNbt.put(entry, "text", line.text(), server);
            lines.add(entry);
        }
        tag.put("lines", lines);
        ListTag options = new ListTag();
        for (Option option : session.options) {
            options.add(StringTag.valueOf(Component.Serializer.toJson(option.label(), server.registryAccess())));
        }
        tag.put("options", options);
        return tag;
    }

    /** The call log of the Phone app; opening it marks missed calls as seen. */
    public static CompoundTag logState(ServerPlayer player) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        ListTag list = new ListTag();
        for (int i = 0; i < profile.calls.size(); i++) {
            PhoneProfile.CallEntry call = profile.calls.get(i);
            CompoundTag entry = new CompoundTag();
            entry.putString("key", call.key());
            PhoneNbt.put(entry, "name", call.name(), server);
            entry.putLong("time", call.time());
            entry.putInt("type", call.type());
            entry.putInt("seconds", call.seconds());
            list.add(entry);
            if (call.type() == 2) {
                profile.calls.set(i, new PhoneProfile.CallEntry(call.key(), call.name(), call.time(), 3, call.seconds()));
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("calls", list);
        tag.putLong("now", server.overworld().getGameTime());
        PhoneService.sendBadges(player);
        return tag;
    }

    /** Test helper: makes a dialing call connect now. */
    static void connectNowForTest(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && session.state == STATE_DIALING && session.peer == null) {
            connect(player, session, player.server.overworld().getGameTime());
        }
    }

    /** Test helper: forgets the player's call and rides. */
    static void clearForTest(UUID player) {
        BOARD_ADDRESSES.remove(player);
        SESSIONS.remove(player);
        RIDES.removeIf(ride -> ride.player().equals(player));
    }

    /** Test helper: the menu labels of the player's call. */
    static List<String> optionsForTest(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        List<String> labels = new ArrayList<>();
        if (session != null) {
            session.options.forEach(option -> labels.add(option.label().getString()));
        }
        return labels;
    }
}
