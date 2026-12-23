package dev.livingcities.shop;

import dev.livingcities.business.BusinessRecord;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityPedestrians;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCPoiTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Walk-in customers of shop counters, one at a time per counter: a passer-by near a player is sent into a shop
 * whose seller stands at the counter, walks up to the counter, waits a moment, buys something and walks out again.
 * Works for every shop, bought by a player or not. Residents on a shopping errand ({@code CitizenRoutineGoal}) take
 * the same slot, so a counter never has more than one customer. Server only, nothing is saved.
 */
public final class ShopCustomers {
    private static final int INTERVAL = 20;
    /** Counters this close to a player get customers. */
    private static final int PLAYER_RADIUS = 40;
    private static final int MAX_COUNTERS_PER_PLAYER = 8;
    /** Passers-by this close to a counter can be sent in. */
    private static final double CUSTOMER_RADIUS = 36.0D;
    private static final long WALK_TIMEOUT = 1_800L;
    private static final long WAIT_FOR_SELLER = 400L;
    /** A claim by a resident that was never released runs out after this long. */
    private static final long CLAIM_TIMEOUT = 2_400L;
    private static final double SELLER_SPOT_DISTANCE = 1.6D;

    private enum Phase { WALKING, WAITING }

    private static final class Customer {
        final UUID entity;
        @Nullable
        final CitizenId passerby;
        final long since;
        @Nullable
        CitizenVisit visit;
        @Nullable
        BlockPos exit;
        Phase phase = Phase.WALKING;
        long arrivedAt;
        long buyAt;

        Customer(UUID entity, @Nullable CitizenId passerby, long since) {
            this.entity = entity;
            this.passerby = passerby;
            this.since = since;
        }
    }

    private static final Map<GlobalPos, Customer> CUSTOMERS = new HashMap<>();
    private static final Map<GlobalPos, Long> NEXT = new HashMap<>();


