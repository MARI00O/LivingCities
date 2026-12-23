package dev.livingcities.family;

import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.ai.CitizenSchedule;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FamilyActionPayload;
import dev.livingcities.network.s2c.FamilyStatePayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.property.PropertyId;
import dev.livingcities.property.PropertyInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of the family screen (default key U): builds the state the screen shows and carries out its actions.
 * Open screens get a fresh state every two seconds, so needs and activities stay current.
 */
public final class FamilyMenu {
    private static final int REFRESH_INTERVAL = 40;
    private static final Set<UUID> VIEWERS = new HashSet<>();

    private FamilyMenu() {
    }

    public static void open(ServerPlayer player) {
        VIEWERS.add(player.getUUID());
        send(player, true);
    }

    public static void handleAction(ServerPlayer player, FamilyActionPayload payload) {
        MinecraftServer server = player.server;
        Household household = FamilyService.household(player);
        Component error = null;
        Component success = null;
        switch (payload.action()) {
            case OPEN -> {
                FamilyService.setPlayerLook(player, payload.skin(), payload.hair());
                FamilyService.refreshCandidates(server, household);
                open(player);
                return;
            }
            case CLOSE -> {
                VIEWERS.remove(player.getUUID());
                return;
            }
            case SET_HOME -> {
                PropertyId id = PropertyId.parse(payload.text());
                if (id == null || !FamilyService.setHome(player, id)) {
                    error = Component.translatable(LCLang.FAMILY_ERROR_NO_HOME);
                } else {
                    success = Component.translatable(LCLang.FAMILY_HOME_SET);
                }
            }
            case AUTO_GROCERIES -> household.autoGroceries = payload.a() != 0;
            case CHORES -> household.chores = payload.a() != 0;
            case BUY_GROCERIES -> {
                int bought = FamilyService.buyGroceries(player, household, false);
                if (bought <= 0 && household.pantry >= LCGameplayConfig.FAMILY.maxPantry.get()) {
                    error = Component.translatable(LCLang.FAMILY_PANTRY_FULL);
                }
            }
            case STOCK_PANTRY -> {
                int added = FamilyService.stockPantry(player);
                if (added < 0) {
                    error = Component.translatable(LCLang.FAMILY_ERROR_NO_FOOD_ITEM);
                } else if (added == 0) {
                    error = Component.translatable(LCLang.FAMILY_PANTRY_FULL);
                } else {
                    success = Component.translatable(LCLang.FAMILY_PANTRY_STOCKED, added);
                }
            }
            case WAYPOINT -> {
                List<Household.Member> members = household.members();
                if (payload.a() >= 0 && payload.a() < members.size()) {
                    Household.Member member = members.get(payload.a());
                    CitizenRecord record = CitizenManager.get(server, member.id()).orElse(null);
                    if (record != null) {
                        CitizenEntity entity = CitizenManager.entity(server, record.id()).orElse(null);
                        BlockPos pos = entity != null && entity.level() == player.level() ? entity.blockPosition() : record.lastPos().pos();
                        Component name = DialogueService.nameOf(server, record, player);
                        LCNetwork.sendToPlayer(player, new WaypointPayload(pos, name, LCGameplayConfig.SOCIAL.waypointTicks.get()));
                        success = Component.translatable(LCLang.DIALOGUE_WAYPOINT_SET);
                    }
                }
            }
            case ADOPT -> {
                error = FamilyService.adopt(player, payload.a());
                if (error == null) {
                    success = Component.translatable(LCLang.FAMILY_ADOPTED_SHORT);
                }
            }
            case HAVE_BABY -> {
                error = FamilyService.planBaby(player);
                if (error == null) {
                    success = Component.translatable(LCLang.FAMILY_BABY_PLANNED_SHORT);
                }
            }
            case WEDDING_INVITE -> error = WeddingCeremony.toggleInvite(player, payload.text());
            case WEDDING_START -> {
                error = WeddingCeremony.start(player);
                if (error == null) {
                    VIEWERS.remove(player.getUUID());
                    return;
                }
            }
            case WEDDING_CANCEL -> error = WeddingCeremony.cancelByOwner(player);
            case WEDDING_JOIN -> {
                try {
                    error = WeddingCeremony.join(player, UUID.fromString(payload.text()));
                } catch (IllegalArgumentException e) {
                    error = Component.translatable(LCLang.FAMILY_ERROR_NO_WEDDING);
                }
                if (error == null) {
                    VIEWERS.remove(player.getUUID());
                    return;
                }
            }
            case INVITE_VISIT -> {
                error = FamilyService.inviteVisitor(player, payload.text());
                if (error == null) {
                    success = Component.translatable(LCLang.FAMILY_VISIT_SENT, payload.text());
                }
            }
            case FORGET_FRIEND -> {
                try {
                    FamilyService.forgetFriend(player, UUID.fromString(payload.text()));
                } catch (IllegalArgumentException e) {
                    return;
                }
            }
        }
        if (error != null) {
            LCNetwork.sendToPlayer(player, new FeedbackPayload(error, false));
        } else if (success != null) {
            LCNetwork.sendToPlayer(player, new FeedbackPayload(success, true));
        }
        send(player, false);
    }

    private static void send(ServerPlayer player, boolean open) {
        LCNetwork.sendToPlayer(player, state(player, open));
    }

