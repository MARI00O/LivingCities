package dev.livingcities.family;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityPedestrians;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEnv;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.registry.LCEntities;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A wedding where the player stands: guests (citizens and invited LAN players) gather around, the officiant asks the
 * question, the player answers by right-clicking the fiancé or the officiant, and the couple is married among
 * fireworks. The cost is paid when the ceremony starts and refunded if it is called off. Ceremonies live in memory
 * only; a server stop calls running ones off (with a refund).
 */
public final class WeddingCeremony {
    private static final int TICK_INTERVAL = 10;
    private static final int CELEBRATE_TICKS = 240;
    private static final double PARTICIPANT_RANGE = 48.0D;
    private static final int[] COLORS = {0xFF6FA8, 0xFFFFFF, 0xFFD24A, 0x9AD7FF, 0xC88CFF};

    public enum Phase {
        GATHER,
        VOWS,
        CELEBRATE
    }

    static final class Ceremony {
        final UUID owner;
        final String ownerName;
        final CitizenId fiance;
        final ResourceKey<Level> dimension;
        final BlockPos venue;
        final BlockPos fianceSpot;
        final BlockPos officiantSpot;
        final long paid;
        final Set<UUID> invited;
        final Set<UUID> joined = new LinkedHashSet<>();
        final List<CitizenId> guests = new ArrayList<>();
        @Nullable
        CitizenId officiant;
        Phase phase = Phase.GATHER;
        long phaseStart;

        Ceremony(UUID owner, String ownerName, CitizenId fiance, ResourceKey<Level> dimension, BlockPos venue, BlockPos fianceSpot,
                 BlockPos officiantSpot, long paid, Set<UUID> invited, long now) {
            this.owner = owner;
            this.ownerName = ownerName;
            this.fiance = fiance;
            this.dimension = dimension;
            this.venue = venue;
            this.fianceSpot = fianceSpot;
            this.officiantSpot = officiantSpot;
            this.paid = paid;
            this.invited = invited;
            this.phaseStart = now;
        }
    }

    /** A wedding a player is invited to (for the family screen). */
    public record Invitation(UUID owner, String ownerName, Phase phase) {
    }

    private static final Map<UUID, Set<UUID>> PLANNED = new HashMap<>();
    private static final Map<UUID, Ceremony> ACTIVE = new LinkedHashMap<>();

    private WeddingCeremony() {
    }

    // ------------------------------------------------------------------------------------------------ planning

    /** Adds or removes an online player from the guest list. Returns an error or {@code null}. */
    @Nullable
    public static Component toggleInvite(ServerPlayer owner, String name) {
        ServerPlayer guest = owner.server.getPlayerList().getPlayerByName(name);
        if (guest == null || guest == owner) {
            return Component.translatable(LCLang.FAMILY_ERROR_PLAYER, name);
        }
        Set<UUID> list = PLANNED.computeIfAbsent(owner.getUUID(), id -> new LinkedHashSet<>());
        if (!list.remove(guest.getUUID())) {
            list.add(guest.getUUID());
        }
        Ceremony running = ACTIVE.get(owner.getUUID());
        if (running != null && running.phase != Phase.CELEBRATE && list.contains(guest.getUUID()) && running.invited.add(guest.getUUID())) {
            sendInvitation(owner, guest);
        }
        return null;
    }

    public static Set<UUID> planned(UUID owner) {
        return Set.copyOf(PLANNED.getOrDefault(owner, Set.of()));
    }

    @Nullable
    public static Phase phaseOf(UUID owner) {
        Ceremony ceremony = ACTIVE.get(owner);
        return ceremony == null ? null : ceremony.phase;
    }

    /** Weddings the player is invited to and has not joined yet. */
    public static List<Invitation> invitationsFor(UUID player) {
        List<Invitation> list = new ArrayList<>();
        for (Ceremony ceremony : ACTIVE.values()) {
            if (ceremony.invited.contains(player) && !ceremony.joined.contains(player) && ceremony.phase != Phase.CELEBRATE) {
                list.add(new Invitation(ceremony.owner, ceremony.ownerName, ceremony.phase));
            }
        }
        return list;
    }