    private ShopCustomers() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(ShopCustomers::onServerStopped);
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        CUSTOMERS.clear();
        NEXT.clear();
    }

    // ------------------------------------------------------------------------------------------------ queries

    /**
     * Whether someone sells at the counter right now: a citizen working there, or a player of the business standing
     * behind it. A player who is not part of the business stands there only for a job shift: then nobody sells here.
     */
    public static boolean attended(ServerLevel level, BlockPos counter) {
        return seller(level, counter) != null;
    }

    /** The citizen or player selling at the counter, if any. */
    @Nullable
    public static Entity seller(ServerLevel level, BlockPos counter) {
        BlockState state = level.getBlockState(counter);
        if (!(level.getBlockEntity(counter) instanceof ShopBlockEntity shop)) {
            return null;
        }
        Vec3 spot = Vec3.atBottomCenterOf(CitizenPlaces.behindOf(state, counter));
        BusinessRecord business = shop.business();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.position().distanceToSqr(spot) <= SELLER_SPOT_DISTANCE * SELLER_SPOT_DISTANCE) {
                return business != null && business.role(player.getUUID()) != null ? player : null;
            }
        }
        List<CitizenEntity> citizens = level.getEntitiesOfClass(CitizenEntity.class, new AABB(counter).inflate(4.0D),
                citizen -> citizen.isAlive() && citizen.isWorkingAt(counter));
        return citizens.isEmpty() ? null : citizens.get(0);
    }

    /** Whether a customer is at or on the way to this counter. */
    public static boolean busy(ServerLevel level, BlockPos counter) {
        return CUSTOMERS.containsKey(GlobalPos.of(level.dimension(), counter.immutable()));
    }

    /**
     * A resident on a shopping errand takes the customer slot of a counter.
     *
     * @return whether the slot was free (or already this citizen's)
     */
    public static boolean claim(ServerLevel level, BlockPos counter, CitizenEntity citizen) {
        GlobalPos key = GlobalPos.of(level.dimension(), counter.immutable());
        Customer current = CUSTOMERS.get(key);
        if (current != null) {
            return current.entity.equals(citizen.getUUID());
        }
        CUSTOMERS.put(key, new Customer(citizen.getUUID(), null, level.getGameTime()));
        return true;
    }

    /** A resident is done shopping (or changed its mind). */
    public static void release(ServerLevel level, BlockPos counter, CitizenEntity citizen) {
        GlobalPos key = GlobalPos.of(level.dimension(), counter.immutable());
        Customer current = CUSTOMERS.get(key);
        if (current != null && current.entity.equals(citizen.getUUID())) {
            CUSTOMERS.remove(key);
            cooldown(level, key);
        }
    }

    /** Number of counters with a customer right now (diagnostics). */
    public static int activeCustomers() {
        return CUSTOMERS.size();
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        long now = level.getGameTime();
        update(server, now);
        if (!LCGameplayConfig.BUSINESS.walkInCustomers.get() || LCGameplayConfig.CITIZENS.pedestrians.get() <= 0) {
            return;
        }
        RandomSource random = level.getRandom();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (BlockPos counter : CitizenPlaces.nearby(level, LCPoiTypes.SHOP_COUNTER.getKey(), player.blockPosition(),
                    PLAYER_RADIUS, MAX_COUNTERS_PER_PLAYER)) {
                if (seen.add(counter)) {
                    consider(server, level, counter, now, random);
                }
            }
        }
    }

    /** Sends a passer-by into the shop if its turn has come, the seller is there and nobody else is shopping. */
    private static void consider(MinecraftServer server, ServerLevel level, BlockPos counter, long now, RandomSource random) {
        GlobalPos key = GlobalPos.of(level.dimension(), counter.immutable());
        if (CUSTOMERS.containsKey(key)) {
            return;
        }
        Long next = NEXT.get(key);
        if (next == null) {
            // First time seen: stagger the shops so they do not all get a customer at once.
            NEXT.put(key, now + random.nextInt(Math.max(1, interval() / 2)));
            return;
        }
        if (now < next || !level.isLoaded(counter) || !(level.getBlockEntity(counter) instanceof ShopBlockEntity)) {
            return;
        }
        Entity seller = seller(level, counter);
        if (seller == null) {
            return;
        }
        BlockPos front = CitizenPlaces.frontOf(level.getBlockState(counter), counter);
        List<CitizenEntity> idle = CityPedestrians.idleNear(server, level, Vec3.atCenterOf(front), CUSTOMER_RADIUS);
        if (idle.isEmpty()) {
            NEXT.put(key, now + 200L);
            return;
        }
        CitizenEntity entity = idle.get(random.nextInt(Math.min(3, idle.size())));
        Customer customer = new Customer(entity.getUUID(), entity.citizenId(), now);
        customer.exit = entity.blockPosition();
        customer.visit = new CitizenVisit(front).setReach(1.0D).setLookAt(seller.getUUID());
        entity.setVisit(customer.visit);
        CUSTOMERS.put(key, customer);
    }

    /** Moves every passer-by customer along: walking in, waiting at the counter, buying and walking out. */
    private static void update(MinecraftServer server, long now) {
        Iterator<Map.Entry<GlobalPos, Customer>> it = CUSTOMERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<GlobalPos, Customer> entry = it.next();
            GlobalPos key = entry.getKey();
            Customer customer = entry.getValue();
            ServerLevel level = server.getLevel(key.dimension());
            if (level == null) {
                it.remove();
                continue;
            }
            if (customer.passerby == null) {
                // A resident: its routine releases the slot; only clean up what was forgotten.
                Entity entity = level.getEntity(customer.entity);
                if (entity == null || !entity.isAlive() || now - customer.since > CLAIM_TIMEOUT) {
                    it.remove();
                    cooldown(level, key);
                }
                continue;
            }
            CitizenEntity entity = CitizenManager.entity(server, customer.passerby).orElse(null);
            if (entity == null || !entity.isAlive() || entity.visit() != customer.visit) {
                // Gone, or someone else (a player's workplace, a conversation) took over.
                it.remove();
                cooldown(level, key);
                continue;
            }
            CitizenVisit visit = customer.visit;
            switch (customer.phase) {
                case WALKING -> {
                    if (visit.arrived()) {
                        customer.phase = Phase.WAITING;
                        customer.arrivedAt = now;
                        customer.buyAt = now + 40L + level.getRandom().nextInt(60);
                    } else if (visit.failed() || now - customer.since > WALK_TIMEOUT) {
                        leave(level, key, customer, entity);
                        it.remove();
                    }
                }
                case WAITING -> {
                    if (now < customer.buyAt) {
                        continue;
                    }
                    Entity seller = seller(level, key.pos());
                    if (seller != null) {
                        buy(level, key.pos(), entity, seller);
                        leave(level, key, customer, entity);
                        it.remove();
                    } else if (now - customer.arrivedAt > WAIT_FOR_SELLER) {
                        leave(level, key, customer, entity);
                        it.remove();
                    }
                }
            }
        }
    }

    private static void buy(ServerLevel level, BlockPos counter, CitizenEntity customer, Entity seller) {
        if (!(level.getBlockEntity(counter) instanceof ShopBlockEntity shop)) {
            return;
        }
        ItemStack bought = shop.sellToCitizen(level.getRandom(), true);
        if (!bought.isEmpty()) {
            customer.setItemSlot(EquipmentSlot.MAINHAND, bought.copyWithCount(1));
            if (seller instanceof CitizenEntity citizen) {
                citizen.swing(InteractionHand.MAIN_HAND);
            }
        }
        customer.swing(InteractionHand.MAIN_HAND);
    }

    /** The customer walks back out to where it was picked up and then carries on with its walk. */
    private static void leave(ServerLevel level, GlobalPos key, Customer customer, CitizenEntity entity) {
        if (customer.exit != null) {
            entity.setVisit(new CitizenVisit(customer.exit).setReach(2.0D).setStayUntil(0L));
        } else {
            entity.setVisit(null);
        }
        cooldown(level, key);
    }

    private static void cooldown(ServerLevel level, GlobalPos key) {
        int interval = interval();
        NEXT.put(key, level.getGameTime() + interval / 2 + level.getRandom().nextInt(Math.max(1, interval)));
    }

    private static int interval() {
        return LCGameplayConfig.BUSINESS.walkInIntervalTicks.get();
    }
}