    /** Builds the screen state for the player. */
    public static FamilyStatePayload state(ServerPlayer player, boolean open) {
        MinecraftServer server = player.server;
        Household household = FamilyService.household(player);
        String language = CitizenNames.languageOf(player);
        long today = FamilyService.today(server);
        PropertyInfo home = FamilyService.homeInfo(server, household);
        List<FamilyStatePayload.Home> homes = new ArrayList<>();
        for (PropertyInfo info : FamilyService.homesOf(server, player.getUUID())) {
            homes.add(new FamilyStatePayload.Home(info.id().toString(), info.labelWithCity(language)));
        }
        long dayTime = player.serverLevel().getDayTime();
        List<FamilyStatePayload.Member> members = new ArrayList<>();
        for (Household.Member member : household.members()) {
            CitizenRecord record = CitizenManager.get(server, member.id()).orElse(null);
            if (record == null) {
                continue;
            }
            CitizenEntity entity = CitizenManager.entity(server, record.id()).orElse(null);
            Component activity = entity != null ? entity.activity().component() : CitizenSchedule.predictedActivity(record, dayTime).component();
            int age = member.role() == FamilyRole.CHILD ? FamilyService.ageOf(member, today) : record.age();
            members.add(new FamilyStatePayload.Member(entity != null && entity.level() == player.level() ? entity.getId() : -1,
                    DialogueService.nameOf(server, record, player), member.role().ordinal(), age,
                    record.gender() == Gender.FEMALE ? 1 : 0, member.need(FamilyNeed.FOOD), member.need(FamilyNeed.FUN),
                    member.need(FamilyNeed.ATTENTION), record.mood(), activity, member.adopted(), record.attendsSchool(),
                    record.appearancePacked()));
        }
        Component fiance = Component.empty();
        if (household.fiance != null) {
            CitizenRecord record = CitizenManager.get(server, household.fiance).orElse(null);
            if (record != null) {
                fiance = DialogueService.nameOf(server, record, player);
            }
        }
        WeddingCeremony.Phase phase = WeddingCeremony.phaseOf(player.getUUID());
        List<String> players = new ArrayList<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                players.add(other.getGameProfile().getName());
            }
        }
        List<String> invited = new ArrayList<>();
        for (UUID id : WeddingCeremony.planned(player.getUUID())) {
            ServerPlayer other = server.getPlayerList().getPlayer(id);
            if (other != null) {
                invited.add(other.getGameProfile().getName());
            }
        }
        List<FamilyStatePayload.Invitation> invitations = new ArrayList<>();
        for (WeddingCeremony.Invitation invite : WeddingCeremony.invitationsFor(player.getUUID())) {
            invitations.add(new FamilyStatePayload.Invitation(invite.owner().toString(), invite.ownerName(), invite.phase().ordinal()));
        }
        Component babyBlocker = FamilyService.babyBlocker(server, household);
        Component childBlocker = FamilyService.childBlocker(server, household);
        FamilyService.refreshCandidates(server, household);
        List<FamilyStatePayload.Candidate> candidates = new ArrayList<>();
        for (Household.Candidate candidate : household.candidates()) {
            String name = CitizenNames.resolve(server.registryAccess(), candidate.name(), candidate.gender(), language);
            candidates.add(new FamilyStatePayload.Candidate(Component.literal(name), candidate.gender() == Gender.FEMALE ? 1 : 0,
                    candidate.age(), candidate.appearance()));
        }
        List<FamilyStatePayload.Friend> friends = new ArrayList<>();
        for (Map.Entry<UUID, String> entry : household.friends().entrySet()) {
            Long until = household.visitors.get(entry.getKey());
            int visitDays = until == null || until < today ? -1 : (int) (until - today);
            friends.add(new FamilyStatePayload.Friend(entry.getKey().toString(), entry.getValue(),
                    server.getPlayerList().getPlayer(entry.getKey()) != null, visitDays));
        }
        return new FamilyStatePayload(open, household.ownerName(), home == null ? Component.empty() : home.labelWithCity(language),
                home == null ? "" : home.id().toString(), homes, household.pantry(), LCGameplayConfig.FAMILY.maxPantry.get(),
                FamilyService.dailyFood(server, household), LCGameplayConfig.FAMILY.groceryPrice.get(), household.autoGroceries(),
                household.chores(), members, fiance, phase == null ? -1 : phase.ordinal(), LCGameplayConfig.FAMILY.weddingCost.get(),
                players, invited, invitations, household.babyDueDay() < 0 ? -1 : (int) Math.max(0L, household.babyDueDay() - today),
                orEmpty(babyBlocker), orEmpty(childBlocker), candidates, LCGameplayConfig.FAMILY.adoptionFee.get(),
                LCGameplayConfig.FAMILY.maxChildren.get(), friends);
    }

    private static Component orEmpty(@Nullable Component component) {
        return component == null ? Component.empty() : component;
    }

    public static void tick(MinecraftServer server) {
        if (VIEWERS.isEmpty() || server.getTickCount() % REFRESH_INTERVAL != 0) {
            return;
        }
        for (UUID id : List.copyOf(VIEWERS)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                VIEWERS.remove(id);
            } else {
                send(player, false);
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        VIEWERS.remove(player.getUUID());
    }

    public static void clear() {
        VIEWERS.clear();
    }
}
