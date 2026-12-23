package dev.livingcities.city;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Street life: passers-by on the sidewalks around every player in a city, on top of the residents who live there.
 * Passers-by are temporary citizens ({@link CitizenRecord#passerby()}): they appear out of the player's sight,
 * walk the sidewalks ({@code PasserbyGoal}), may be borrowed as customers by a player's workplace and disappear
 * again when no player is near or after a while out of sight. More of them are out during the day, fewer at night
 * and in the rain. Nothing about them is saved.
 */
public final class CityPedestrians {
    private static final int INTERVAL = 20;
    private static final int SPAWNS_PER_PLAYER = 2;
    private static final int SPAWN_ATTEMPTS = 8;
    private static final double SPAWN_NEAR = 22.0D;
    private static final double SPAWN_VIEW = 72.0D;
    private static final long LIFETIME = 6_000L;
    private static final int EXCESS_MARGIN = 4;

    /** Passers-by created here (and by workplaces), with the game time they appeared. */
    private static final Map<CitizenId, Long> SPAWNED = new HashMap<>();

    private CityPedestrians() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(CityPedestrians::onServerStopping);
        bus.addListener(CityPedestrians::onServerStopped);
    }

    /** How many passers-by exist right now. */
    public static int count() {
        return SPAWNED.size();
    }

    /** Lets this manager clean up a passer-by created elsewhere (e.g. a customer who walked in from outside). */
    public static void adopt(MinecraftServer server, CitizenId id) {
        SPAWNED.put(id, server.overworld().getGameTime());
    }

    /**
     * Passers-by near a point who are just walking (no visit, conversation, walk with a player or companion to
     * follow), nearest first. Workplaces borrow them as customers.
     */
    public static List<CitizenEntity> idleNear(MinecraftServer server, ServerLevel level, Vec3 center, double radius) {
        List<CitizenEntity> result = new ArrayList<>();
        double max = radius * radius;
        // Someone walking with a companion would bring them along: leave pairs alone.
        java.util.Set<java.util.UUID> followed = new java.util.HashSet<>();
        for (CitizenId id : SPAWNED.keySet()) {
            CitizenManager.entity(server, id).map(CitizenEntity::companion).ifPresent(followed::add);
        }
        for (CitizenId id : SPAWNED.keySet()) {
            CitizenEntity entity = CitizenManager.entity(server, id).orElse(null);
            if (entity != null && entity.isAlive() && entity.level() == level && entity.position().distanceToSqr(center) <= max
                    && !followed.contains(entity.getUUID()) && !entity.inStreetChat()
                    && entity.visit() == null && entity.talkingWith().isEmpty() && entity.following() == null
                    && entity.companion() == null && !entity.isPassenger() && !entity.isSleeping()) {
                result.add(entity);
            }
        }
        result.sort(java.util.Comparator.comparingDouble(entity -> entity.position().distanceToSqr(center)));
        return result;
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        long now = level.getGameTime();
        int radius = LCGameplayConfig.CITIZENS.pedestrianRadius.get();
        cleanUp(server, level, now, radius);
        int base = LCGameplayConfig.CITIZENS.pedestrians.get();
        if (base <= 0) {
            return;
        }
        int target = (int) Math.round(base * crowdFactor(level));
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            Optional<CityRecord> city = CityRegistry.cityAt(level, player.blockPosition());
            if (city.isEmpty()) {
                continue;
            }
            List<CitizenEntity> around = around(server, player, radius);
            int missing = target - around.size();
            for (int i = 0; i < Math.min(SPAWNS_PER_PLAYER, missing); i++) {
                spawnOnStreet(server, level, city.get(), player, radius);
            }
            if (missing < -EXCESS_MARGIN) {
                // Night fell or it started to rain: someone out of sight goes home.
                for (CitizenEntity entity : around) {
                    if (canVanish(level, entity)) {
                        remove(server, entity.citizenId());
                        break;
                    }
                }
            }
        }
    }

    /** Share of the daytime crowd that is out now: full from 07:00 to 21:00, less in the evening, at night and in rain. */
    private static double crowdFactor(ServerLevel level) {
        int hour = (int) ((Math.floorMod(level.getDayTime(), 24_000L) / 1_000L + 6L) % 24L);
        double night = LCGameplayConfig.CITIZENS.pedestrianNightFactor.get();
        double factor;
        if (hour >= 7 && hour < 21) {
            factor = 1.0D;
        } else if (hour == 6 || hour == 21 || hour == 22) {
            factor = (1.0D + night) / 2.0D;
        } else {
            factor = night;
        }
        return level.isRaining() ? factor * 0.5D : factor;
    }

    private static List<CitizenEntity> around(MinecraftServer server, ServerPlayer player, int radius) {
        List<CitizenEntity> result = new ArrayList<>();
        double max = (double) radius * radius;
        for (CitizenId id : SPAWNED.keySet()) {
            CitizenEntity entity = CitizenManager.entity(server, id).orElse(null);
            if (entity != null && entity.level() == player.level() && entity.distanceToSqr(player) <= max) {
                result.add(entity);
            }
        }
        return result;
    }

    private static void cleanUp(MinecraftServer server, ServerLevel level, long now, int radius) {
        double far = radius + 24.0D;
        List<CitizenId> remove = new ArrayList<>();
        for (Map.Entry<CitizenId, Long> entry : SPAWNED.entrySet()) {
            CitizenId id = entry.getKey();
            CitizenRecord record = CitizenManager.get(server, id).orElse(null);
            if (record == null) {
                remove.add(id);
                continue;
            }
            CitizenEntity entity = CitizenManager.entity(server, id).orElse(null);
            if (entity == null) {
                remove.add(id);
                continue;
            }
            if (entity.visit() != null || entity.inStreetChat() || entity.talkingWith().isPresent() || entity.following() != null) {
                continue;
            }
            Vec3 pos = entity.position();
            boolean watched = entity.level() instanceof ServerLevel own && CitizenPlaces.isObserved(own, pos, far);
            if (!watched || now - entry.getValue() > LIFETIME && canVanish(level, entity)) {
                remove.add(id);
            }
        }
        for (CitizenId id : remove) {
            remove(server, id);
        }
    }

    private static boolean canVanish(ServerLevel level, CitizenEntity entity) {
        return !entity.inStreetChat() && entity.visit() == null && entity.talkingWith().isEmpty() && entity.following() == null
                && entity.level() == level && !CitizenPlaces.isNoticeable(level, entity.getEyePosition(), SPAWN_NEAR, SPAWN_VIEW);
    }

    private static void remove(MinecraftServer server, @Nullable CitizenId id) {
        if (id == null) {
            return;
        }
        SPAWNED.remove(id);
        if (CitizenManager.get(server, id).isPresent()) {
            CitizenManager.remove(server, id);
        }
    }

    // ------------------------------------------------------------------------------------------------ spawning

    private static void spawnOnStreet(MinecraftServer server, ServerLevel level, CityRecord city, ServerPlayer player, int radius) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = SPAWN_NEAR + 4.0D + random.nextDouble() * Math.max(1.0D, radius - SPAWN_NEAR - 8.0D);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            if (!city.contains(x, z)) {
                continue;
            }
            int[] point = Sidewalks.randomPointNear(city, x, z, random);
            if (!city.contains(point[0], point[1])) {
                continue;
            }
            BlockPos spot = Sidewalks.stand(level, city, point[0], point[1]);
            if (spot == null || !level.isPositionEntityTicking(spot)
                    || CitizenPlaces.isNoticeable(level, Vec3.atBottomCenterOf(spot).add(0.0D, 1.6D, 0.0D), SPAWN_NEAR, SPAWN_VIEW)) {
                continue;
            }
            CitizenEntity first = spawn(server, level, spot, null);
            if (first != null && random.nextDouble() < LCGameplayConfig.CITIZENS.pedestrianGroupChance.get()) {
                CitizenRecord record = first.record();
                AgeGroup companionAge = record != null && record.ageGroup() != AgeGroup.CHILD && random.nextFloat() < 0.45F
                        ? AgeGroup.CHILD : AgeGroup.ADULT;
                CitizenEntity second = spawn(server, level, spot, companionAge);
                if (second != null) {
                    second.setCompanion(first.getUUID());
                }
            }
            return;
        }
    }

    /**
     * Creates a passer-by at the spot (a random life stage when {@code age} is {@code null}). Returns the entity, or
     * {@code null} if it could not be added.
     */
    @Nullable
    public static CitizenEntity spawn(MinecraftServer server, ServerLevel level, BlockPos spot, @Nullable AgeGroup age) {
        CitizenEntity entity = LCEntities.CITIZEN.get().create(level);
        if (entity == null) {
            return null;
        }
        RandomSource random = level.getRandom();
        CitizenRecord record = CitizenFactory.createPasserby(server, random, age, GlobalPos.of(level.dimension(), spot));
        CitizenManager.register(server, record);
        entity.assignRecord(record.id());
        entity.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        if (!level.addFreshEntity(entity) || entity.isRemoved()) {
            CitizenManager.remove(server, record.id());
            return null;
        }
        if (random.nextFloat() < 0.22F) {
            entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(carried(record.ageGroup(), random)));
        }
        SPAWNED.put(record.id(), level.getGameTime());
        return entity;
    }

    /** Something to carry along: a loaf, a book, a newspaper, flowers… */
    private static Item carried(AgeGroup age, RandomSource random) {
        Item[] items = switch (age) {
            case CHILD -> new Item[]{Items.COOKIE, Items.APPLE, Items.POPPY, Items.DANDELION, Items.STICK};
            case ELDER -> new Item[]{Items.BOOK, Items.BREAD, Items.PAPER, Items.POPPY, Items.CARROT};
            default -> new Item[]{Items.BREAD, Items.BOOK, Items.PAPER, Items.MAP, Items.APPLE, Items.POPPY, Items.CAKE, Items.MILK_BUCKET};
        };
        return items[random.nextInt(items.length)];
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    /** Passers-by are not saved: remove them before the world is written. */
    private static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (CitizenId id : List.copyOf(SPAWNED.keySet())) {
            remove(server, id);
        }
        // Passers-by left over from an earlier crash.
        for (CitizenRecord record : List.copyOf(CitizenManager.all(server))) {
            if (record.passerby()) {
                CitizenManager.remove(server, record.id());
            }
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SPAWNED.clear();
    }
}