    /** Whether the citizen takes part in a running wedding (it must not be despawned or sent away). */
    public static boolean involves(CitizenId citizen) {
        for (Ceremony ceremony : ACTIVE.values()) {
            if (ceremony.fiance.equals(citizen) || citizen.equals(ceremony.officiant) || ceremony.guests.contains(citizen)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ starting

    /** Starts the wedding at the player's position. Returns an error or {@code null}. */
    @Nullable
    public static Component start(ServerPlayer owner) {
        Household household = FamilyService.household(owner);
        MinecraftServer server = owner.server;
        if (household.fiance == null) {
            return Component.translatable(LCLang.FAMILY_ERROR_NOT_ENGAGED);
        }
        if (ACTIVE.containsKey(owner.getUUID())) {
            return Component.translatable(LCLang.FAMILY_ERROR_WEDDING_RUNNING);
        }
        CitizenRecord fiance = CitizenManager.get(server, household.fiance).orElse(null);
        if (fiance == null) {
            household.fiance = null;
            return Component.translatable(LCLang.FAMILY_ERROR_NOT_ENGAGED);
        }
        ServerLevel level = owner.serverLevel();
        BlockPos venue = owner.blockPosition();
        if (!CitizenPlaces.isStandable(level, venue)) {
            return Component.translatable(LCLang.FAMILY_ERROR_VENUE);
        }
        long cost = LCGameplayConfig.FAMILY.weddingCost.get();
        if (cost > 0 && !BankService.charge(owner, cost, TransactionType.WEDDING, "")) {
            return Component.translatable(LCLang.FAMILY_ERROR_MONEY, Money.text(cost, owner));
        }
        float yaw = owner.getYRot();
        double dx = -Mth.sin(yaw * Mth.DEG_TO_RAD);
        double dz = Mth.cos(yaw * Mth.DEG_TO_RAD);
        BlockPos officiantSpot = spotNear(level, venue.offset((int) Math.round(dx * 3.0D), 0, (int) Math.round(dz * 3.0D)), venue);
        BlockPos fianceSpot = spotNear(level, venue.offset((int) Math.round(-dz * 1.6D), 0, (int) Math.round(dx * 1.6D)), venue);
        Set<UUID> invited = new LinkedHashSet<>(PLANNED.getOrDefault(owner.getUUID(), Set.of()));
        Ceremony ceremony = new Ceremony(owner.getUUID(), owner.getGameProfile().getName(), fiance.id(), level.dimension(), venue,
                fianceSpot, officiantSpot, cost, invited, level.getGameTime());
        ACTIVE.put(owner.getUUID(), ceremony);

        bringFiance(server, level, ceremony, fiance);
        CitizenEntity officiant = CityPedestrians.spawn(server, level, officiantSpot, AgeGroup.ADULT);
        if (officiant != null) {
            officiant.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.BOOK));
            officiant.setVisit(new CitizenVisit(officiantSpot).setLookAt(owner.getUUID()).setStayUntil(CitizenVisit.FOREVER));
            ceremony.officiant = officiant.citizenId();
        }
        spawnGuests(server, level, ceremony, owner);
        for (UUID id : invited) {
            ServerPlayer guest = server.getPlayerList().getPlayer(id);
            if (guest != null) {
                sendInvitation(owner, guest);
            }
        }
        Component name = FamilyService.displayName(server, fiance, owner.getUUID());
        owner.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_STARTED, name,
                LCGameplayConfig.FAMILY.weddingGatherSeconds.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
        level.playSound(null, venue, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        return null;
    }

    private static void sendInvitation(ServerPlayer owner, ServerPlayer guest) {
        guest.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_INVITATION, owner.getDisplayName(),
                Component.keybind(LCLang.KEY_FAMILY)).withStyle(ChatFormatting.AQUA));
        LCNetwork.sendToPlayer(guest, new ToastPayload(Component.translatable(LCLang.FAMILY_TOAST_INVITATION),
                Component.translatable(LCLang.FAMILY_WEDDING_INVITATION_SHORT, owner.getDisplayName())));
    }

    private static BlockPos spotNear(ServerLevel level, BlockPos wanted, BlockPos fallback) {
        if (CitizenPlaces.isStandable(level, wanted)) {
            return wanted;
        }
        BlockPos ground = CitizenPlaces.groundNear(level, wanted.getX(), wanted.getZ(), wanted.getY());
        if (ground != null && Math.abs(ground.getY() - fallback.getY()) <= 3) {
            return ground;
        }
        BlockPos near = CitizenPlaces.standableNear(level, fallback, 3);
        return near != null ? near : fallback;
    }

