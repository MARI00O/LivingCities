package dev.livingcities.quest;

import com.mojang.authlib.GameProfile;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEnv;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.dialogue.PlaceKind;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.QuestActionPayload;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.network.s2c.QuestSyncPayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.registry.LCItems;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.ReputationLevel;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Quests: offering, accepting, progress, co-op sharing, rewards and failure. Definitions come from the datapack
 * registry {@code livingcities:quest}; running quests live in {@link QuestSavedData}. Every member of a quest
 * sees the same progress and receives the full reward. Call only on the server thread.
 */
public final class QuestService {
    /** Entity tag of lost pets spawned for quests. */
    public static final String PET_TAG = "livingcities_quest_pet";
    private static final String PET_QUEST_KEY = "livingcities_quest";
    private static final int PROCESS_INTERVAL = 20;
    private static final int FLUSH_INTERVAL = 10;
    private static final int REFRESH_INTERVAL = 40;
    private static final int PET_SEARCH_RADIUS = 10;
    private static final int PET_SPAWN_DISTANCE = 64;
    private static final int ESCORT_MIN_DISTANCE = 10;
    private static final int MAX_BUTTONS = 8;

    private static final Set<UUID> DIRTY = new HashSet<>();
    /** Open invitations: invited player → quest → invitation. */
    private static final Map<UUID, Map<UUID, Invite>> INVITES = new HashMap<>();

    private record Invite(String from, long expires) {
    }

