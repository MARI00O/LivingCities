package dev.livingcities.dialogue;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.job.JobInterviews;
import dev.livingcities.job.JobService;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.MoodLevel;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.ai.CitizenRoutineGoal;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.economy.Money;
import dev.livingcities.family.FamilyMenu;
import dev.livingcities.family.FamilyNeed;
import dev.livingcities.family.FamilyRole;
import dev.livingcities.family.FamilyService;
import dev.livingcities.family.Household;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.DialogueClosePayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.quest.QuestParcelItem;
import dev.livingcities.quest.QuestService;
import dev.livingcities.shop.ShopBlockEntity;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.ReputationLevel;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server side of conversations. A citizen talks with one player at a time; the session keeps what the dialogue
 * screen shows (last line, offered quest, quest buttons) and ends when the player leaves, closes the screen, stays
 * idle for too long or the citizen disappears. Call only on the server thread.
 */
public final class DialogueService {
    private static final int TICK_INTERVAL = 10;
    private static final int PAUSE_TICKS = 40;
    private static final int MAX_WALK_FRIENDSHIP = 6;
    private static final int TICKS_PER_MINUTE = 1_200;
    private static final int ANGRY_FRIENDSHIP = -60;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<CitizenId, UUID> TALKING = new HashMap<>();
    private static final Map<CitizenId, Walk> WALKS = new HashMap<>();

    private DialogueService() {
    }

    private static final class Session {
        final CitizenId citizen;
        final int entityId;
        long lastAction;
        Component line = Component.empty();
        @Nullable
        Component status;
        boolean statusError;
        @Nullable
        ResourceLocation offer;
        List<UUID> questButtons = List.of();

        Session(CitizenId citizen, int entityId, long now) {
            this.citizen = citizen;
            this.entityId = entityId;
            this.lastAction = now;
        }

        void status(Component text, boolean error) {
            status = text;
            statusError = error;
        }
    }

    private static final class Walk {
        final UUID player;
        final long started;
        int gained;

        Walk(UUID player, long started) {
            this.player = player;
            this.started = started;
        }
    }

    // ------------------------------------------------------------------------------------------------ opening