    /** The fiancé walks over when nearby, otherwise arrives (teleported or spawned) next to the venue. */
    private static void bringFiance(MinecraftServer server, ServerLevel level, Ceremony ceremony, CitizenRecord fiance) {
        CitizenEntity entity = CitizenManager.entity(server, fiance.id()).orElse(null);
        if (entity != null && entity.level() != level) {
            entity.discard();
            entity = null;
        }
        if (entity == null) {
            entity = LCEntities.CITIZEN.get().create(level);
            if (entity == null) {
                return;
            }
            entity.assignRecord(fiance.id());
            BlockPos spot = ceremony.fianceSpot;
            entity.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 0.0F);
            if (!level.addFreshEntity(entity)) {
                return;
            }
        } else {
            if (entity.isSleeping()) {
                entity.stopSleeping();
            }
            if (entity.isPassenger()) {
                entity.stopRiding();
            }
            if (entity.distanceToSqr(ceremony.fianceSpot.getCenter()) > 32.0D * 32.0D) {
                entity.teleportTo(ceremony.fianceSpot.getX() + 0.5D, ceremony.fianceSpot.getY(), ceremony.fianceSpot.getZ() + 0.5D);
            }
        }
        entity.setFollowing(null, 0L);
        entity.setVisit(new CitizenVisit(ceremony.fianceSpot).setReach(1.0D).setLookAt(ceremony.owner).setStayUntil(CitizenVisit.FOREVER));
    }

    private static void spawnGuests(MinecraftServer server, ServerLevel level, Ceremony ceremony, ServerPlayer owner) {
        int count = LCGameplayConfig.FAMILY.weddingGuests.get();
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0D * i / Math.max(1, count) + random.nextDouble() * 0.3D;
            double radius = 4.5D + random.nextDouble() * 1.5D;
            BlockPos seat = ceremony.venue.offset((int) Math.round(Math.cos(angle) * radius), 0, (int) Math.round(Math.sin(angle) * radius));
            BlockPos spot = spotNear(level, seat, ceremony.venue);
            BlockPos far = ceremony.venue.offset((int) Math.round(Math.cos(angle) * 14.0D), 0, (int) Math.round(Math.sin(angle) * 14.0D));
            BlockPos start = CitizenPlaces.isStandable(level, far) ? far : spot;
            CitizenEntity guest = CityPedestrians.spawn(server, level, start, random.nextInt(4) == 0 ? AgeGroup.CHILD : null);
            if (guest != null) {
                guest.setVisit(new CitizenVisit(spot).setLookAt(owner.getUUID()).setStayUntil(CitizenVisit.FOREVER));
                ceremony.guests.add(guest.citizenId());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ joining

    /** An invited player joins: they appear next to the venue and the family will know them. */
    @Nullable
    public static Component join(ServerPlayer guest, UUID owner) {
        Ceremony ceremony = ACTIVE.get(owner);
        if (ceremony == null || !ceremony.invited.contains(guest.getUUID()) || ceremony.phase == Phase.CELEBRATE) {
            return Component.translatable(LCLang.FAMILY_ERROR_NO_WEDDING);
        }
        ServerLevel level = guest.server.getLevel(ceremony.dimension);
        if (level == null) {
            return Component.translatable(LCLang.FAMILY_ERROR_NO_WEDDING);
        }
        ceremony.joined.add(guest.getUUID());
        FamilyService.addFriend(guest.server, owner, guest.getUUID(), guest.getGameProfile().getName());
        BlockPos spot = spotNear(level, ceremony.venue.offset(0, 0, -5), ceremony.venue);
        guest.teleportTo(level, spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, guest.getYRot(), guest.getXRot());
        ServerPlayer host = guest.server.getPlayerList().getPlayer(owner);
        if (host != null) {
            host.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_GUEST_JOINED, guest.getDisplayName())
                    .withStyle(ChatFormatting.AQUA));
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the ceremony

    /** Right-click on a citizen. Returns {@code true} if the wedding used the click. */
    public static boolean onInteract(ServerPlayer player, CitizenEntity entity) {
        Ceremony ceremony = ACTIVE.get(player.getUUID());
        CitizenId id = entity.citizenId();
        if (ceremony == null || id == null || !(id.equals(ceremony.fiance) || id.equals(ceremony.officiant))) {
            return false;
        }
        if (ceremony.phase == Phase.GATHER) {
            long left = LCGameplayConfig.FAMILY.weddingGatherSeconds.get() - (player.serverLevel().getGameTime() - ceremony.phaseStart) / 20L;
            player.displayClientMessage(Component.translatable(LCLang.FAMILY_WEDDING_WAIT, Math.max(1L, left))
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return true;
        }
        if (ceremony.phase == Phase.VOWS) {
            sayIDo(player, ceremony);
            return true;
        }
        return false;
    }

    private static void sayIDo(ServerPlayer owner, Ceremony ceremony) {
        MinecraftServer server = owner.server;
        CitizenRecord fiance = CitizenManager.get(server, ceremony.fiance).orElse(null);
        if (fiance == null) {
            cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
            return;
        }
        ServerLevel level = owner.serverLevel();
        broadcastChat(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_PLAYER_I_DO, owner.getDisplayName()));
        CitizenEntity fianceEntity = CitizenManager.entity(server, ceremony.fiance).orElse(null);
        speak(server, ceremony, fianceEntity, fiance, DialogueContext.WEDDING_I_DO);
        CitizenEntity officiant = ceremony.officiant == null ? null : CitizenManager.entity(server, ceremony.officiant).orElse(null);
        if (officiant != null && officiant.record() != null) {
            speak(server, ceremony, officiant, officiant.record(), DialogueContext.WEDDING_PRONOUNCE,
                    owner.getDisplayName(), FamilyService.displayName(server, fiance, owner.getUUID()));
        }
        FamilyService.marry(server, ceremony.owner, ceremony.ownerName, fiance);
        for (UUID guest : ceremony.joined) {
            FamilyService.addFriend(server, ceremony.owner, guest, nameOf(server, guest));
        }
        ceremony.phase = Phase.CELEBRATE;
        ceremony.phaseStart = level.getGameTime();
        PLANNED.remove(ceremony.owner);
        level.playSound(null, ceremony.venue, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.playSound(null, ceremony.venue, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2F, 1.2F);
        if (fianceEntity != null) {
            level.sendParticles(ParticleTypes.HEART, fianceEntity.getX(), fianceEntity.getEyeY() + 0.4D, fianceEntity.getZ(), 12, 0.6D, 0.4D, 0.6D, 0.0D);
        }
        level.sendParticles(ParticleTypes.HEART, owner.getX(), owner.getEyeY() + 0.4D, owner.getZ(), 8, 0.5D, 0.4D, 0.5D, 0.0D);
        Component name = FamilyService.displayName(server, fiance, owner.getUUID());
        for (ServerPlayer player : participants(server, ceremony)) {
            player.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_MARRIED, owner.getDisplayName(),
                    DialogueService.nameOf(server, fiance, player)).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
        LCNetwork.sendToPlayer(owner, new ToastPayload(Component.translatable(LCLang.FAMILY_TOAST_MARRIED), name));
        RandomSource random = level.getRandom();
        int cheers = 0;
        for (CitizenId id : ceremony.guests) {
            CitizenEntity guest = CitizenManager.entity(server, id).orElse(null);
            if (guest != null && guest.record() != null && cheers < 2 && random.nextBoolean()) {
                speak(server, ceremony, guest, guest.record(), DialogueContext.WEDDING_GUEST);
                cheers++;
            }
        }
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty() || server.getTickCount() % TICK_INTERVAL != 0) {
            return;
        }
        for (Ceremony ceremony : List.copyOf(ACTIVE.values())) {
            ServerLevel level = server.getLevel(ceremony.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(ceremony.owner);
            if (level == null || owner == null) {
                cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
                continue;
            }
            long elapsed = level.getGameTime() - ceremony.phaseStart;
            CitizenRecord fiance = CitizenManager.get(server, ceremony.fiance).orElse(null);
            if (fiance == null) {
                cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
                continue;
            }
            switch (ceremony.phase) {
                case GATHER -> {
                    keepFiance(server, level, ceremony, fiance);
                    if (elapsed >= LCGameplayConfig.FAMILY.weddingGatherSeconds.get() * 20L) {
                        beginVows(server, level, ceremony, owner, fiance);
                    }
                }
                case VOWS -> {
                    keepFiance(server, level, ceremony, fiance);
                    if (elapsed >= LCGameplayConfig.FAMILY.weddingVowSeconds.get() * 20L) {
                        cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_TIMEOUT));
                    } else if (elapsed % 400L < TICK_INTERVAL && elapsed > 0) {
                        owner.displayClientMessage(Component.translatable(LCLang.FAMILY_WEDDING_HINT,
                                FamilyService.displayName(server, fiance, owner.getUUID())).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    }
                }
                case CELEBRATE -> {
                    if (elapsed % 20L < TICK_INTERVAL && elapsed < CELEBRATE_TICKS - 40) {
                        fireworks(level, ceremony);
                    }
                    if (elapsed >= CELEBRATE_TICKS) {
                        finish(server, ceremony);
                    }
                }
            }
        }
    }

    private static void beginVows(MinecraftServer server, ServerLevel level, Ceremony ceremony, ServerPlayer owner, CitizenRecord fiance) {
        ceremony.phase = Phase.VOWS;
        ceremony.phaseStart = level.getGameTime();
        level.playSound(null, ceremony.venue, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.0F, 0.8F);
        CitizenEntity officiant = ceremony.officiant == null ? null : CitizenManager.entity(server, ceremony.officiant).orElse(null);
        Component fianceName = FamilyService.displayName(server, fiance, owner.getUUID());
        if (officiant != null && officiant.record() != null) {
            speak(server, ceremony, officiant, officiant.record(), DialogueContext.WEDDING_OFFICIANT, owner.getDisplayName(), fianceName);
        }
        speak(server, ceremony, CitizenManager.entity(server, ceremony.fiance).orElse(null), fiance, DialogueContext.WEDDING_VOWS);
        owner.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_HINT, fianceName).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Keeps the fiancé at the altar (brings them back when the walk failed or the entity was unloaded). */
    private static void keepFiance(MinecraftServer server, ServerLevel level, Ceremony ceremony, CitizenRecord fiance) {
        CitizenEntity entity = CitizenManager.entity(server, fiance.id()).orElse(null);
        if (entity == null || entity.level() != level) {
            bringFiance(server, level, ceremony, fiance);
            return;
        }
        CitizenVisit visit = entity.visit();
        if (visit == null || visit.failed() || !visit.target().equals(ceremony.fianceSpot)) {
            if (visit != null && visit.failed()) {
                entity.teleportTo(ceremony.fianceSpot.getX() + 0.5D, ceremony.fianceSpot.getY(), ceremony.fianceSpot.getZ() + 0.5D);
            }
            entity.setVisit(new CitizenVisit(ceremony.fianceSpot).setReach(1.0D).setLookAt(ceremony.owner).setStayUntil(CitizenVisit.FOREVER));
        }
    }

    private static void fireworks(ServerLevel level, Ceremony ceremony) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 2; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double x = ceremony.venue.getX() + 0.5D + Math.cos(angle) * 9.0D;
            double z = ceremony.venue.getZ() + 0.5D + Math.sin(angle) * 9.0D;
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            int color = COLORS[random.nextInt(COLORS.length)];
            int fade = COLORS[random.nextInt(COLORS.length)];
            FireworkExplosion.Shape shape = random.nextInt(3) == 0 ? FireworkExplosion.Shape.STAR : FireworkExplosion.Shape.LARGE_BALL;
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + random.nextInt(2),
                    List.of(new FireworkExplosion(shape, IntList.of(color), IntList.of(fade), true, true))));
            level.addFreshEntity(new FireworkRocketEntity(level, x, ceremony.venue.getY() + 1.0D, z, rocket));
        }
    }

    private static void finish(MinecraftServer server, Ceremony ceremony) {
        ACTIVE.remove(ceremony.owner);
        release(server, ceremony);
    }

    /** Calls a wedding off and refunds the cost. */
    static void cancel(MinecraftServer server, Ceremony ceremony, Component reason) {
        ACTIVE.remove(ceremony.owner);
        release(server, ceremony);
        ServerPlayer owner = server.getPlayerList().getPlayer(ceremony.owner);
        if (owner != null) {
            if (ceremony.paid > 0) {
                BankService.credit(owner, ceremony.paid, TransactionType.WEDDING, "refund");
            }
            owner.sendSystemMessage(reason.copy().withStyle(ChatFormatting.YELLOW));
        }
        for (UUID guest : ceremony.joined) {
            ServerPlayer player = server.getPlayerList().getPlayer(guest);
            if (player != null) {
                player.sendSystemMessage(Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    /** Lets the fiancé, the officiant and the guests go about their day again. */
    private static void release(MinecraftServer server, Ceremony ceremony) {
        CitizenManager.entity(server, ceremony.fiance).ifPresent(entity -> entity.setVisit(null));
        if (ceremony.officiant != null) {
            CitizenManager.entity(server, ceremony.officiant).ifPresent(entity -> {
                entity.setVisit(null);
                entity.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            });
        }
        for (CitizenId guest : ceremony.guests) {
            CitizenManager.entity(server, guest).ifPresent(entity -> entity.setVisit(null));
        }
    }

    /** The owner cancels a wedding that has not reached the vows' answer yet. */
    @Nullable
    public static Component cancelByOwner(ServerPlayer owner) {
        Ceremony ceremony = ACTIVE.get(owner.getUUID());
        if (ceremony == null || ceremony.phase == Phase.CELEBRATE) {
            return Component.translatable(LCLang.FAMILY_ERROR_NO_WEDDING);
        }
        cancel(owner.server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
        return null;
    }

    // ------------------------------------------------------------------------------------------------ talking

    private static List<ServerPlayer> participants(MinecraftServer server, Ceremony ceremony) {
        List<ServerPlayer> players = new ArrayList<>();
        ServerLevel level = server.getLevel(ceremony.dimension);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean near = level != null && player.level() == level
                    && player.distanceToSqr(ceremony.venue.getCenter()) < PARTICIPANT_RANGE * PARTICIPANT_RANGE;
            if (near || player.getUUID().equals(ceremony.owner) || ceremony.joined.contains(player.getUUID())) {
                players.add(player);
            }
        }
        return players;
    }

    private static void broadcastChat(MinecraftServer server, Ceremony ceremony, Component line) {
        for (ServerPlayer player : participants(server, ceremony)) {
            player.sendSystemMessage(line.copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** A citizen says a line of the context to every participant, in each player's language. */
    private static void speak(MinecraftServer server, Ceremony ceremony, @Nullable CitizenEntity entity, CitizenRecord record,
                              DialogueContext context, Object... extras) {
        for (ServerPlayer player : participants(server, ceremony)) {
            Component name = entity != null ? DialogueService.nameOf(entity, record, player) : DialogueService.nameOf(server, record, player);
            DialogueService.chat(player, name, DialogueLibrary.say(context, DialogueEnv.of(player, entity, record), name, extras));
        }
    }

    private static String nameOf(MinecraftServer server, UUID player) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        return online != null ? online.getGameProfile().getName() : player.toString().substring(0, 8);
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    public static void onCitizenRemoved(MinecraftServer server, CitizenId citizen) {
        for (Ceremony ceremony : List.copyOf(ACTIVE.values())) {
            if (ceremony.fiance.equals(citizen) && ceremony.phase != Phase.CELEBRATE) {
                cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
            }
            ceremony.guests.remove(citizen);
            if (citizen.equals(ceremony.officiant)) {
                ceremony.officiant = null;
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        Ceremony ceremony = ACTIVE.get(player.getUUID());
        if (ceremony != null && ceremony.phase != Phase.CELEBRATE) {
            cancel(player.server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
        } else if (ceremony != null) {
            finish(player.server, ceremony);
        }
        PLANNED.remove(player.getUUID());
        for (Set<UUID> list : PLANNED.values()) {
            list.remove(player.getUUID());
        }
    }

    public static void onServerStopping(MinecraftServer server) {
        for (Ceremony ceremony : List.copyOf(ACTIVE.values())) {
            if (ceremony.phase == Phase.CELEBRATE) {
                finish(server, ceremony);
            } else {
                cancel(server, ceremony, Component.translatable(LCLang.FAMILY_WEDDING_CANCELLED));
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
        PLANNED.clear();
    }

    /** Test helper: whether a ceremony is running for the player. */
    public static boolean isRunning(UUID owner) {
        return ACTIVE.containsKey(owner);
    }
}