    private QuestService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(QuestService::onServerTick);
        bus.addListener(QuestService::onEntityInteract);
        bus.addListener(QuestService::onRightClickBlock);
        bus.addListener(QuestService::onEntityJoin);
        bus.addListener(QuestService::onLogin);
        bus.addListener(QuestService::onLogout);
        bus.addListener(QuestService::onServerStopped);
    }

    // ------------------------------------------------------------------------------------------------ data

    public static QuestSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(QuestSavedData.FACTORY, QuestSavedData.NAME);
    }

    public static Optional<Registry<QuestDefinition>> definitions(MinecraftServer server) {
        return server.registryAccess().registry(LCDatapackRegistries.QUEST);
    }

    @Nullable
    public static QuestDefinition definition(MinecraftServer server, ResourceLocation id) {
        return definitions(server).map(registry -> registry.get(id)).orElse(null);
    }

    public static boolean isActive(MinecraftServer server, UUID quest) {
        return data(server).get(quest) != null;
    }

    /** The player's quest log changed; it is sent on the next flush. */
    public static void markDirty(MinecraftServer server, UUID player) {
        DIRTY.add(player);
    }

    private static void markDirty(QuestInstance quest) {
        DIRTY.addAll(quest.members());
    }

    // ------------------------------------------------------------------------------------------------ offering

    public enum HelpKind {
        OFFER,
        NONE,
        LIMIT,
        ALREADY,
        FULL
    }

    /** Result of "Offer help": a quest to offer, or why there is none. */
    public record HelpResult(HelpKind kind, @Nullable ResourceLocation quest, Component title, @Nullable Component status) {
    }

    public static HelpResult offerHelp(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, DialogueEnv env) {
        MinecraftServer server = player.server;
        QuestSavedData data = data(server);
        List<QuestInstance> mine = data.of(player.getUUID());
        for (QuestInstance quest : mine) {
            if (quest.giver().equals(record.id())) {
                QuestDefinition definition = definition(server, quest.quest());
                return new HelpResult(HelpKind.ALREADY, null, definition == null ? Component.empty() : definition.title(), null);
            }
        }
        RelationshipData relationship = env.relationship();
        if (relationship.askedForHelpOn(env.day())) {
            return new HelpResult(HelpKind.LIMIT, null, Component.empty(), null);
        }
        int max = LCGameplayConfig.QUESTS.maxActiveQuests.get();
        if (mine.size() >= max) {
            return new HelpResult(HelpKind.FULL, null, Component.empty(), Component.translatable(LCLang.QUEST_TOO_MANY, max));
        }
        relationship.recordHelpAsked(env.day());
        if (env.random().nextDouble() >= LCGameplayConfig.QUESTS.offerChance.get()) {
            return new HelpResult(HelpKind.NONE, null, Component.empty(), null);
        }
        Optional<Registry<QuestDefinition>> registry = definitions(server);
        if (registry.isEmpty()) {
            return new HelpResult(HelpKind.NONE, null, Component.empty(), null);
        }
        List<ResourceLocation> ids = new ArrayList<>();
        List<QuestDefinition> candidates = new ArrayList<>();
        float total = 0.0F;
        for (Map.Entry<net.minecraft.resources.ResourceKey<QuestDefinition>, QuestDefinition> entry : registry.get().entrySet()) {
            ResourceLocation id = entry.getKey().location();
            QuestDefinition definition = entry.getValue();
            if (definition.weight() <= 0.0F || !definition.conditionsHold(env) || onCooldown(data, player.getUUID(), id, definition, env.day())
                    || !feasible(player.serverLevel(), citizen, record, definition)) {
                continue;
            }
            ids.add(id);
            candidates.add(definition);
            total += definition.weight();
        }
        if (candidates.isEmpty()) {
            return new HelpResult(HelpKind.NONE, null, Component.empty(), null);
        }
        float roll = env.random().nextFloat() * total;
        int chosen = candidates.size() - 1;
        for (int i = 0; i < candidates.size(); i++) {
            roll -= candidates.get(i).weight();
            if (roll < 0.0F) {
                chosen = i;
                break;
            }
        }
        return new HelpResult(HelpKind.OFFER, ids.get(chosen), candidates.get(chosen).title(), null);
    }

    private static boolean onCooldown(QuestSavedData data, UUID player, ResourceLocation id, QuestDefinition definition, long day) {
        long last = data.lastCompleted(player, id);
        return last != Long.MIN_VALUE && day - last < definition.cooldownDays();
    }

    private static boolean feasible(ServerLevel level, CitizenEntity citizen, CitizenRecord record, QuestDefinition definition) {
        return feasible(level, citizen.blockPosition(), record, definition);
    }

    private static boolean feasible(ServerLevel level, BlockPos from, CitizenRecord record, QuestDefinition definition) {
        QuestObjective objective = definition.objective();
        if (objective instanceof QuestObjective.Delivery) {
            return pickRecipient(level, from, record, RandomSource.create(0L)) != null;
        }
        if (objective instanceof QuestObjective.Fix fix) {
            return fix.target().find(level, record, from, LCGameplayConfig.SOCIAL.directionsRadius.get(), 0).isPresent();
        }
        if (objective instanceof QuestObjective.Escort escort) {
            return escort.destination().find(level, record, from,
                    LCGameplayConfig.SOCIAL.directionsRadius.get(), ESCORT_MIN_DISTANCE).isPresent();
        }
        return true;
    }

    /**
     * Picks a quest a citizen asks for by phone (Stage 11): like "Offer help", but without escort quests (the citizen is
     * not there to follow the player) and without using up the daily "Offer help". Returns {@code null} without one.
     */
    @Nullable
    public static ResourceLocation remoteOffer(ServerPlayer player, CitizenRecord record, RandomSource random) {
        MinecraftServer server = player.server;
        QuestSavedData data = data(server);
        List<QuestInstance> mine = data.of(player.getUUID());
        if (mine.size() >= LCGameplayConfig.QUESTS.maxActiveQuests.get()) {
            return null;
        }
        for (QuestInstance quest : mine) {
            if (quest.giver().equals(record.id())) {
                return null;
            }
        }
        Optional<Registry<QuestDefinition>> registry = definitions(server);
        ServerLevel level = server.getLevel(record.lastPos().dimension());
        if (registry.isEmpty() || level == null) {
            return null;
        }
        DialogueEnv env = DialogueEnv.of(player, CitizenManager.entity(server, record.id()).orElse(null), record);
        BlockPos from = positionOf(server, record).pos();
        List<ResourceLocation> ids = new ArrayList<>();
        List<QuestDefinition> candidates = new ArrayList<>();
        float total = 0.0F;
        for (Map.Entry<net.minecraft.resources.ResourceKey<QuestDefinition>, QuestDefinition> entry : registry.get().entrySet()) {
            ResourceLocation id = entry.getKey().location();
            QuestDefinition definition = entry.getValue();
            if (definition.weight() <= 0.0F || definition.objective() instanceof QuestObjective.Escort
                    || !definition.conditionsHold(env) || onCooldown(data, player.getUUID(), id, definition, env.day())
                    || !feasible(level, from, record, definition)) {
                continue;
            }
            ids.add(id);
            candidates.add(definition);
            total += definition.weight();
        }
        if (candidates.isEmpty()) {
            return null;
        }
        float roll = random.nextFloat() * total;
        for (int i = 0; i < candidates.size(); i++) {
            roll -= candidates.get(i).weight();
            if (roll < 0.0F) {
                return ids.get(i);
            }
        }
        return ids.get(ids.size() - 1);
    }

    @Nullable
    private static CitizenRecord pickRecipient(ServerLevel level, BlockPos from, CitizenRecord giverRecord, RandomSource random) {
        double max = LCGameplayConfig.QUESTS.deliveryRadius.get();
        List<CitizenRecord> candidates = new ArrayList<>();
        for (CitizenRecord other : CitizenManager.all(level.getServer())) {
            if (other == giverRecord || other.temporary() || other.ageGroup() == AgeGroup.CHILD) {
                continue;
            }
            GlobalPos pos = positionOf(level.getServer(), other);
            double distance = Math.sqrt(pos.pos().distSqr(from));
            if (pos.dimension() == level.dimension() && distance >= 8.0D && distance <= max) {
                candidates.add(other);
            }
        }
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    /** What the dialogue screen shows for an offered quest. */
    public static Optional<DialogueStatePayload.QuestOfferView> offerView(ServerPlayer player, CitizenRecord giver, ResourceLocation id) {
        QuestDefinition definition = definition(player.server, id);
        if (definition == null) {
            return Optional.empty();
        }
        Component giverName = DialogueService.nameOf(player.server, giver, player);
        return Optional.of(new DialogueStatePayload.QuestOfferView(definition.title(), definition.description(),
                previewObjective(definition, giverName), rewardText(definition.reward(), player)));
    }

    private static Component previewObjective(QuestDefinition definition, Component giverName) {
        QuestObjective objective = definition.objective();
        if (objective instanceof QuestObjective.Delivery delivery) {
            return Component.translatable(LCLang.QUEST_OBJ_DELIVERY_PREVIEW, delivery.itemName());
        }
        if (objective instanceof QuestObjective.Fetch fetch) {
            return Component.translatable(LCLang.QUEST_OBJ_FETCH, fetch.items().text(), giverName);
        }
        if (objective instanceof QuestObjective.LostPet pet) {
            return Component.translatable(LCLang.QUEST_OBJ_PET_PREVIEW, pet.petName());
        }
        if (objective instanceof QuestObjective.Fix fix) {
            return Component.translatable(LCLang.QUEST_OBJ_FIX, fix.target().component(), itemsText(fix.items()));
        }
        if (objective instanceof QuestObjective.Escort escort) {
            return Component.translatable(LCLang.QUEST_OBJ_ESCORT, giverName, escort.destination().component());
        }
        return Component.empty();
    }

    private static Component itemsText(List<ItemRequirement> items) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(items.get(i).text());
        }
        return text;
    }

    public static long rewardMoney(QuestReward reward) {
        return Math.round(reward.money() * LCGameplayConfig.QUESTS.rewardMultiplier.get());
    }

    public static Component rewardText(QuestReward reward, ServerPlayer reader) {
        List<Component> parts = new ArrayList<>();
        long money = rewardMoney(reward);
        if (money > 0) {
            parts.add(Money.text(money, reader));
        }
        for (ItemStack stack : reward.items()) {
            parts.add(Component.translatable(LCLang.QUEST_ITEM_COUNT, stack.getCount(), stack.getHoverName()));
        }
        if (reward.reputation() > 0) {
            parts.add(Component.translatable(LCLang.QUEST_REWARD_REPUTATION, reward.reputation()));
        }
        if (reward.friendship() > 0) {
            parts.add(Component.translatable(LCLang.QUEST_REWARD_FRIENDSHIP, reward.friendship()));
        }
        if (parts.isEmpty()) {
            return Component.translatable(LCLang.NONE);
        }
        MutableComponent text = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(parts.get(i));
        }
        return text;
    }

    // ------------------------------------------------------------------------------------------------ accepting

    public record AcceptResult(@Nullable QuestInstance quest, Component title, @Nullable Component error) {
    }

    /** Starts an offered quest for the player (owner). */
    public static AcceptResult accept(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, ResourceLocation id) {
        return accept(player, citizen, record, id, citizen.blockPosition());
    }

    /**
     * Starts a quest a citizen asked for by phone (Stage 11). The citizen may be far away or unloaded, so places are
     * looked up around their last known position; escort quests need the citizen and cannot start this way.
     */
    public static AcceptResult acceptRemote(ServerPlayer player, CitizenRecord record, ResourceLocation id) {
        MinecraftServer server = player.server;
        QuestDefinition definition = definition(server, id);
        GlobalPos where = positionOf(server, record);
        if (definition == null || definition.objective() instanceof QuestObjective.Escort
                || where.dimension() != player.serverLevel().dimension()) {
            return new AcceptResult(null, definition == null ? Component.empty() : definition.title(),
                    Component.translatable(LCLang.QUEST_UNAVAILABLE));
        }
        return accept(player, CitizenManager.entity(server, record.id()).orElse(null), record, id, where.pos());
    }

    private static AcceptResult accept(ServerPlayer player, @Nullable CitizenEntity citizen, CitizenRecord record, ResourceLocation id,
                                       BlockPos from) {
        MinecraftServer server = player.server;
        QuestDefinition definition = definition(server, id);
        if (definition == null) {
            return new AcceptResult(null, Component.empty(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
        }
        QuestSavedData data = data(server);
        List<QuestInstance> mine = data.of(player.getUUID());
        int max = LCGameplayConfig.QUESTS.maxActiveQuests.get();
        if (mine.size() >= max) {
            return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_TOO_MANY, max));
        }
        for (QuestInstance quest : mine) {
            if (quest.giver().equals(record.id())) {
                return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
            }
        }
        ServerLevel level = player.serverLevel();
        long day = GameCalendar.day(server);
        QuestInstance quest = QuestInstance.create(id, record.id(), player.getUUID(), day, day + definition.timeLimitDays());
        int radius = LCGameplayConfig.SOCIAL.directionsRadius.get();
        QuestObjective objective = definition.objective();
        ItemStack parcel = ItemStack.EMPTY;
        if (objective instanceof QuestObjective.Delivery delivery) {
            CitizenRecord recipient = pickRecipient(level, from, record, player.getRandom());
            if (recipient == null) {
                return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
            }
            quest.setRecipient(recipient.id());
            parcel = new ItemStack(LCItems.QUEST_PARCEL.get());
            parcel.set(LCDataComponents.QUEST_PARCEL.get(), new QuestParcel(quest.id(), delivery.itemName(),
                    DialogueService.nameOf(server, recipient, player).getString()));
        } else if (objective instanceof QuestObjective.LostPet) {
            BlockPos spot = findPetSpot(level, from, player.getRandom());
            if (spot == null) {
                return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
            }
            quest.setSearchCenter(GlobalPos.of(level.dimension(), spot));
        } else if (objective instanceof QuestObjective.Fix fix) {
            Optional<BlockPos> target = fix.target().find(level, record, from, radius, 0);
            if (target.isEmpty()) {
                return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
            }
            quest.setTarget(GlobalPos.of(level.dimension(), target.get()));
        } else if (objective instanceof QuestObjective.Escort escort) {
            Optional<BlockPos> target = escort.destination().find(level, record, from, radius, ESCORT_MIN_DISTANCE);
            if (target.isEmpty() || citizen == null) {
                return new AcceptResult(null, definition.title(), Component.translatable(LCLang.QUEST_UNAVAILABLE));
            }
            quest.setTarget(GlobalPos.of(level.dimension(), target.get()));
            citizen.setFollowing(player.getUUID(), level.getGameTime() + escortTicks(definition));
        }
        data.put(quest);
        if (!parcel.isEmpty() && !player.getInventory().add(parcel)) {
            player.drop(parcel, false);
        }
        if (data.tracked(player.getUUID()) == null) {
            data.setTracked(player.getUUID(), quest.id());
        }
        markDirty(quest);
        return new AcceptResult(quest, definition.title(), null);
    }

    private static long escortTicks(QuestDefinition definition) {
        return (long) definition.timeLimitDays() * GameCalendar.TICKS_PER_DAY;
    }

    @Nullable
    private static BlockPos findPetSpot(ServerLevel level, BlockPos from, RandomSource random) {
        int min = LCGameplayConfig.QUESTS.petMinDistance.get();
        int max = Math.max(min + 1, LCGameplayConfig.QUESTS.petMaxDistance.get());
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = min + random.nextInt(max - min + 1);
            int x = from.getX() + Mth.floor(Math.cos(angle) * distance);
            int z = from.getZ() + Mth.floor(Math.sin(angle) * distance);
            BlockPos ground = dev.livingcities.citizen.ai.CitizenPlaces.groundNear(level, x, z, from.getY());
            if (ground != null) {
                return ground;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ dialogue buttons

    /** A quest action available while talking to a citizen. */
    public record QuestButton(UUID quest, Component label) {
    }

    public static List<QuestButton> dialogueButtons(ServerPlayer player, CitizenRecord citizen) {
        List<QuestButton> buttons = new ArrayList<>();
        for (QuestInstance quest : data(player.server).of(player.getUUID())) {
            QuestDefinition definition = definition(player.server, quest.quest());
            if (definition == null || buttons.size() >= MAX_BUTTONS) {
                continue;
            }
            QuestObjective objective = definition.objective();
            if (objective instanceof QuestObjective.Delivery delivery) {
                if (citizen.id().equals(quest.recipient().orElse(null)) && hasParcel(player.getInventory(), quest.id())) {
                    buttons.add(new QuestButton(quest.id(), Component.translatable(LCLang.QUEST_BTN_DELIVER, delivery.itemName())));
                }
            } else if (objective instanceof QuestObjective.Fetch fetch) {
                if (quest.giver().equals(citizen.id())) {
                    buttons.add(new QuestButton(quest.id(), Component.translatable(LCLang.QUEST_BTN_FETCH, fetch.items().text())));
                }
            } else if (quest.stage() == QuestStage.RETURN && quest.giver().equals(citizen.id())) {
                buttons.add(new QuestButton(quest.id(), Component.translatable(LCLang.QUEST_BTN_REPORT, definition.title())));
            }
        }
        return buttons;
    }

    /** Result of a quest button: a new line for the citizen and/or a status message. */
    public record ButtonResult(@Nullable Component line, @Nullable Component status, boolean error) {
    }

    public static ButtonResult pressButton(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, DialogueEnv env,
                                           UUID questId, Component name) {
        MinecraftServer server = player.server;
        QuestInstance quest = data(server).get(questId);
        QuestDefinition definition = quest == null ? null : definition(server, quest.quest());
        if (quest == null || definition == null || !quest.isMember(player.getUUID())) {
            return new ButtonResult(null, Component.translatable(LCLang.QUEST_UNAVAILABLE), true);
        }
        QuestObjective objective = definition.objective();
        if (objective instanceof QuestObjective.Delivery) {
            if (!record.id().equals(quest.recipient().orElse(null)) || !hasParcel(player.getInventory(), quest.id())) {
                return new ButtonResult(null, Component.translatable(LCLang.QUEST_UNAVAILABLE), true);
            }
            removeParcels(player.getInventory(), quest.id());
            Component giverName = CitizenManager.get(server, quest.giver())
                    .map(giver -> DialogueService.nameOf(server, giver, player))
                    .orElse(Component.translatable(LCLang.NONE));
            Component line = dev.livingcities.dialogue.DialogueLibrary.say(DialogueContext.DELIVERY_RECEIVED, env, name, giverName);
            env.relationship().addFriendship(2);
            complete(server, quest, definition);
            return new ButtonResult(line, Component.translatable(LCLang.QUEST_COMPLETED, definition.title()), false);
        }
        if (!quest.giver().equals(record.id())) {
            return new ButtonResult(null, Component.translatable(LCLang.QUEST_UNAVAILABLE), true);
        }
        if (objective instanceof QuestObjective.Fetch fetch) {
            ItemRequirement items = fetch.items();
            if (items.countIn(player.getInventory()) < items.count()) {
                return new ButtonResult(null, Component.translatable(LCLang.QUEST_NEED_ITEMS, items.text()), true);
            }
            items.takeFrom(player.getInventory());
        } else if (quest.stage() != QuestStage.RETURN) {
            return new ButtonResult(null, Component.translatable(LCLang.QUEST_UNAVAILABLE), true);
        }
        Component line = dev.livingcities.dialogue.DialogueLibrary.say(DialogueContext.QUEST_COMPLETE, env, name, definition.title());
        complete(server, quest, definition);
        return new ButtonResult(line, Component.translatable(LCLang.QUEST_COMPLETED, definition.title()), false);
    }

    private static boolean hasParcel(Inventory inventory, UUID quest) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            QuestParcel parcel = inventory.getItem(i).get(LCDataComponents.QUEST_PARCEL.get());
            if (parcel != null && parcel.quest().equals(quest)) {
                return true;
            }
        }
        return false;
    }

    private static void removeParcels(Inventory inventory, UUID quest) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            QuestParcel parcel = inventory.getItem(i).get(LCDataComponents.QUEST_PARCEL.get());
            if (parcel != null && parcel.quest().equals(quest)) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ completion

    /** Finishes a quest successfully: every member receives the full reward. */
    public static void complete(MinecraftServer server, QuestInstance quest, QuestDefinition definition) {
        QuestSavedData data = data(server);
        if (data.remove(quest.id()) == null) {
            return;
        }
        cleanUp(server, quest);
        Optional<CitizenRecord> giver = CitizenManager.get(server, quest.giver());
        CityRef city = giver.map(record -> cityOf(server, record)).orElse(CityRef.DEFAULT);
        QuestReward reward = definition.reward();
        long money = rewardMoney(reward);
        long day = GameCalendar.day(server);
        for (UUID member : quest.members()) {
            data.recordCompletion(member, quest.quest(), day);
            SocialService.addReputation(server, member, city, reward.reputation());
            giver.ifPresent(record -> {
                RelationshipData relationship = SocialService.relationship(server, member, record.id());
                relationship.addFriendship(reward.friendship());
                relationship.addQuestDone();
                record.adjustMood(5);
            });
            List<ItemStack> items = new ArrayList<>();
            reward.items().forEach(stack -> items.add(stack.copy()));
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null) {
                give(player, money, items);
                LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.QUEST_TOAST_COMPLETE),
                        Component.translatable(LCLang.QUEST_TOAST_COMPLETE_BODY, definition.title(), rewardText(reward, player))));
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.3F);
                dev.livingcities.phone.PhoneNews.achievement(server, member,
                        Component.translatable(dev.livingcities.lang.LCPhoneLang.NEWS_ACH_QUEST, definition.title()));
            } else if (money > 0 || !items.isEmpty()) {
                data.addPending(member, new PendingReward(quest.quest(), money, items));
            }
            untrack(data, member, quest.id());
            DIRTY.add(member);
        }
    }

    private static void give(ServerPlayer player, long money, List<ItemStack> items) {
        if (money > 0) {
            BankService.credit(player, money, TransactionType.QUEST_REWARD, "");
        }
        for (ItemStack stack : items) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }

    /** Ends a quest without reward. */
    public static void fail(MinecraftServer server, QuestInstance quest, Component reason, boolean penalty) {
        QuestSavedData data = data(server);
        if (data.remove(quest.id()) == null) {
            return;
        }
        cleanUp(server, quest);
        QuestDefinition definition = definition(server, quest.quest());
        Component title = definition == null ? Component.literal(quest.quest().toString()) : definition.title();
        if (penalty) {
            CitizenManager.get(server, quest.giver()).ifPresent(giver ->
                    SocialService.relationship(server, quest.owner(), giver.id()).addFriendship(LCGameplayConfig.QUESTS.failFriendship.get()));
        }
        for (UUID member : quest.members()) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null) {
                LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.QUEST_TOAST_FAILED),
                        Component.translatable(LCLang.QUEST_TOAST_FAILED_BODY, title, reason)));
            }
            untrack(data, member, quest.id());
            DIRTY.add(member);
        }
    }

    private static void untrack(QuestSavedData data, UUID player, UUID quest) {
        if (quest.equals(data.tracked(player))) {
            List<QuestInstance> rest = data.of(player);
            data.setTracked(player, rest.isEmpty() ? null : rest.get(0).id());
        }
    }

    /** Removes the pet, the escort and invitations of an ended quest. */
    private static void cleanUp(MinecraftServer server, QuestInstance quest) {
        quest.pet().ifPresent(pet -> {
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(pet);
                if (entity != null) {
                    entity.discard();
                }
            }
        });
        CitizenManager.entity(server, quest.giver()).ifPresent(citizen -> {
            if (citizen.following() != null && quest.isMember(citizen.following())) {
                QuestDefinition definition = definition(server, quest.quest());
                if (definition != null && definition.objective() instanceof QuestObjective.Escort) {
                    citizen.setFollowing(null, 0L);
                }
            }
        });
        INVITES.values().forEach(map -> map.remove(quest.id()));
    }

    private static CityRef cityOf(MinecraftServer server, CitizenRecord record) {
        ServerLevel level = server.getLevel(record.lastPos().dimension());
        return CityLookup.cityAt(level == null ? server.overworld() : level, record.lastPos().pos());
    }

    /** Where a citizen is: the loaded entity, or its last known position. */
    public static GlobalPos positionOf(MinecraftServer server, CitizenRecord record) {
        Optional<CitizenEntity> entity = CitizenManager.entity(server, record.id());
        if (entity.isPresent()) {
            return GlobalPos.of(entity.get().level().dimension(), entity.get().blockPosition());
        }
        return record.lastPos();
    }

    // ------------------------------------------------------------------------------------------------ quest log actions

    public static void handleAction(ServerPlayer player, QuestActionPayload.Action action, UUID questId) {
        MinecraftServer server = player.server;
        QuestSavedData data = data(server);
        QuestInstance quest = data.get(questId);
        switch (action) {
            case TRACK -> {
                if (quest != null && quest.isMember(player.getUUID())) {
                    data.setTracked(player.getUUID(), questId);
                }
            }
            case UNTRACK -> {
                if (questId.equals(data.tracked(player.getUUID()))) {
                    data.setTracked(player.getUUID(), null);
                }
            }
            case ABANDON -> {
                if (quest == null || !quest.isMember(player.getUUID())) {
                    break;
                }
                if (quest.owner().equals(player.getUUID())) {
                    fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_ABANDONED), true);
                } else {
                    quest.removeMember(player.getUUID());
                    untrack(data, player.getUUID(), questId);
                    QuestDefinition definition = definition(server, quest.quest());
                    for (UUID member : quest.members()) {
                        ServerPlayer other = server.getPlayerList().getPlayer(member);
                        if (other != null && definition != null) {
                            other.displayClientMessage(Component.translatable(LCLang.QUEST_MEMBER_LEFT,
                                    player.getDisplayName(), definition.title()).withStyle(ChatFormatting.YELLOW), false);
                        }
                    }
                    markDirty(quest);
                }
            }
            case SHARE -> {
                if (quest != null && quest.isMember(player.getUUID())) {
                    share(player, quest);
                }
            }
            case ACCEPT_INVITE -> acceptInvite(player, questId);
            case DECLINE_INVITE -> {
                Map<UUID, Invite> invites = INVITES.get(player.getUUID());
                if (invites != null) {
                    invites.remove(questId);
                }
            }
        }
        DIRTY.add(player.getUUID());
    }

    private static void share(ServerPlayer player, QuestInstance quest) {
        QuestDefinition definition = definition(player.server, quest.quest());
        if (definition == null) {
            return;
        }
        double radius = LCGameplayConfig.QUESTS.shareRadius.get();
        long expires = player.serverLevel().getGameTime() + LCGameplayConfig.QUESTS.inviteExpiryTicks.get();
        int invited = 0;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player || other.isSpectator() || quest.isMember(other.getUUID()) || other.distanceTo(player) > radius) {
                continue;
            }
            INVITES.computeIfAbsent(other.getUUID(), k -> new HashMap<>())
                    .put(quest.id(), new Invite(player.getGameProfile().getName(), expires));
            LCNetwork.sendToPlayer(other, new ToastPayload(Component.translatable(LCLang.QUEST_TOAST_INVITE),
                    Component.translatable(LCLang.QUEST_TOAST_INVITE_BODY, player.getDisplayName(), definition.title(),
                            Component.keybind(LCLang.KEY_QUEST_LOG))));
            DIRTY.add(other.getUUID());
            invited++;
        }
        player.displayClientMessage(invited == 0
                ? Component.translatable(LCLang.QUEST_SHARE_NOBODY, (int) radius).withStyle(ChatFormatting.YELLOW)
                : Component.translatable(LCLang.QUEST_SHARED, invited).withStyle(ChatFormatting.GREEN), true);
    }

    private static void acceptInvite(ServerPlayer player, UUID questId) {
        Map<UUID, Invite> invites = INVITES.get(player.getUUID());
        Invite invite = invites == null ? null : invites.remove(questId);
        QuestSavedData data = data(player.server);
        QuestInstance quest = data.get(questId);
        if (invite == null || quest == null || invite.expires() < player.serverLevel().getGameTime()) {
            player.displayClientMessage(Component.translatable(LCLang.QUEST_INVITE_EXPIRED).withStyle(ChatFormatting.RED), true);
            return;
        }
        int max = LCGameplayConfig.QUESTS.maxActiveQuests.get();
        if (data.of(player.getUUID()).size() >= max) {
            player.displayClientMessage(Component.translatable(LCLang.QUEST_TOO_MANY, max).withStyle(ChatFormatting.RED), true);
            return;
        }
        quest.addMember(player.getUUID());
        if (data.tracked(player.getUUID()) == null) {
            data.setTracked(player.getUUID(), questId);
        }
        QuestDefinition definition = definition(player.server, quest.quest());
        for (UUID member : quest.members()) {
            ServerPlayer other = player.server.getPlayerList().getPlayer(member);
            if (other != null && definition != null) {
                other.displayClientMessage(Component.translatable(LCLang.QUEST_MEMBER_JOINED, player.getDisplayName(),
                        definition.title()).withStyle(ChatFormatting.GREEN), false);
            }
        }
        markDirty(quest);
    }

    // ------------------------------------------------------------------------------------------------ admin

    /** Starts a quest for the player regardless of conditions (command). */
    public static AcceptResult forceStart(ServerPlayer player, CitizenEntity citizen, CitizenRecord record, ResourceLocation id) {
        return accept(player, citizen, record, id);
    }

    /** Completes all quests of the player (command). Returns how many. */
    public static int completeAll(ServerPlayer player) {
        int count = 0;
        for (QuestInstance quest : data(player.server).of(player.getUUID())) {
            QuestDefinition definition = definition(player.server, quest.quest());
            if (definition != null) {
                complete(player.server, quest, definition);
                count++;
            }
        }
        return count;
    }

    /** Removes all quests the player is part of without reward or penalty (command). Returns how many. */
    public static int clear(ServerPlayer player) {
        int count = 0;
        for (QuestInstance quest : data(player.server).of(player.getUUID())) {
            fail(player.server, quest, Component.translatable(LCLang.QUEST_FAIL_CLEARED), false);
            count++;
        }
        return count;
    }

    /** A citizen was deleted: quests it gives or receives fail. */
    public static void onCitizenRemoved(MinecraftServer server, CitizenId citizen) {
        for (QuestInstance quest : List.copyOf(data(server).all())) {
            if (quest.giver().equals(citizen) || citizen.equals(quest.recipient().orElse(null))) {
                fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_GONE), false);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ ticking

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % PROCESS_INTERVAL == 0) {
            process(server);
        }
        if (tick % REFRESH_INTERVAL == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!data(server).of(player.getUUID()).isEmpty()) {
                    DIRTY.add(player.getUUID());
                }
            }
        }
        if (tick % FLUSH_INTERVAL == 0 && !DIRTY.isEmpty()) {
            for (UUID id : List.copyOf(DIRTY)) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    sync(player);
                }
            }
            DIRTY.clear();
        }
        DialogueService.tick(server);
        CrimeService.tick(server);
    }

    private static void process(MinecraftServer server) {
        QuestSavedData data = data(server);
        long day = GameCalendar.day(server);
        for (QuestInstance quest : List.copyOf(data.all())) {
            QuestDefinition definition = definition(server, quest.quest());
            if (definition == null) {
                fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_REMOVED), false);
                continue;
            }
            if (day > quest.deadlineDay()) {
                fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_EXPIRED), true);
                continue;
            }
            if (CitizenManager.get(server, quest.giver()).isEmpty()) {
                fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_GONE), false);
                continue;
            }
            QuestObjective objective = definition.objective();
            if (quest.stage() == QuestStage.ACTIVE) {
                if (objective instanceof QuestObjective.LostPet pet) {
                    tickPet(server, quest, pet);
                } else if (objective instanceof QuestObjective.Fix) {
                    tickFix(server, quest);
                } else if (objective instanceof QuestObjective.Escort) {
                    tickEscort(server, quest, definition);
                }
            }
        }
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Map<UUID, Invite>>> iterator = INVITES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Map<UUID, Invite>> entry = iterator.next();
            if (entry.getValue().values().removeIf(invite -> invite.expires() < now)) {
                DIRTY.add(entry.getKey());
            }
            if (entry.getValue().isEmpty()) {
                iterator.remove();
            }
        }
    }

    private static boolean memberNear(MinecraftServer server, QuestInstance quest, ServerLevel level, BlockPos pos, double distance) {
        for (UUID member : quest.members()) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null && player.level() == level && player.blockPosition().distSqr(pos) < distance * distance) {
                return true;
            }
        }
        return false;
    }

    private static void tickPet(MinecraftServer server, QuestInstance quest, QuestObjective.LostPet objective) {
        GlobalPos center = quest.searchCenter().orElse(null);
        ServerLevel level = center == null ? null : server.getLevel(center.dimension());
        if (level == null || !level.isLoaded(center.pos())) {
            return;
        }
        if (quest.pet().isPresent()) {
            Entity existing = level.getEntity(quest.pet().get());
            if (existing != null && existing.isAlive()) {
                return;
            }
        }
        if (!memberNear(server, quest, level, center.pos(), PET_SPAWN_DISTANCE)) {
            return;
        }
        Entity created = objective.entity().create(level);
        if (!(created instanceof Mob pet)) {
            if (created != null) {
                created.discard();
            }
            fail(server, quest, Component.translatable(LCLang.QUEST_FAIL_REMOVED), false);
            return;
        }
        RandomSource random = level.getRandom();
        BlockPos spot = dev.livingcities.citizen.ai.CitizenPlaces.groundNear(level,
                center.pos().getX() + random.nextInt(13) - 6, center.pos().getZ() + random.nextInt(13) - 6, center.pos().getY());
        if (spot == null) {
            spot = center.pos();
        }
        pet.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        pet.setPersistenceRequired();
        pet.setInvulnerable(true);
        pet.setCustomName(objective.petName().copy());
        pet.setCustomNameVisible(true);
        pet.addTag(PET_TAG);
        pet.getPersistentData().putUUID(PET_QUEST_KEY, quest.id());
        if (pet instanceof PathfinderMob pathfinder) {
            pathfinder.restrictTo(spot, 6);
        }
        quest.setPet(pet.getUUID());
        level.addFreshEntity(pet);
    }

    private static void tickFix(MinecraftServer server, QuestInstance quest) {
        GlobalPos target = quest.target().orElse(null);
        ServerLevel level = target == null ? null : server.getLevel(target.dimension());
        if (level == null || !level.isLoaded(target.pos()) || !memberNear(server, quest, level, target.pos(), 32.0D)) {
            return;
        }
        level.sendParticles(ParticleTypes.SMOKE, target.pos().getX() + 0.5D, target.pos().getY() + 1.1D,
                target.pos().getZ() + 0.5D, 4, 0.25D, 0.1D, 0.25D, 0.01D);
    }

    private static void tickEscort(MinecraftServer server, QuestInstance quest, QuestDefinition definition) {
        CitizenEntity citizen = CitizenManager.entity(server, quest.giver()).orElse(null);
        GlobalPos target = quest.target().orElse(null);
        if (citizen == null || target == null || !(citizen.level() instanceof ServerLevel level)) {
            return;
        }
        if (citizen.level().dimension() == target.dimension()
                && citizen.blockPosition().distSqr(target.pos()) <= Mth.square(LCGameplayConfig.QUESTS.escortArriveRadius.get())) {
            CitizenRecord record = citizen.record();
            for (UUID member : quest.members()) {
                ServerPlayer player = server.getPlayerList().getPlayer(member);
                if (record != null && player != null && player.level() == level && player.distanceTo(citizen) < 32.0D) {
                    Component name = DialogueService.nameOf(citizen, record, player);
                    DialogueService.chat(player, name, DialogueService.line(DialogueContext.ESCORT_ARRIVED, player, citizen, record, name));
                }
            }
            complete(server, quest, definition);
            return;
        }
        UUID following = citizen.following();
        if (following != null && quest.isMember(following)) {
            return;
        }
        ServerPlayer nearest = null;
        double best = 32.0D * 32.0D;
        for (UUID member : quest.members()) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null && player.level() == level && player.distanceToSqr(citizen) < best) {
                nearest = player;
                best = player.distanceToSqr(citizen);
            }
        }
        if (nearest != null) {
            citizen.setFollowing(nearest.getUUID(), level.getGameTime() + escortTicks(definition));
        }
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (event.getLevel().isClientSide() || !target.getTags().contains(PET_TAG)
                || !(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) {
            if (target.getTags().contains(PET_TAG)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        CompoundTagReader reader = new CompoundTagReader(target);
        QuestInstance quest = reader.quest() == null ? null : data(player.server).get(reader.quest());
        if (quest == null || quest.stage() != QuestStage.ACTIVE) {
            target.discard();
            return;
        }
        if (!quest.isMember(player.getUUID())) {
            player.displayClientMessage(Component.translatable(LCLang.QUEST_PET_NOT_YOURS, target.getDisplayName())
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Component giverName = CitizenManager.get(player.server, quest.giver())
                .map(giver -> DialogueService.nameOf(player.server, giver, player))
                .orElse(Component.translatable(LCLang.NONE));
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 0.8D, target.getZ(), 5, 0.3D, 0.3D, 0.3D, 0.0D);
            level.playSound(null, target.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        Component petName = target.getDisplayName();
        quest.setPet(null);
        target.discard();
        quest.setStage(QuestStage.RETURN);
        for (UUID member : quest.members()) {
            ServerPlayer other = player.server.getPlayerList().getPlayer(member);
            if (other != null) {
                other.displayClientMessage(Component.translatable(LCLang.QUEST_PET_FOUND, petName, giverName)
                        .withStyle(ChatFormatting.GREEN), false);
            }
        }
        markDirty(quest);
    }

    /** Reads the quest id stored on a quest pet. */
    private record CompoundTagReader(Entity entity) {
        @Nullable
        UUID quest() {
            return entity.getPersistentData().hasUUID(PET_QUEST_KEY) ? entity.getPersistentData().getUUID(PET_QUEST_KEY) : null;
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = event.getPos();
        for (QuestInstance quest : data(player.server).of(player.getUUID())) {
            if (quest.stage() != QuestStage.ACTIVE || quest.target().isEmpty()) {
                continue;
            }
            GlobalPos target = quest.target().get();
            QuestDefinition definition = definition(player.server, quest.quest());
            if (definition == null || !(definition.objective() instanceof QuestObjective.Fix fix)
                    || target.dimension() != player.level().dimension() || !target.pos().equals(pos)) {
                continue;
            }
            List<ItemRequirement> missing = new ArrayList<>();
            for (ItemRequirement requirement : fix.items()) {
                if (requirement.countIn(player.getInventory()) < requirement.count()) {
                    missing.add(requirement);
                }
            }
            if (!missing.isEmpty()) {
                player.displayClientMessage(Component.translatable(LCLang.QUEST_NEED_ITEMS, itemsText(missing))
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            fix.items().forEach(requirement -> requirement.takeFrom(player.getInventory()));
            quest.setStage(QuestStage.RETURN);
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    10, 0.4D, 0.3D, 0.4D, 0.0D);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
            Component giverName = CitizenManager.get(player.server, quest.giver())
                    .map(giver -> DialogueService.nameOf(player.server, giver, player))
                    .orElse(Component.translatable(LCLang.NONE));
            for (UUID member : quest.members()) {
                ServerPlayer other = player.server.getPlayerList().getPlayer(member);
                if (other != null) {
                    other.displayClientMessage(Component.translatable(LCLang.QUEST_FIXED, definition.title(), giverName)
                            .withStyle(ChatFormatting.GREEN), false);
                }
            }
            markDirty(quest);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide() || !entity.getTags().contains(PET_TAG)) {
            return;
        }
        MinecraftServer server = event.getLevel().getServer();
        UUID questId = new CompoundTagReader(entity).quest();
        QuestInstance quest = server == null || questId == null ? null : data(server).get(questId);
        if (quest == null || quest.stage() != QuestStage.ACTIVE || !entity.getUUID().equals(quest.pet().orElse(null))) {
            event.setCanceled(true);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        QuestSavedData data = data(player.server);
        List<PendingReward> pending = data.takePending(player.getUUID());
        if (!pending.isEmpty()) {
            long money = 0L;
            List<ItemStack> items = new ArrayList<>();
            for (PendingReward reward : pending) {
                money += reward.money();
                reward.items().forEach(stack -> items.add(stack.copy()));
            }
            give(player, money, items);
            LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.QUEST_TOAST_COMPLETE),
                    Component.translatable(LCLang.QUEST_TOAST_PENDING, pending.size())));
        }
        sync(player);
        CrimeService.syncStatus(player);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            INVITES.remove(player.getUUID());
            DIRTY.remove(player.getUUID());
            DialogueService.onLogout(player);
            CrimeService.onLogout(player);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        INVITES.clear();
        DIRTY.clear();
        DialogueService.onServerStopped();
        CrimeService.onServerStopped();
    }

    // ------------------------------------------------------------------------------------------------ sync

    /** Sends the quest log (quests, invitations, reputation, fine) to the player. */
    public static void sync(ServerPlayer player) {
        MinecraftServer server = player.server;
        QuestSavedData data = data(server);
        long day = GameCalendar.day(server);
        List<QuestSyncPayload.QuestView> views = new ArrayList<>();
        for (QuestInstance quest : data.of(player.getUUID())) {
            QuestDefinition definition = definition(server, quest.quest());
            if (definition == null) {
                continue;
            }
            Optional<CitizenRecord> giver = CitizenManager.get(server, quest.giver());
            Component giverName = giver.map(record -> DialogueService.nameOf(server, record, player))
                    .orElse(Component.translatable(LCLang.NONE));
            GlobalPos target = null;
            int radius = 0;
            QuestObjective objective = definition.objective();
            if (objective instanceof QuestObjective.Delivery) {
                target = quest.recipient().flatMap(id -> CitizenManager.get(server, id)).map(r -> positionOf(server, r)).orElse(null);
            } else if (objective instanceof QuestObjective.Fetch || quest.stage() == QuestStage.RETURN) {
                target = giver.map(r -> positionOf(server, r)).orElse(null);
            } else if (objective instanceof QuestObjective.LostPet) {
                target = quest.searchCenter().orElse(null);
                radius = PET_SEARCH_RADIUS;
            } else {
                target = quest.target().orElse(null);
            }
            Optional<BlockPos> shown = target != null && target.dimension() == player.level().dimension()
                    ? Optional.of(target.pos()) : Optional.empty();
            List<String> members = new ArrayList<>();
            for (UUID member : quest.members()) {
                members.add(nameOf(server, member));
            }
            views.add(new QuestSyncPayload.QuestView(quest.id(), definition.title(), definition.description(),
                    objectiveText(server, player, quest, definition, giverName), giverName, quest.stage(),
                    (int) Math.max(0L, quest.deadlineDay() - day), shown, radius, members,
                    quest.owner().equals(player.getUUID()), rewardText(definition.reward(), player)));
        }
        List<QuestSyncPayload.InviteView> invites = new ArrayList<>();
        Map<UUID, Invite> open = INVITES.get(player.getUUID());
        if (open != null) {
            open.forEach((questId, invite) -> {
                QuestInstance quest = data.get(questId);
                QuestDefinition definition = quest == null ? null : definition(server, quest.quest());
                if (definition != null) {
                    invites.add(new QuestSyncPayload.InviteView(questId, definition.title(), invite.from()));
                }
            });
        }
        UUID tracked = data.tracked(player.getUUID());
        QuestInstance trackedQuest = tracked == null ? null : data.get(tracked);
        Optional<UUID> trackedId = trackedQuest != null && trackedQuest.isMember(player.getUUID()) ? Optional.of(tracked) : Optional.empty();
        CityRef here = CityLookup.cityAt(player.serverLevel(), player.blockPosition());
        int reputation = SocialService.reputation(player, here);
        Component reputationText = Component.translatable(LCLang.QUEST_LOG_REPUTATION,
                CityLookup.name(server, here, CitizenNames.languageOf(player)),
                ReputationLevel.of(reputation).component(), reputation);
        LCNetwork.sendToPlayer(player, new QuestSyncPayload(views, invites, trackedId, reputation, reputationText,
                CrimeService.fine(server, player.getUUID())));
    }

    private static String nameOf(MinecraftServer server, UUID player) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        return server.getProfileCache() == null ? "?" : server.getProfileCache().get(player).map(GameProfile::getName).orElse("?");
    }

    private static Component objectiveText(MinecraftServer server, ServerPlayer player, QuestInstance quest,
                                           QuestDefinition definition, Component giverName) {
        QuestObjective objective = definition.objective();
        if (objective instanceof QuestObjective.Delivery delivery) {
            Component recipient = quest.recipient().flatMap(id -> CitizenManager.get(server, id))
                    .map(record -> DialogueService.nameOf(server, record, player))
                    .orElse(Component.translatable(LCLang.NONE));
            return Component.translatable(LCLang.QUEST_OBJ_DELIVERY, delivery.itemName(), recipient);
        }
        if (objective instanceof QuestObjective.Fetch fetch) {
            int have = Math.min(fetch.items().countIn(player.getInventory()), fetch.items().count());
            return Component.translatable(LCLang.QUEST_OBJ_FETCH_PROGRESS, fetch.items().text(), giverName, have, fetch.items().count());
        }
        if (objective instanceof QuestObjective.LostPet pet) {
            return quest.stage() == QuestStage.RETURN
                    ? Component.translatable(LCLang.QUEST_OBJ_PET_RETURN, giverName, pet.petName())
                    : Component.translatable(LCLang.QUEST_OBJ_PET_SEARCH, pet.petName());
        }
        if (objective instanceof QuestObjective.Fix fix) {
            return quest.stage() == QuestStage.RETURN
                    ? Component.translatable(LCLang.QUEST_OBJ_REPORT, giverName)
                    : Component.translatable(LCLang.QUEST_OBJ_FIX, fix.target().component(), itemsText(fix.items()));
        }
        if (objective instanceof QuestObjective.Escort escort) {
            return Component.translatable(LCLang.QUEST_OBJ_ESCORT, giverName, escort.destination().component());
        }
        return Component.empty();
    }
}