    /** Right-click on a citizen. */
    public static void open(ServerPlayer player, CitizenEntity citizen) {
        CitizenRecord record = citizen.record();
        if (record == null || !(citizen.level() instanceof ServerLevel level)) {
            return;
        }
        Component name = nameOf(citizen, record, player);
        if (citizen.isSleeping()) {
            player.displayClientMessage(Component.translatable(LCLang.CITIZEN_ASLEEP, name).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        // Walking up to the officer who is chasing you is a surrender.
        if (player.getUUID().equals(citizen.chaseTarget())) {
            CrimeService.arrest(player, citizen);
            return;
        }
        UUID busyWith = TALKING.get(record.id());
        if (busyWith != null && !busyWith.equals(player.getUUID())) {
            ServerPlayer other = level.getServer().getPlayerList().getPlayer(busyWith);
            if (other != null && SESSIONS.containsKey(busyWith)) {
                player.displayClientMessage(Component.translatable(LCLang.DIALOGUE_BUSY, name, other.getDisplayName())
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            end(level.getServer(), busyWith, false, false);
        }
        Session previous = SESSIONS.get(player.getUUID());
        if (previous != null && !previous.citizen.equals(record.id())) {
            end(level.getServer(), player.getUUID(), true, false);
        }

        DialogueEnv env = DialogueEnv.of(player, citizen, record);
        if (isAfraid(env)) {
            chat(player, name, DialogueLibrary.say(DialogueContext.AFRAID, env, name));
            citizen.fleeFrom(player.getUUID(), Math.max(200, LCGameplayConfig.CRIME.fearTicks.get() / 4));
            return;
        }

        Session session = SESSIONS.get(player.getUUID());
        boolean fresh = session == null;
        if (fresh) {
            session = new Session(record.id(), citizen.getId(), level.getGameTime());
            SESSIONS.put(player.getUUID(), session);
            TALKING.put(record.id(), player.getUUID());
            citizen.setTalkingWith(player.getUUID());
        }
        session.lastAction = level.getGameTime();
        session.offer = null;
        session.status = null;
        citizen.onTalkedTo(player);
        long fine = CrimeService.fine(player.server, player.getUUID());
        if (record.isPolice() && fine > 0) {
            session.line = DialogueLibrary.say(DialogueContext.POLICE_ARREST, env, name, Money.text(fine, player));
        } else if (isAngry(env)) {
            session.line = DialogueLibrary.say(DialogueContext.ANGRY, env, name);
        } else {
            session.line = familyGreeting(player, record, env, name);
        }
        send(player, citizen, record, session, env);
    }

    // ------------------------------------------------------------------------------------------------ requests

    /** A button in the dialogue screen. */
    public static void handle(ServerPlayer player, int entityId, DialogueRequest request, int arg) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.entityId != entityId) {
            return;
        }
        CitizenEntity citizen = loadedCitizen(player, session);
        CitizenRecord record = citizen == null ? null : citizen.record();
        if (citizen == null || record == null || !inRange(player, citizen)) {
            end(player.server, player.getUUID(), true, false);
            return;
        }
        if (request == DialogueRequest.CLOSE) {
            end(player.server, player.getUUID(), false, arg == 1);
            return;
        }
        ServerLevel level = player.serverLevel();
        session.lastAction = level.getGameTime();
        session.status = null;
        DialogueEnv env = DialogueEnv.of(player, citizen, record);
        Component name = nameOf(citizen, record, player);
        int options = options(env, citizen);
        int friendshipBefore = env.relationship().friendship();
        int romanceBefore = env.relationship().romance();

        switch (request) {
            case TALK -> {
                if (!DialogueOption.TALK.in(options)) {
                    return;
                }
                RelationshipData data = env.relationship();
                int talks = data.recordTalk(env.day());
                if (talks <= LCGameplayConfig.SOCIAL.dailyTalkLimit.get()) {
                    data.addFriendship(LCGameplayConfig.SOCIAL.talkFriendship.get());
                }
                data.setFlag("introduced", true);
                citizen.onTalkedTo(player);
                boolean family = FamilyService.onTalk(player, record);
                session.line = DialogueLibrary.say(family ? DialogueContext.FAMILY_TALK : DialogueContext.TALK, env, name);
            }
            case DIRECTIONS -> {
                if (!DialogueOption.DIRECTIONS.in(options) || arg < 0 || arg >= PlaceKind.values().length) {
                    return;
                }
                directions(player, citizen, record, session, env, name, PlaceKind.values()[arg]);
            }
            case TRADE -> {
                if (!DialogueOption.TRADE.in(options)) {
                    return;
                }
                if (trade(player, citizen, record, session, env, name)) {
                    return;
                }
            }
            case HELP -> {
                if (!DialogueOption.HELP.in(options)) {
                    return;
                }
                QuestService.HelpResult result = QuestService.offerHelp(player, citizen, record, env);
                session.offer = result.quest();
                session.line = switch (result.kind()) {
                    case OFFER -> DialogueLibrary.say(DialogueContext.HELP_OFFER, env, name, result.title());
                    case ALREADY -> DialogueLibrary.say(DialogueContext.HELP_ALREADY, env, name, result.title());
                    case LIMIT -> DialogueLibrary.say(DialogueContext.HELP_LIMIT, env, name);
                    case NONE, FULL -> DialogueLibrary.say(DialogueContext.HELP_NONE, env, name);
                };
                if (result.status() != null) {
                    session.status(result.status(), true);
                }
            }
            case ACCEPT_QUEST -> {
                if (session.offer == null) {
                    return;
                }
                QuestService.AcceptResult result = QuestService.accept(player, citizen, record, session.offer);
                session.offer = null;
                if (result.error() != null) {
                    session.status(result.error(), true);
                    session.line = DialogueLibrary.say(DialogueContext.HELP_NONE, env, name);
                } else {
                    session.line = DialogueLibrary.say(DialogueContext.QUEST_ACCEPTED, env, name, result.title());
                    session.status(Component.translatable(LCLang.DIALOGUE_QUEST_ADDED,
                            Component.keybind(LCLang.KEY_QUEST_LOG)), false);
                }
            }
            case DECLINE_QUEST -> {
                if (session.offer == null) {
                    return;
                }
                session.offer = null;
                session.line = DialogueLibrary.say(DialogueContext.QUEST_DECLINED, env, name);
            }
            case QUEST -> {
                if (arg < 0 || arg >= session.questButtons.size()) {
                    return;
                }
                QuestService.ButtonResult result = QuestService.pressButton(player, citizen, record, env,
                        session.questButtons.get(arg), name);
                if (result.line() != null) {
                    session.line = result.line();
                }
                if (result.status() != null) {
                    session.status(result.status(), result.error());
                }
            }
            case GIFT -> {
                if (!DialogueOption.GIFT.in(options)) {
                    return;
                }
                gift(player, citizen, record, session, env, name);
            }
            case FLIRT -> {
                if (!DialogueOption.FLIRT.in(options)) {
                    return;
                }
                flirt(player, record, session, env, name);
            }
            case INVITE -> {
                if (!DialogueOption.INVITE.in(options)) {
                    return;
                }
                invite(player, citizen, record, session, env, name);
            }
            case STOP_WALK -> {
                if (!DialogueOption.STOP_WALK.in(options)) {
                    return;
                }
                citizen.setFollowing(null, 0L);
                WALKS.remove(record.id());
                session.line = DialogueLibrary.say(DialogueContext.INVITE_END, env, name);
            }
            case ASK_OUT -> {
                if (!DialogueOption.ASK_OUT.in(options)) {
                    return;
                }
                if (SocialService.canAskOut(player, record, env.relationship())) {
                    env.relationship().setBond(Relationship.PARTNER);
                    record.adjustMood(15);
                    session.line = DialogueLibrary.say(DialogueContext.PARTNER_YES, env, name);
                    level.playSound(null, citizen.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.2F);
                } else {
                    session.line = DialogueLibrary.say(DialogueContext.PARTNER_NO, env, name);
                }
            }
            case ASK_JOB -> {
                if (!DialogueOption.ASK_JOB.in(options)) {
                    return;
                }
                applyJobResult(session, JobInterviews.ask(player, record, env, name));
            }
            case INTERVIEW_ANSWER -> applyJobResult(session, JobInterviews.answer(player, record, env, name, arg));
            case JOB_LISTINGS -> {
                if (!DialogueOption.JOB_LISTINGS.in(options)) {
                    return;
                }
                chat(player, name, DialogueLibrary.say(DialogueContext.JOB_LISTINGS, env, name));
                end(player.server, player.getUUID(), false, false);
                JobService.openCenter(player, player.blockPosition());
                return;
            }
            case PROPERTY_LISTINGS -> {
                if (!DialogueOption.PROPERTY_LISTINGS.in(options)) {
                    return;
                }
                chat(player, name, DialogueLibrary.say(DialogueContext.PROPERTY_LISTINGS, env, name));
                end(player.server, player.getUUID(), false, false);
                dev.livingcities.property.PropertyService.openAgency(player, player.blockPosition(), 0);
                return;
            }
            case PROPOSE -> {
                if (!DialogueOption.PROPOSE.in(options)) {
                    return;
                }
                FamilyService.ProposalResult result = FamilyService.propose(player, citizen, record, env.relationship());
                session.line = DialogueLibrary.say(switch (result) {
                    case YES -> DialogueContext.PROPOSAL_YES;
                    case NO -> DialogueContext.PROPOSAL_NO;
                    case NO_RING -> DialogueContext.PROPOSAL_NO_RING;
                }, env, name);
                if (result == FamilyService.ProposalResult.NO_RING) {
                    session.status(Component.translatable(LCLang.FAMILY_RING_NEEDED), true);
                } else if (result == FamilyService.ProposalResult.YES) {
                    session.status(Component.translatable(LCLang.FAMILY_ENGAGED_STATUS, Component.keybind(LCLang.KEY_FAMILY)), false);
                }
            }
            case FAMILY -> {
                if (!DialogueOption.FAMILY.in(options)) {
                    return;
                }
                end(player.server, player.getUUID(), true, false);
                FamilyMenu.open(player);
                return;
            }
            case MEAL -> {
                if (!DialogueOption.MEAL.in(options)) {
                    return;
                }
                session.line = DialogueLibrary.say(switch (FamilyService.shareMeal(player, record)) {
                    case DONE -> DialogueContext.FAMILY_MEAL;
                    case ALREADY -> DialogueContext.FAMILY_MEAL_DONE;
                    case NO_FOOD, NOT_POSSIBLE -> DialogueContext.FAMILY_NO_FOOD;
                }, env, name);
            }
            case PLAY -> {
                if (!DialogueOption.PLAY.in(options)) {
                    return;
                }
                session.line = DialogueLibrary.say(FamilyService.play(player, citizen, record) == FamilyService.Answer.DONE
                        ? DialogueContext.FAMILY_PLAY : DialogueContext.FAMILY_PLAY_DONE, env, name);
            }
            case HOMEWORK -> {
                if (!DialogueOption.HOMEWORK.in(options)) {
                    return;
                }
                session.line = DialogueLibrary.say(FamilyService.homework(player, record) == FamilyService.Answer.DONE
                        ? DialogueContext.FAMILY_HOMEWORK : DialogueContext.FAMILY_HOMEWORK_DONE, env, name);
            }
            case PAY_FINE -> {
                if (!DialogueOption.PAY_FINE.in(options)) {
                    return;
                }
                long paid = CrimeService.payFine(player, citizen);
                session.line = DialogueLibrary.say(DialogueContext.POLICE_PAID, env, name, Money.text(paid, player));
            }
            default -> {
                return;
            }
        }
        if (session.status == null) {
            int friendshipDelta = env.relationship().friendship() - friendshipBefore;
            int romanceDelta = env.relationship().romance() - romanceBefore;
            if (friendshipDelta != 0) {
                session.status(Component.translatable(friendshipDelta > 0 ? LCLang.DIALOGUE_FRIENDSHIP_UP : LCLang.DIALOGUE_FRIENDSHIP_DOWN,
                        Math.abs(friendshipDelta)), friendshipDelta < 0);
            } else if (romanceDelta > 0) {
                session.status(Component.translatable(LCLang.DIALOGUE_ROMANCE_UP, romanceDelta), false);
            }
        }
        if (SESSIONS.get(player.getUUID()) == session) {
            send(player, citizen, record, session, DialogueEnv.of(player, citizen, record));
        }
    }

    private static void directions(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, Session session,
                                   DialogueEnv env, Component name, PlaceKind kind) {
        if (!kind.offersDirections()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int radius = LCGameplayConfig.SOCIAL.directionsRadius.get();
        Optional<BlockPos> found = kind.find(level, record, citizen.blockPosition(), radius, 0);
        Component place = kind.component();
        if (found.isEmpty()) {
            session.line = DialogueLibrary.say(DialogueContext.DIRECTIONS_UNKNOWN, env, name, place);
            return;
        }
        BlockPos pos = found.get();
        double dx = pos.getX() + 0.5D - player.getX();
        double dz = pos.getZ() + 0.5D - player.getZ();
        int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        int rounded = distance < 20 ? distance : (distance + 5) / 10 * 10;
        session.line = DialogueLibrary.say(DialogueContext.DIRECTIONS_FOUND, env, name, place, rounded, compass(dx, dz));
        LCNetwork.sendToPlayer(player, new WaypointPayload(pos, place, LCGameplayConfig.SOCIAL.waypointTicks.get()));
        session.status(Component.translatable(LCLang.DIALOGUE_WAYPOINT_SET), false);
    }

    /** Eight-way compass direction (north = −Z). */
    public static Component compass(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        int index = Math.floorMod((int) Math.round(angle / 45.0D), 8);
        return Component.translatable(LCLang.DIRECTIONS[index]);
    }

    /** @return {@code true} when the conversation ended because the shop opened */
    private static boolean trade(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, Session session,
                                 DialogueEnv env, Component name) {
        Optional<GlobalPos> counter = record.workplace();
        if (counter.isPresent() && counter.get().dimension() == player.level().dimension()
                && citizen.isWorkingAt(counter.get().pos())
                && player.level().getBlockEntity(counter.get().pos()) instanceof ShopBlockEntity shop) {
            end(player.server, player.getUUID(), true, false);
            shop.open(player);
            return true;
        }
        session.line = DialogueLibrary.say(DialogueContext.TRADE_CLOSED, env, name,
                GameCalendar.formatHour(LCGameplayConfig.CITIZENS.workStartHour.get()),
                GameCalendar.formatHour(LCGameplayConfig.CITIZENS.workEndHour.get()));
        return false;
    }

    private static void gift(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, Session session,
                             DialogueEnv env, Component name) {
        ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
        RelationshipData data = env.relationship();
        if (stack.isEmpty() || stack.getItem() instanceof QuestParcelItem) {
            session.line = DialogueLibrary.say(DialogueContext.GIFT_NONE, env, name);
            session.status(Component.translatable(LCLang.DIALOGUE_GIFT_HINT), true);
            return;
        }
        if (data.giftsToday(env.day()) >= LCGameplayConfig.SOCIAL.giftsPerDay.get()) {
            session.line = DialogueLibrary.say(DialogueContext.GIFT_LIMIT, env, name);
            return;
        }
        GiftTaste taste = GiftTaste.of(record, stack);
        Component item = stack.getHoverName().copy();
        stack.shrink(1);
        data.recordGift(env.day());
        data.addFriendship(taste.friendship());
        record.adjustMood(switch (taste) {
            case LOVED -> 10;
            case LIKED -> 5;
            case NEUTRAL -> 2;
            case DISLIKED -> -4;
        });
        if (taste == GiftTaste.LOVED || taste == GiftTaste.LIKED) {
            data.calmDown();
        }
        if (citizen.level() instanceof ServerLevel level) {
            level.playSound(null, citizen.blockPosition(), taste == GiftTaste.DISLIKED
                    ? SoundEvents.VILLAGER_NO : SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.0F);
            if (taste == GiftTaste.LOVED) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, citizen.getX(),
                        citizen.getEyeY() + 0.4D, citizen.getZ(), 3, 0.3D, 0.2D, 0.3D, 0.0D);
            }
        }
        if (taste != GiftTaste.DISLIKED) {
            FamilyService.onSocial(player, record, taste == GiftTaste.LOVED ? 15 : 8);
        }
        session.line = DialogueLibrary.say(taste.context(), env, name, item);
    }

    private static void flirt(ServerPlayer player, CitizenRecord record, Session session, DialogueEnv env, Component name) {
        RelationshipData data = env.relationship();
        if (SocialService.isTakenByOther(player.server, record.id(), player.getUUID())) {
            session.line = DialogueLibrary.say(DialogueContext.FLIRT_TAKEN, env, name);
            return;
        }
        if (data.flirtsToday(env.day()) >= LCGameplayConfig.SOCIAL.flirtsPerDay.get()) {
            session.line = DialogueLibrary.say(DialogueContext.FLIRT_LIMIT, env, name);
            return;
        }
        data.recordFlirt(env.day());
        double chance = LCGameplayConfig.SOCIAL.flirtBaseChance.get()
                + data.friendship() / 200.0D
                + data.romance() / 200.0D
                + (record.mood() - 50) / 250.0D;
        if (record.has(PersonalityTrait.FRIENDLY) || record.has(PersonalityTrait.CHEERFUL)) {
            chance += 0.1D;
        }
        if (record.has(PersonalityTrait.SHY)) {
            chance -= 0.05D;
        }
        if (record.has(PersonalityTrait.GRUMPY)) {
            chance -= 0.15D;
        }
        if (data.bond() != null) {
            chance += 0.4D;
        }
        if (data.level() == Relationship.STRANGER) {
            chance -= 0.15D;
        }
        chance = Mth.clamp(chance, 0.05D, 0.95D);
        if (env.random().nextDouble() < chance) {
            data.addRomance(LCGameplayConfig.SOCIAL.flirtRomance.get());
            data.addFriendship(1);
            record.adjustMood(3);
            FamilyService.onSocial(player, record, 10);
            session.line = DialogueLibrary.say(DialogueContext.FLIRT_SUCCESS, env, name);
        } else {
            data.addFriendship(-1);
            session.line = DialogueLibrary.say(DialogueContext.FLIRT_FAIL, env, name);
        }
    }

    private static void invite(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, Session session,
                               DialogueEnv env, Component name) {
        RelationshipData data = env.relationship();
        Relationship level = data.level();
        boolean busy = env.activity() == CitizenActivity.WORKING && record.hasJob();
        boolean late = record.ageGroup() == AgeGroup.CHILD && (env.hour() >= 20.0D || env.hour() < 7.0D);
        boolean willing = level.atLeast(Relationship.FRIEND)
                || (level == Relationship.ACQUAINTANCE && (record.has(PersonalityTrait.FRIENDLY)
                || record.has(PersonalityTrait.CHEERFUL) || record.has(PersonalityTrait.CURIOUS)
                || record.moodLevel().ordinal() >= MoodLevel.GOOD.ordinal()));
        if (busy || late || !willing || record.has(PersonalityTrait.LAZY) && env.random().nextBoolean()) {
            session.line = DialogueLibrary.say(DialogueContext.INVITE_DECLINE, env, name);
            return;
        }
        long now = player.serverLevel().getGameTime();
        citizen.setFollowing(player.getUUID(), now + LCGameplayConfig.SOCIAL.inviteDurationTicks.get());
        WALKS.put(record.id(), new Walk(player.getUUID(), now));
        record.adjustMood(4);
        session.line = DialogueLibrary.say(DialogueContext.INVITE_ACCEPT, env, name);
    }

    // ------------------------------------------------------------------------------------------------ state

    private static void applyJobResult(Session session, JobInterviews.Result result) {
        session.line = result.line();
        if (result.status() != null) {
            session.status(result.status(), result.error());
        }
    }

    private static boolean isAfraid(DialogueEnv env) {
        CitizenRecord record = env.record();
        boolean timid = record.ageGroup() == AgeGroup.CHILD || record.has(PersonalityTrait.SHY);
        return !record.isPolice() && (env.relationship().isAfraid(env.gameTime())
                || timid && env.reputation() < LCGameplayConfig.SOCIAL.fearfulReputation.get());
    }

    private static boolean isAngry(DialogueEnv env) {
        return env.relationship().isAngry(env.gameTime()) || env.relationship().friendship() <= ANGRY_FRIENDSHIP;
    }

    /** Visible main buttons. */
    private static int options(DialogueEnv env, CitizenEntity citizen) {
        CitizenRecord record = env.record();
        ServerPlayer player = env.player();
        int mask = 0;
        long fine = CrimeService.fine(player.server, player.getUUID());
        if (record.isPolice() && fine > 0) {
            return DialogueOption.PAY_FINE.bit();
        }
        if (isAngry(env)) {
            return record.temporary() ? 0 : DialogueOption.GIFT.bit();
        }
        mask |= DialogueOption.TALK.bit();
        mask |= DialogueOption.DIRECTIONS.bit();
        if (record.temporary()) {
            return mask;
        }
        if (FamilyService.isFamilyOf(player, record)) {
            return familyOptions(env, citizen, mask);
        }
        if (record.occupation() == Occupation.SHOPKEEPER && record.workplace().isPresent()) {
            mask |= DialogueOption.TRADE.bit();
        }
        mask |= DialogueOption.HELP.bit();
        mask |= DialogueOption.GIFT.bit();
        if (record.ageGroup() != AgeGroup.CHILD) {
            mask |= DialogueOption.FLIRT.bit();
        }
        UUID following = citizen.following();
        if (following == null) {
            mask |= DialogueOption.INVITE.bit();
        } else if (following.equals(player.getUUID()) && WALKS.containsKey(record.id())) {
            mask |= DialogueOption.STOP_WALK.bit();
        }
        if (SocialService.canAskOut(player, record, env.relationship())) {
            mask |= DialogueOption.ASK_OUT.bit();
        }
        if (FamilyService.canPropose(player, record, env.relationship())) {
            mask |= DialogueOption.PROPOSE.bit();
        }
        if (JobInterviews.canAsk(player.server, record)) {
            mask |= DialogueOption.ASK_JOB.bit();
        }
        if (JobService.isCounselor(player.server, record)) {
            mask |= DialogueOption.JOB_LISTINGS.bit();
        }
        if (dev.livingcities.property.PropertyService.isAgent(player.server, record)) {
            mask |= DialogueOption.PROPERTY_LISTINGS.bit();
        }
        return mask;
    }

    /** Buttons for the player's own spouse or child. */
    private static int familyOptions(DialogueEnv env, CitizenEntity citizen, int mask) {
        CitizenRecord record = env.record();
        ServerPlayer player = env.player();
        Household.Member member = FamilyService.memberOf(player, record);
        mask |= DialogueOption.FAMILY.bit();
        boolean toddler = record.age() < FamilyService.TODDLER_AGE;
        if (toddler) {
            return (mask & ~DialogueOption.DIRECTIONS.bit()) | DialogueOption.PLAY.bit();
        }
        mask |= DialogueOption.GIFT.bit();
        boolean child = member != null && member.role() == FamilyRole.CHILD && record.ageGroup() == AgeGroup.CHILD;
        if (child) {
            mask |= DialogueOption.PLAY.bit();
            if (record.attendsSchool()) {
                mask |= DialogueOption.HOMEWORK.bit();
            }
        } else {
            mask |= DialogueOption.MEAL.bit();
        }
        if (member != null && member.role() == FamilyRole.SPOUSE) {
            mask |= DialogueOption.FLIRT.bit();
        }
        UUID following = citizen.following();
        if (following == null) {
            mask |= DialogueOption.INVITE.bit();
        } else if (following.equals(player.getUUID()) && WALKS.containsKey(record.id())) {
            mask |= DialogueOption.STOP_WALK.bit();
        }
        return mask;
    }

    /** The greeting: family members mention what they need, friends of the family are recognized. */
    private static Component familyGreeting(ServerPlayer player, CitizenRecord record, DialogueEnv env, Component name) {
        if (FamilyService.isFamilyOf(player, record)) {
            FamilyNeed need = FamilyService.pressingNeed(player, record);
            DialogueContext context = need == null ? DialogueContext.FAMILY_GREETING : switch (need) {
                case FOOD -> DialogueContext.FAMILY_HUNGRY;
                case FUN -> DialogueContext.FAMILY_BORED;
                case ATTENTION -> DialogueContext.FAMILY_LONELY;
            };
            return DialogueLibrary.say(context, env, name);
        }
        String host = FamilyService.hostIfFriend(player.server, record, player.getUUID());
        if (host != null) {
            return DialogueLibrary.say(DialogueContext.FAMILY_FRIEND, env, name, host);
        }
        return DialogueLibrary.say(DialogueContext.GREETING, env, name);
    }

    private static void send(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, Session session, DialogueEnv env) {
        List<QuestService.QuestButton> buttons = record.temporary() ? List.of() : QuestService.dialogueButtons(player, record);
        List<UUID> ids = new ArrayList<>(buttons.size());
        List<Component> labels = new ArrayList<>(buttons.size());
        for (QuestService.QuestButton button : buttons) {
            ids.add(button.quest());
            labels.add(button.label());
        }
        session.questButtons = List.copyOf(ids);
        Optional<DialogueStatePayload.QuestOfferView> offer = session.offer == null
                ? Optional.empty() : QuestService.offerView(player, record, session.offer);
        if (session.offer != null && offer.isEmpty()) {
            session.offer = null;
        }
        RelationshipData data = env.relationship();
        Component reputation = Component.translatable(LCLang.DIALOGUE_REPUTATION,
                ReputationLevel.of(env.reputation()).component(), env.reputation());
        LCNetwork.sendToPlayer(player, new DialogueStatePayload(citizen.getId(), nameOf(citizen, record, player),
                session.line, data.level(), data.friendship(), data.romance(), options(env, citizen), labels, offer,
                session.status == null ? Component.empty() : session.status, session.statusError, reputation,
                JobInterviews.view(player, record)));
    }

    // ------------------------------------------------------------------------------------------------ ending

    /**
     * Ends a player's conversation.
     *
     * @param notifyClient send a close packet (the screen is still open)
     * @param farewell     the citizen says goodbye in chat
     */
    public static void end(MinecraftServer server, UUID playerId, boolean notifyClient, boolean farewell) {
        Session session = SESSIONS.remove(playerId);
        JobInterviews.clear(playerId);
        if (session == null) {
            return;
        }
        TALKING.remove(session.citizen, playerId);
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        CitizenEntity citizen = CitizenManager.entity(server, session.citizen).orElse(null);
        if (citizen != null && citizen.talkingWith().filter(playerId::equals).isPresent()) {
            citizen.setTalkingWith(null);
        }
        if (player == null) {
            return;
        }
        if (notifyClient) {
            LCNetwork.sendToPlayer(player, new DialogueClosePayload(session.entityId));
        }
        if (farewell && citizen != null) {
            CitizenRecord record = citizen.record();
            if (record != null) {
                Component name = nameOf(citizen, record, player);
                chat(player, name, DialogueLibrary.say(DialogueContext.FAREWELL, DialogueEnv.of(player, citizen, record), name));
            }
        }
    }

    /** Whether the citizen is in a conversation (with anyone). */
    public static boolean isTalking(CitizenId citizen) {
        return TALKING.containsKey(citizen);
    }

    public static void onCitizenRemoved(MinecraftServer server, CitizenId citizen) {
        UUID player = TALKING.get(citizen);
        if (player != null) {
            end(server, player, true, false);
        }
        WALKS.remove(citizen);
    }

    public static void onLogout(ServerPlayer player) {
        end(player.server, player.getUUID(), false, false);
        WALKS.entrySet().removeIf(entry -> {
            if (!entry.getValue().player.equals(player.getUUID())) {
                return false;
            }
            CitizenManager.entity(player.server, entry.getKey()).ifPresent(citizen -> citizen.setFollowing(null, 0L));
            return true;
        });
    }

    public static void onServerStopped() {
        SESSIONS.clear();
        TALKING.clear();
        WALKS.clear();
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % TICK_INTERVAL != 0) {
            return;
        }
        long timeout = LCGameplayConfig.SOCIAL.dialogueTimeoutTicks.get();
        List<UUID> toEnd = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            Session session = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            CitizenEntity citizen = player == null ? null : loadedCitizen(player, session);
            if (player == null || citizen == null || !player.isAlive() || !inRange(player, citizen)
                    || player.serverLevel().getGameTime() - session.lastAction > timeout) {
                toEnd.add(entry.getKey());
                continue;
            }
            CitizenRoutineGoal routine = citizen.routine();
            if (routine != null) {
                routine.pauseFor(player, PAUSE_TICKS);
            }
            citizen.getLookControl().setLookAt(player, 30.0F, 30.0F);
        }
        for (UUID player : toEnd) {
            end(server, player, true, false);
        }
        tickWalks(server);
    }

    private static void tickWalks(MinecraftServer server) {
        Iterator<Map.Entry<CitizenId, Walk>> iterator = WALKS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<CitizenId, Walk> entry = iterator.next();
            Walk walk = entry.getValue();
            CitizenEntity citizen = CitizenManager.entity(server, entry.getKey()).orElse(null);
            ServerPlayer player = server.getPlayerList().getPlayer(walk.player);
            if (citizen == null || player == null) {
                if (citizen != null) {
                    citizen.setFollowing(null, 0L);
                }
                iterator.remove();
                continue;
            }
            if (!walk.player.equals(citizen.following())) {
                iterator.remove();
                CitizenRecord record = citizen.record();
                if (record != null && player.distanceTo(citizen) < 32.0D) {
                    Component name = nameOf(citizen, record, player);
                    chat(player, name, DialogueLibrary.say(DialogueContext.INVITE_END, DialogueEnv.of(player, citizen, record), name));
                }
                continue;
            }
            long elapsed = citizen.level().getGameTime() - walk.started;
            int earned = (int) Math.min(MAX_WALK_FRIENDSHIP,
                    elapsed / TICKS_PER_MINUTE * LCGameplayConfig.SOCIAL.inviteFriendshipPerMinute.get());
            if (earned > walk.gained && player.distanceTo(citizen) < 16.0D) {
                CitizenRecord record = citizen.record();
                if (record != null) {
                    SocialService.relationship(player, record).addFriendship(earned - walk.gained);
                    record.adjustMood(1);
                }
                walk.gained = earned;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    @Nullable
    private static CitizenEntity loadedCitizen(ServerPlayer player, Session session) {
        if (player.serverLevel().getEntity(session.entityId) instanceof CitizenEntity citizen
                && citizen.isAlive() && session.citizen.equals(citizen.citizenId())) {
            return citizen;
        }
        return null;
    }

    private static boolean inRange(ServerPlayer player, CitizenEntity citizen) {
        double max = LCGameplayConfig.SOCIAL.dialogueDistance.get();
        return player.level() == citizen.level() && player.distanceToSqr(citizen) <= max * max;
    }

    /** The citizen's name as the player should read it. */
    public static Component nameOf(CitizenEntity citizen, CitizenRecord record, ServerPlayer reader) {
        Component custom = citizen.getCustomName();
        return custom != null ? custom : Component.literal(record.displayName(reader.server.registryAccess(), CitizenNames.languageOf(reader)));
    }

    public static Component nameOf(MinecraftServer server, CitizenRecord record, ServerPlayer reader) {
        Optional<CitizenEntity> entity = CitizenManager.entity(server, record.id());
        return entity.isPresent() ? nameOf(entity.get(), record, reader)
                : Component.literal(record.displayName(server.registryAccess(), CitizenNames.languageOf(reader)));
    }

    /** Sends "Name: line" to the player's chat. */
    public static void chat(ServerPlayer player, Component name, Component line) {
        player.sendSystemMessage(Component.translatable(LCLang.CITIZEN_SAYS, name.copy().withStyle(ChatFormatting.GOLD), line));
    }

    /** A dialogue line for a citizen who may not be loaded (quests, crimes). */
    public static Component line(DialogueContext context, ServerPlayer player, @Nullable CitizenEntity citizen,
                                 CitizenRecord record, Component name, Object... extras) {
        return DialogueLibrary.say(context, DialogueEnv.of(player, citizen, record), name, extras);
    }
}
