package dev.livingcities.job;

import dev.livingcities.registry.LCSounds;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityPedestrians;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.Sidewalks;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.FurnitureSlot;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.OpenWorkScreenPayload;
import dev.livingcities.registry.LCItems;
import dev.livingcities.shop.ShopCounterBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * People who come to a player at work. Desk jobs get a queue of visitors: a passer-by walking along the street (or
 * someone stepping in from out of sight) comes to the counter, says what they want, and the desk task is theirs:
 * the cashier rings up their purchase, the cook cooks their order, the medic treats them. A served visitor thanks
 * the player (sometimes with a tip) and leaves with the goods; one kept waiting too long leaves unhappy.
 * <p>
 * World jobs get visitors too: citizens report incidents to police officers, ask the janitor to clean up a mess,
 * bring building material to the site, buy fresh crops from the farmer and take their parcels from the courier at
 * the door. Visitors are passers-by ({@link CityPedestrians}); nothing here is saved.
 */
public final class JobVisitors {
    private static final int MAX_FAILURES = 3;
    private static final long RETRY_TICKS = 100L;
    private static final long FALLBACK_RETRY_TICKS = 1_200L;
    private static final long WALK_ALLOWANCE = 600L;
    private static final double BORROW_RADIUS = 28.0D;
    private static final long STUCK_TICKS = 200L;
    /** The player may move this far before the spot across the counter is looked for again. */
    private static final double SERVICE_MOVE = 2.5D;
    private static final double TALK_REACH = 6.0D;
    private static final double RECIPIENT_CALL_DISTANCE = 28.0D;
    private static final double RECIPIENT_MIN_DISTANCE = 6.0D;
    private static final int SERVICE_RADIUS = 3;
    private static final long SEATED_TICKS = 600L;

    /** Who comes to which job, with the number of lines of each kind. */
    public enum Kind {
        CUSTOMER("customer", 3, 2, 2, 0),
        GUEST("guest", 3, 2, 2, 0),
        CLIENT("client", 3, 2, 2, 0),
        STUDENT("student", 3, 2, 2, 0),
        PATIENT("patient", 3, 2, 2, 0),
        REPORTER("reporter", 3, 2, 2, 0),
        REQUESTER("requester", 3, 2, 0, 0),
        SUPPLIER("supplier", 3, 2, 0, 0),
        BUYER("buyer", 2, 2, 0, 1),
        RECIPIENT("recipient", 3, 2, 0, 0);

        /** Lines every visitor kind shares: running out of patience and waiting in the queue. */
        static final String SHARED = "any";
        static final int IMPATIENT_LINES = 2;
        static final int QUEUE_LINES = 2;

        final String id;
        final int greet;
        final int thanks;
        final int wrong;
        final int need;

        Kind(String id, int greet, int thanks, int wrong, int need) {
            this.id = id;
            this.greet = greet;
            this.thanks = thanks;
            this.wrong = wrong;
            this.need = need;
        }

        @Nullable
        static Kind of(TaskType type) {
            return switch (type) {
                case REGISTER -> CUSTOMER;
                case COOKING -> GUEST;
                case CASH_COUNT -> CLIENT;
                case LESSON -> STUDENT;
                case DIAGNOSIS -> PATIENT;
                case PATROL -> REPORTER;
                case CLEANING -> REQUESTER;
                case CONSTRUCTION -> SUPPLIER;
                case HARVEST -> BUYER;
                case DELIVERY -> RECIPIENT;
            };
        }

        boolean desk() {
            return ordinal() <= PATIENT.ordinal();
        }

        Component role() {
            return Component.translatable(LCLang.jobVisitorRole(id));
        }

        String line(String moment, int count, RandomSource random) {
            return LCLang.jobVisitorLine(id, moment, random.nextInt(Math.max(1, count)));
        }
    }

    private static final class Visitor {
        final CitizenId id;
        final UUID player;
        final Kind kind;
        final CitizenVisit visit;
        long patienceUntil;
        boolean greeted;
        /** Desk visitors: came in through the entrance; walking progress (to serve one who is stuck). */
        boolean entered;
        @Nullable
        BlockPos lastTarget;
        double best = Double.MAX_VALUE;
        long progressAt;
        /** Buyer: what and how much; supplier: how much material. */
        @Nullable
        Item item;
        int amount;
        /** Recipient: the delivery team and the route stop. */
        @Nullable
        String team;
        int stop = -1;

        Visitor(CitizenId id, UUID player, Kind kind, CitizenVisit visit) {
            this.id = id;
            this.player = player;
            this.kind = kind;
            this.visit = visit;
        }
    }

    /** Where the served visitor stands and which way the queue grows. */
    private record ServiceSpot(BlockPos pos, Direction away) {
    }

    private static final Map<CitizenId, Visitor> VISITORS = new HashMap<>();
    /** Route stops whose recipient was already called, by team key. */
    private static final Map<String, Set<Integer>> CALLED = new HashMap<>();

    private JobVisitors() {
    }

    /** Every translation key of the visitor texts (checked by data generation). */
    public static List<String> textKeys() {
        List<String> keys = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            keys.add(LCLang.jobVisitorRole(kind.id));
            addLines(keys, kind.id, "greet", kind.greet);
            addLines(keys, kind.id, "thanks", kind.thanks);
            addLines(keys, kind.id, "wrong", kind.wrong);
            addLines(keys, kind.id, "need", kind.need);
        }
        addLines(keys, Kind.SHARED, "impatient", Kind.IMPATIENT_LINES);
        addLines(keys, Kind.SHARED, "queue", Kind.QUEUE_LINES);
        return keys;
    }

    private static void addLines(List<String> keys, String kind, String moment, int count) {
        for (int i = 0; i < count; i++) {
            keys.add(LCLang.jobVisitorLine(kind, moment, i));
        }
    }

    // ------------------------------------------------------------------------------------------------ desk jobs

    /**
     * Runs every second for a desk shift: sends visitors, moves the queue, starts the task of the visitor at the
     * desk and sends away those who waited too long. Returns {@code false} when the desk works without visitors
     * (none could be found several times in a row), so the caller creates tasks the old way.
     */
    static boolean tickDesk(ServerPlayer player, ActiveShift shift, long gameTime, boolean inside) {
        Kind kind = Kind.of(shift.definition.task().type());
        if (kind == null || !kind.desk()) {
            return false;
        }
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        prune(server, shift);
        if (shift.dispatchFailures >= MAX_FAILURES && shift.queue.isEmpty()) {
            // Working without visitors; now and then somebody may come after all.
            if (shift.desk != null || !inside || gameTime < shift.nextVisitorAt) {
                return false;
            }
            if (!dispatchDesk(player, shift, kind)) {
                shift.nextVisitorAt = gameTime + FALLBACK_RETRY_TICKS;
                return false;
            }
            shift.dispatchFailures = 0;
            scheduleNext(shift, gameTime, level.getRandom());
        }
        // Positions: visitors walk in through the entrance, then the first stands at the counter, the others behind.
        ServiceSpot spot = inside && level.dimension() == shift.workplace.dimension() ? serviceSpot(level, player, shift) : null;
        for (int i = 0; i < shift.queue.size(); i++) {
            Visitor visitor = VISITORS.get(shift.queue.get(i));
            CitizenEntity entity = visitor == null ? null : CitizenManager.entity(server, visitor.id).orElse(null);
            if (visitor == null || entity == null) {
                continue;
            }
            if (!visitor.entered && hasEntered(shift, entity, spot)) {
                visitor.entered = true;
            }
            if (spot != null && visitor.entered) {
                visitor.visit.setTarget(queueSpot(level, spot, i, player)).setReach(i == 0 ? 1.2D : 1.5D);
            } else if (!visitor.entered) {
                visitor.visit.setTarget(shift.workplace.anchor()).setReach(2.0D);
            }
            trackProgress(visitor, entity, gameTime);
        }
        // Patience.
        for (CitizenId id : List.copyOf(shift.queue)) {
            Visitor visitor = VISITORS.get(id);
            if (visitor == null) {
                continue;
            }
            CitizenEntity entity = CitizenManager.entity(server, id).orElse(null);
            if (entity == null) {
                drop(server, shift, visitor);
                continue;
            }
            boolean first = id.equals(shift.queue.getFirst());
            if (visitor.visit.failed() && !isServed(shift, id) && !(first && closeToPlayer(player, entity, 10.0D))) {
                // Could not get in: the next one comes soon.
                send(server, shift, visitor, entity, null);
                shift.nextVisitorAt = Math.min(shift.nextVisitorAt, gameTime + RETRY_TICKS);
                continue;
            }
            if (gameTime > visitor.patienceUntil) {
                boolean served = isServed(shift, id);
                say(player, entity, Kind.SHARED, "impatient", Kind.IMPATIENT_LINES);
                player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_LEFT, name(player, entity))
                        .withStyle(ChatFormatting.YELLOW), false);
                adjustMood(entity, -3);
                if (served) {
                    shift.desk = null;
                }
                send(server, shift, visitor, entity, null);
            }
        }
        // The first visitor at the counter gets served (also when they cannot get any closer).
        if (shift.desk == null && inside && !shift.queue.isEmpty()) {
            Visitor first = VISITORS.get(shift.queue.getFirst());
            CitizenEntity entity = first == null ? null : CitizenManager.entity(server, first.id).orElse(null);
            if (first != null && entity != null && readyToBeServed(player, first, entity, gameTime)) {
                if (!startDeskTask(player, shift, first, entity)) {
                    send(server, shift, first, entity, null);
                    shift.dispatchFailures = MAX_FAILURES;
                    shift.nextVisitorAt = gameTime + FALLBACK_RETRY_TICKS;
                    return false;
                }
            }
        }
        // Somebody new comes in.
        if (inside && shift.queue.size() < LCGameplayConfig.JOBS.customerQueue.get() && gameTime >= shift.nextVisitorAt
                && !someoneOnTheWay(server, shift)) {
            if (dispatchDesk(player, shift, kind)) {
                shift.dispatchFailures = 0;
                scheduleNext(shift, gameTime, level.getRandom());
            } else {
                shift.nextVisitorAt = gameTime + RETRY_TICKS;
                if (shift.queue.isEmpty() && shift.desk == null) {
                    shift.dispatchFailures++;
                    if (shift.dispatchFailures >= MAX_FAILURES) {
                        shift.nextVisitorAt = gameTime + FALLBACK_RETRY_TICKS;
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static void scheduleNext(ActiveShift shift, long gameTime, RandomSource random) {
        long interval = LCGameplayConfig.JOBS.customerIntervalTicks.get();
        shift.nextVisitorAt = gameTime + Math.round(interval * (0.6D + random.nextDouble() * 0.8D));
    }

    /** Whether the visitor came in through the entrance (or is already close to the counter). */
    private static boolean hasEntered(ActiveShift shift, CitizenEntity entity, @Nullable ServiceSpot spot) {
        BlockPos anchor = shift.workplace.anchor();
        double dx = entity.getX() - (anchor.getX() + 0.5D);
        double dz = entity.getZ() - (anchor.getZ() + 0.5D);
        if (dx * dx + dz * dz <= 2.5D * 2.5D && Math.abs(entity.getY() - anchor.getY()) <= 3.0D) {
            return true;
        }
        return spot != null && entity.position().distanceToSqr(Vec3.atBottomCenterOf(spot.pos)) <= 5.0D * 5.0D;
    }

    private static void trackProgress(Visitor visitor, CitizenEntity entity, long gameTime) {
        BlockPos target = visitor.visit.target();
        if (!target.equals(visitor.lastTarget)) {
            visitor.lastTarget = target;
            visitor.best = Double.MAX_VALUE;
            visitor.progressAt = gameTime;
        }
        double distance = entity.position().distanceTo(Vec3.atBottomCenterOf(target));
        if (distance < visitor.best - 0.5D) {
            visitor.best = distance;
            visitor.progressAt = gameTime;
        }
    }

    private static boolean closeToPlayer(ServerPlayer player, CitizenEntity entity, double distance) {
        return entity.level() == player.level() && entity.distanceToSqr(player) <= distance * distance && player.hasLineOfSight(entity);
    }

    /**
     * At the counter, right next to the player, or stuck for a while within sight of them: a visitor who cannot
     * get any closer (a crowded or oddly built shop) is served where they are.
     */
    private static boolean readyToBeServed(ServerPlayer player, Visitor visitor, CitizenEntity entity, long gameTime) {
        if (visitor.visit.arrived() && visitor.entered) {
            return true;
        }
        if (visitor.entered && closeToPlayer(player, entity, 4.5D)) {
            return true;
        }
        return gameTime - visitor.progressAt >= STUCK_TICKS && closeToPlayer(player, entity, 10.0D);
    }

    /** Someone in the queue is still walking in: wait with the next visitor until they are in place. */
    private static boolean someoneOnTheWay(MinecraftServer server, ActiveShift shift) {
        for (CitizenId id : shift.queue) {
            Visitor visitor = VISITORS.get(id);
            CitizenEntity entity = CitizenManager.entity(server, id).orElse(null);
            if (visitor == null || entity == null || isServed(shift, id)) {
                continue;
            }
            boolean placed = visitor.entered && (visitor.visit.arrived()
                    || entity.position().distanceToSqr(Vec3.atBottomCenterOf(visitor.visit.target())) <= 9.0D);
            if (!placed) {
                return true;
            }
        }
        return false;
    }

    private static boolean isServed(ActiveShift shift, CitizenId id) {
        return shift.desk != null && id.equals(shift.desk.visitor);
    }

    /** Status line of a desk shift with visitors, or {@code null} when the desk works without them. */
    @Nullable
    static Component deskStatus(ServerPlayer player, ActiveShift shift) {
        if (shift.dispatchFailures >= MAX_FAILURES && shift.queue.isEmpty()) {
            return null;
        }
        if (shift.desk != null && shift.desk.visitor != null) {
            CitizenEntity entity = CitizenManager.entity(player.server, shift.desk.visitor).orElse(null);
            Component who = entity == null ? Kind.of(shift.definition.task().type()).role() : name(player, entity);
            return Component.translatable(LCLang.JOB_STATUS_VISITOR_READY, who, Component.keybind(LCLang.KEY_WORK),
                    Math.max(0, shift.queue.size() - 1));
        }
        if (shift.desk != null) {
            return null;
        }
        if (!shift.queue.isEmpty()) {
            CitizenEntity entity = CitizenManager.entity(player.server, shift.queue.getFirst()).orElse(null);
            if (entity != null) {
                return Component.translatable(LCLang.JOB_STATUS_VISITOR_COMING, name(player, entity), shift.units);
            }
        }
        return Component.translatable(LCLang.JOB_STATUS_NO_VISITORS, shift.units);
    }

    /** Extra desk task lines: how long the visitor is still willing to wait. */
    static List<Component> deskLines(MinecraftServer server, DeskTask task) {
        if (task.visitor == null) {
            return List.of();
        }
        Visitor visitor = VISITORS.get(task.visitor);
        long left = visitor == null ? 0L : Math.max(0L, (visitor.patienceUntil - server.overworld().getGameTime()) / 20L);
        return List.of(Component.translatable(LCLang.JOB_VISITOR_PATIENCE, left).withStyle(ChatFormatting.GRAY));
    }

    private static boolean startDeskTask(ServerPlayer player, ActiveShift shift, Visitor visitor, CitizenEntity entity) {
        Employment employment = JobService.data(player.server).of(player.getUUID()).job(shift.job);
        RandomSource random = player.getRandom();
        DeskTask task = JobDesk.create(player, shift, employment == null ? 0 : employment.level, random);
        if (task == null) {
            return false;
        }
        Component name = name(player, entity);
        Component line = Component.translatable(visitor.kind.line("greet", visitor.kind.greet, random));
        DeskTask own = task.forVisitor(visitor.id, List.of(
                Component.translatable(LCLang.JOB_VISITOR_HEADER, visitor.kind.role(), name).withStyle(ChatFormatting.GOLD),
                Component.translatable(LCLang.JOB_VISITOR_QUOTE, line).withStyle(ChatFormatting.ITALIC)));
        if (own.goods.isEmpty()) {
            own.goods = JobDesk.goodsFor(own.type, random);
        }
        shift.desk = own;
        visitor.greeted = true;
        visitor.patienceUntil = player.serverLevel().getGameTime() + LCGameplayConfig.JOBS.customerPatienceTicks.get();
        DialogueService.chat(player, name, line);
        if (own.type == TaskType.LESSON) {
            LCSounds.PAPER_TURN.play(player.serverLevel(), entity.blockPosition(), 0.46F);
        } else if (own.type == TaskType.DIAGNOSIS) {
            LCSounds.CHART_OPEN.play(player.serverLevel(), entity.blockPosition(), 0.44F);
        } else {
            player.serverLevel().playSound(null, entity.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6F, 1.6F);
        }
        player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_ARRIVED, name, Component.keybind(LCLang.KEY_WORK))
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    /** Sends a new visitor to the desk: a passer-by from the street, or someone who comes from out of sight. */
    private static boolean dispatchDesk(ServerPlayer player, ActiveShift shift, Kind kind) {
        MinecraftServer server = player.server;
        ServerLevel level = server.getLevel(shift.workplace.dimension());
        if (level == null) {
            return false;
        }
        boolean child = kind == Kind.STUDENT;
        CitizenEntity entity = borrow(server, level, Vec3.atCenterOf(shift.workplace.anchor()), BORROW_RADIUS, child, shift);
        if (entity == null) {
            BlockPos spot = hiddenSpot(server, level, shift.workplace.anchor(), shift.workplace.city().orElse(null));
            if (spot == null) {
                return false;
            }
            entity = CityPedestrians.spawn(server, level, spot, child ? AgeGroup.CHILD : AgeGroup.ADULT);
        }
        if (entity == null || entity.citizenId() == null) {
            return false;
        }
        CitizenVisit visit = new CitizenVisit(shift.workplace.anchor()).setLookAt(player.getUUID());
        entity.setVisit(visit);
        Visitor visitor = new Visitor(entity.citizenId(), player.getUUID(), kind, visit);
        visitor.patienceUntil = level.getGameTime() + WALK_ALLOWANCE + 2L * LCGameplayConfig.JOBS.customerPatienceTicks.get();
        VISITORS.put(visitor.id, visitor);
        shift.queue.add(visitor.id);
        return true;
    }

    /** The nearest free passer-by of the right age, not already someone's visitor. */
    @Nullable
    private static CitizenEntity borrow(MinecraftServer server, ServerLevel level, Vec3 center, double radius, boolean child,
                                        @Nullable ActiveShift shift) {
        for (CitizenEntity entity : CityPedestrians.idleNear(server, level, center, radius)) {
            CitizenId id = entity.citizenId();
            if (id == null || VISITORS.containsKey(id) || (entity.ageGroup() == AgeGroup.CHILD) != child) {
                continue;
            }
            if (shift != null && !shift.workplace.area().isInside(entity.blockPosition())
                    && entity.position().distanceToSqr(center) < 16.0D * 16.0D && level.getRandom().nextBoolean()) {
                // Someone walking right past the door sometimes just keeps walking.
                continue;
            }
            return entity;
        }
        return null;
    }

    /**
     * A spot near {@code around} (on a sidewalk in a city) that no player can see, 10–28 blocks away, or
     * {@code null}.
     */
    @Nullable
    private static BlockPos hiddenSpot(MinecraftServer server, ServerLevel level, BlockPos around,
                                       @Nullable net.minecraft.resources.ResourceLocation cityId) {
        RandomSource random = level.getRandom();
        CityRecord city = cityId == null ? null : CityRegistry.get(server, cityId);
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 10.0D + random.nextDouble() * 18.0D;
            int x = (int) Math.floor(around.getX() + 0.5D + Math.cos(angle) * distance);
            int z = (int) Math.floor(around.getZ() + 0.5D + Math.sin(angle) * distance);
            BlockPos spot;
            if (city != null && city.contains(x, z)) {
                int[] point = Sidewalks.randomPointNear(city, x, z, random);
                spot = city.contains(point[0], point[1]) ? Sidewalks.stand(level, city, point[0], point[1]) : null;
            } else {
                spot = CitizenPlaces.groundNear(level, x, z, around.getY());
            }
            if (spot == null || !level.isPositionEntityTicking(spot) || Math.abs(spot.getY() - around.getY()) > 12) {
                continue;
            }
            if (!CitizenPlaces.isNoticeable(level, Vec3.atBottomCenterOf(spot).add(0.0D, 1.6D, 0.0D), 12.0D, 56.0D)) {
                return spot;
            }
        }
        return null;
    }

    /**
     * The spot across the counter from the player, kept while the player stays near the same place: the customer
     * side of the nearest shop counter or lectern (or the far side of counter/desk furniture) within 3 blocks,
     * otherwise two blocks from the player towards the entrance.
     */
    @Nullable
    private static ServiceSpot serviceSpot(ServerLevel level, ServerPlayer player, ActiveShift shift) {
        if (shift.servicePos != null && shift.serviceFrom != null && shift.serviceAway != null
                && shift.serviceFrom.distToCenterSqr(player.position()) <= SERVICE_MOVE * SERVICE_MOVE
                && CitizenPlaces.isStandable(level, shift.servicePos)) {
            return new ServiceSpot(shift.servicePos, shift.serviceAway);
        }
        ServiceSpot spot = findServiceSpot(level, player, shift.workplace.anchor());
        shift.servicePos = spot == null ? null : spot.pos;
        shift.serviceAway = spot == null ? null : spot.away;
        shift.serviceFrom = player.blockPosition();
        return spot;
    }

    @Nullable
    private static ServiceSpot findServiceSpot(ServerLevel level, ServerPlayer player, BlockPos entrance) {
        BlockPos feet = player.blockPosition();
        List<BlockPos> counters = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -SERVICE_RADIUS; dx <= SERVICE_RADIUS; dx++) {
                for (int dz = -SERVICE_RADIUS; dz <= SERVICE_RADIUS; dz++) {
                    cursor.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.getBlock() instanceof ShopCounterBlock || state.is(Blocks.LECTERN)) {
                        counters.add(cursor.immutable());
                    }
                }
            }
        }
        cityCounters(level, player, counters);
        counters.sort(java.util.Comparator.comparingDouble(pos -> pos.distToCenterSqr(player.position())));
        for (BlockPos counter : counters) {
            BlockState state = level.getBlockState(counter);
            Direction away = awayFrom(player, counter);
            if (state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) {
                // The customer side of a counter is its front, unless the player stands there.
                Direction front = state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                if (counter.relative(front).distToCenterSqr(player.position()) > counter.distToCenterSqr(player.position())) {
                    away = front;
                }
            }
            BlockPos stand = standNear(level, counter.relative(away));
            if (stand != null) {
                return new ServiceSpot(stand, away);
            }
        }
        // No counter: stand between the player and the entrance.
        Direction towards = awayFrom(player, entrance);
        for (int distance : new int[]{2, 3, 1}) {
            BlockPos stand = standNear(level, feet.relative(towards, distance));
            if (stand != null) {
                return new ServiceSpot(stand, towards);
            }
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos stand = standNear(level, feet.relative(direction, 2));
            if (stand != null) {
                return new ServiceSpot(stand, direction);
            }
        }
        return null;
    }

    /** The position itself, or one block lower or higher, if a citizen can stand there. */
    @Nullable
    private static BlockPos standNear(ServerLevel level, BlockPos pos) {
        for (int dy : new int[]{0, -1, 1}) {
            BlockPos stand = pos.above(dy);
            if (CitizenPlaces.isStandable(level, stand)) {
                return stand;
            }
        }
        return null;
    }

    /** Counter and desk furniture slots of the city building the player stands in, near the player. */
    private static void cityCounters(ServerLevel level, ServerPlayer player, List<BlockPos> out) {
        CityRecord city = CityRegistry.cityAt(level, player.blockPosition()).orElse(null);
        if (city == null) {
            return;
        }
        double max = (SERVICE_RADIUS + 0.5D) * (SERVICE_RADIUS + 0.5D);
        for (PlotRecord plot : city.plots()) {
            if (!plot.bounds().inflatedBy(1).isInside(player.blockPosition())) {
                continue;
            }
            for (FurnitureSlot slot : plot.furniture()) {
                if ((slot.kind() == FurnitureKind.COUNTER || slot.kind() == FurnitureKind.DESK
                        || slot.kind() == FurnitureKind.KITCHEN_COUNTER)
                        && slot.pos().distToCenterSqr(player.position()) <= max + 4.0D
                        && !level.getBlockState(slot.pos()).getCollisionShape(level, slot.pos()).isEmpty()) {
                    out.add(slot.pos());
                }
            }
        }
    }

    private static Direction awayFrom(ServerPlayer player, BlockPos counter) {
        double dx = counter.getX() + 0.5D - player.getX();
        double dz = counter.getZ() + 0.5D - player.getZ();
        if (Math.abs(dx) < 0.01D && Math.abs(dz) < 0.01D) {
            return player.getDirection();
        }
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /**
     * Where the {@code index}-th visitor of the queue waits: in a line away from the counter, turning aside at
     * walls, never on the player's own spot.
     */
    private static BlockPos queueSpot(ServerLevel level, ServiceSpot spot, int index, ServerPlayer player) {
        BlockPos pos = spot.pos;
        Set<BlockPos> used = new HashSet<>();
        used.add(pos);
        used.add(player.blockPosition());
        for (int i = 0; i < index; i++) {
            BlockPos next = null;
            for (Direction direction : new Direction[]{spot.away, spot.away.getClockWise(), spot.away.getCounterClockWise()}) {
                BlockPos stand = standNear(level, pos.relative(direction));
                if (stand != null && !used.contains(stand)) {
                    next = stand;
                    break;
                }
            }
            if (next == null) {
                break;
            }
            used.add(next);
            pos = next;
        }
        return pos;
    }

    /** Called when a desk task is answered: the visitor reacts and leaves (a guest sits down to eat first). */
    static void onDeskDone(ServerPlayer player, ActiveShift shift, DeskTask task, boolean success) {
        if (task.visitor == null) {
            return;
        }
        MinecraftServer server = player.server;
        Visitor visitor = VISITORS.get(task.visitor);
        CitizenEntity entity = CitizenManager.entity(server, task.visitor).orElse(null);
        if (visitor == null || entity == null) {
            if (visitor != null) {
                drop(server, shift, visitor);
            }
            return;
        }
        RandomSource random = player.getRandom();
        Kind kind = visitor.kind;
        if (success) {
            say(player, entity, kind.id, "thanks", kind.thanks);
            adjustMood(entity, 3);
            if (random.nextDouble() < LCGameplayConfig.JOBS.customerTipChance.get()) {
                long tip = JobService.scaled(player, shift, Math.max(10L, shift.definition.task().pay() * (2L + random.nextInt(4)) / 10L));
                if (tip > 0) {
                    shift.earned += tip;
                    player.sendSystemMessage(Component.translatable(LCLang.JOB_VISITOR_TIP, Money.text(tip, player), name(player, entity))
                            .withStyle(ChatFormatting.GREEN));
                    player.serverLevel().playSound(null, entity.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 0.6F, 1.8F);
                }
            }
            if (!task.goods.isEmpty()) {
                entity.setItemSlot(EquipmentSlot.MAINHAND, task.goods.copyWithCount(1));
            }
            if (kind == Kind.GUEST) {
                BlockPos seat = CitizenPlaces.findSeat(player.serverLevel(), entity.blockPosition(), 12, 6, random);
                if (seat != null) {
                    removeFromQueue(shift, visitor.id);
                    VISITORS.remove(visitor.id);
                    entity.setVisit(new CitizenVisit(seat).setSit(true)
                            .setStayUntil(player.serverLevel().getGameTime() + SEATED_TICKS));
                    return;
                }
            }
        } else {
            if (kind.wrong > 0) {
                say(player, entity, kind.id, "wrong", kind.wrong);
            }
            adjustMood(entity, -3);
        }
        send(server, shift, visitor, entity, null);
    }

    /** Whether the player may answer the task here: at the workplace, or next to the visitor it belongs to. */
    static boolean canAnswer(ServerPlayer player, ActiveShift shift) {
        if (shift.workplace.contains(player)) {
            return true;
        }
        DeskTask task = shift.desk;
        if (task == null || task.visitor == null) {
            return false;
        }
        CitizenEntity entity = CitizenManager.entity(player.server, task.visitor).orElse(null);
        return entity != null && entity.level() == player.level() && entity.distanceToSqr(player) <= 12.0D * 12.0D;
    }

    // ------------------------------------------------------------------------------------------------ world jobs

    /**
     * Runs every second for a world shift: sends a citizen who needs something to the player now and then, keeps
     * them walking up to the player and adds a hint to the status line.
     */
    static void tickWorld(ServerPlayer player, ActiveShift shift, long gameTime) {
        Kind kind = Kind.of(shift.definition.task().type());
        if (kind == null || kind.desk() || kind == Kind.RECIPIENT) {
            return;
        }
        MinecraftServer server = player.server;
        Visitor visitor = worldVisitor(player.getUUID());
        if (visitor != null) {
            CitizenEntity entity = CitizenManager.entity(server, visitor.id).orElse(null);
            if (entity == null || entity.level() != player.level()) {
                if (entity != null) {
                    entity.setVisit(null);
                }
                expire(player, shift, visitor);
                VISITORS.remove(visitor.id);
                return;
            }
            BlockPos at = player.blockPosition();
            if (visitor.visit.target().distSqr(at) > 9.0D) {
                visitor.visit.setTarget(at);
            }
            if (visitor.visit.arrived() && !visitor.greeted) {
                visitor.greeted = true;
                greetWorld(player, visitor, entity);
            }
            if (gameTime > visitor.patienceUntil) {
                if (visitor.greeted) {
                    say(player, entity, Kind.SHARED, "impatient", Kind.IMPATIENT_LINES);
                }
                expire(player, shift, visitor);
                send(server, shift, visitor, entity, null);
                return;
            }
            if (visitor.greeted) {
                shift.status = Component.translatable(LCLang.JOB_STATUS_VISITOR_TALK, shift.status, name(player, entity));
            }
            return;
        }
        if (!shift.atWork || player.isSleeping()) {
            return;
        }
        if (shift.nextVisitorAt == 0L) {
            shift.nextVisitorAt = gameTime + LCGameplayConfig.JOBS.visitorIntervalTicks.get() / 2;
            return;
        }
        if (gameTime < shift.nextVisitorAt || kind == Kind.SUPPLIER) {
            return;
        }
        long interval = LCGameplayConfig.JOBS.visitorIntervalTicks.get();
        shift.nextVisitorAt = gameTime + Math.round(interval * (0.7D + player.getRandom().nextDouble() * 0.6D));
        callWorld(player, shift, kind, 0);
    }

    /** Sends a world visitor of the kind to the player; returns whether someone is coming. */
    private static boolean callWorld(ServerPlayer player, ActiveShift shift, Kind kind, int amount) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        RandomSource random = level.getRandom();
        Item item = null;
        switch (kind) {
            case REPORTER -> {
                if (shift.definition.task().entries().size() < 2) {
                    return false;
                }
            }
            case REQUESTER -> {
                if (JobTeams.teamOf(shift) == null || !shift.workplace.containsWithin(level.dimension(), player.blockPosition(), 0)) {
                    return false;
                }
            }
            case BUYER -> {
                if (shift.harvested.isEmpty()) {
                    return false;
                }
                List<Item> crops = new ArrayList<>(shift.harvested);
                item = crops.get(random.nextInt(crops.size()));
                amount = 2 + random.nextInt(4);
            }
            default -> {
            }
        }
        CitizenEntity entity = borrow(server, level, player.position(), 32.0D, false, null);
        if (entity == null) {
            BlockPos spot = hiddenSpot(server, level, player.blockPosition(),
                    CityRegistry.cityAt(level, player.blockPosition()).map(CityRecord::id).orElse(null));
            entity = spot == null ? null : CityPedestrians.spawn(server, level, spot, AgeGroup.ADULT);
        }
        if (entity == null || entity.citizenId() == null) {
            return false;
        }
        CitizenVisit visit = new CitizenVisit(player.blockPosition()).setReach(2.2D).setLookAt(player.getUUID());
        entity.setVisit(visit);
        if (kind == Kind.SUPPLIER) {
            Item material = shift.definition.task().material().orElse(null);
            if (material != null) {
                entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(material));
            }
        }
        Visitor visitor = new Visitor(entity.citizenId(), player.getUUID(), kind, visit);
        visitor.item = item;
        visitor.amount = amount;
        visitor.patienceUntil = level.getGameTime() + WALK_ALLOWANCE + 2L * LCGameplayConfig.JOBS.customerPatienceTicks.get();
        VISITORS.put(visitor.id, visitor);
        return true;
    }

    private static void greetWorld(ServerPlayer player, Visitor visitor, CitizenEntity entity) {
        Component name = name(player, entity);
        RandomSource random = player.getRandom();
        Component line = visitor.kind == Kind.BUYER && visitor.item != null
                ? Component.translatable(visitor.kind.line("greet", visitor.kind.greet, random), visitor.amount,
                new ItemStack(visitor.item).getHoverName())
                : Component.translatable(visitor.kind.line("greet", visitor.kind.greet, random));
        DialogueService.chat(player, name, line);
        player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_WANTS_TALK, name).withStyle(ChatFormatting.AQUA), true);
        player.serverLevel().playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.5F, 1.3F);
    }

    /** What happens when a world visitor gives up: a supplier leaves the material anyway. */
    private static void expire(ServerPlayer player, ActiveShift shift, Visitor visitor) {
        if (visitor.kind == Kind.SUPPLIER && visitor.amount > 0) {
            Item material = shift.definition.task().material().orElse(null);
            if (material != null) {
                JobTeams.giveMaterial(player, shift, visitor.amount);
                player.sendSystemMessage(Component.translatable(LCLang.JOB_VISITOR_SUPPLY_LEFT, visitor.amount,
                        new ItemStack(material).getHoverName()));
            }
            visitor.amount = 0;
        }
    }

    @Nullable
    private static Visitor worldVisitor(UUID player) {
        for (Visitor visitor : VISITORS.values()) {
            if (visitor.player.equals(player) && !visitor.kind.desk() && visitor.kind != Kind.RECIPIENT) {
                return visitor;
            }
        }
        return null;
    }

    /**
     * Construction: a supplier brings the material for the next stage. Returns {@code false} if nobody could be
     * sent (the caller hands the material out directly).
     */
    static boolean requestSupply(ServerPlayer player, ActiveShift shift, int needed) {
        Item material = shift.definition.task().material().orElse(null);
        if (material == null) {
            return false;
        }
        int have = player.getInventory().countItem(material);
        if (have >= needed) {
            return true;
        }
        int give = Math.min(64, needed - have);
        Visitor existing = worldVisitor(player.getUUID());
        if (existing != null) {
            if (existing.kind != Kind.SUPPLIER) {
                return false;
            }
            existing.amount = Math.min(64, existing.amount + give);
            return true;
        }
        return callWorld(player, shift, Kind.SUPPLIER, give);
    }

    // ------------------------------------------------------------------------------------------------ couriers

    /** Whether a recipient waits at the route stop (then the parcel must be handed over by right-clicking). */
    static boolean hasRecipient(MinecraftServer server, JobTeams.Team team, int stop) {
        for (Visitor visitor : VISITORS.values()) {
            if (visitor.kind == Kind.RECIPIENT && team.key.equals(visitor.team) && visitor.stop == stop) {
                if (CitizenManager.entity(server, visitor.id).isPresent()) {
                    return true;
                }
                VISITORS.remove(visitor.id);
                return false;
            }
        }
        return false;
    }

    /**
     * Called for a courier near a route stop: calls the recipient to the door once (when nobody sees them appear)
     * and greets the courier when they come close.
     */
    static void nearStop(ServerPlayer player, JobTeams.Team team, int stop, BlockPos pos, double distance) {
        MinecraftServer server = player.server;
        for (Visitor visitor : VISITORS.values()) {
            if (visitor.kind == Kind.RECIPIENT && team.key.equals(visitor.team) && visitor.stop == stop) {
                if (!visitor.greeted && distance <= TALK_REACH) {
                    CitizenEntity entity = CitizenManager.entity(server, visitor.id).orElse(null);
                    if (entity != null) {
                        visitor.greeted = true;
                        visitor.visit.setLookAt(player.getUUID());
                        say(player, entity, visitor.kind.id, "greet", visitor.kind.greet);
                        player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_WANTS_TALK, name(player, entity))
                                .withStyle(ChatFormatting.AQUA), true);
                    }
                }
                return;
            }
        }
        Set<Integer> called = CALLED.computeIfAbsent(team.key, k -> new HashSet<>());
        if (called.contains(stop) || distance > RECIPIENT_CALL_DISTANCE || distance < RECIPIENT_MIN_DISTANCE) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos door = CitizenPlaces.groundNear(level, pos.getX(), pos.getZ(), pos.getY());
        if (door == null) {
            called.add(stop);
            return;
        }
        BlockPos spawnAt = null;
        Vec3 eye = Vec3.atBottomCenterOf(door).add(0.0D, 1.6D, 0.0D);
        if (!CitizenPlaces.isNoticeable(level, eye, 4.0D, 40.0D)) {
            spawnAt = door;
        } else {
            RandomSource random = level.getRandom();
            for (int attempt = 0; attempt < 8 && spawnAt == null; attempt++) {
                int x = door.getX() + random.nextInt(9) - 4;
                int z = door.getZ() + random.nextInt(9) - 4;
                BlockPos candidate = CitizenPlaces.groundNear(level, x, z, door.getY());
                if (candidate != null && Math.abs(candidate.getY() - door.getY()) <= 3
                        && !CitizenPlaces.isNoticeable(level, Vec3.atBottomCenterOf(candidate).add(0.0D, 1.6D, 0.0D), 4.0D, 40.0D)) {
                    spawnAt = candidate;
                }
            }
        }
        if (spawnAt == null) {
            return;
        }
        CitizenEntity entity = CityPedestrians.spawn(server, level, spawnAt, null);
        called.add(stop);
        if (entity == null || entity.citizenId() == null) {
            return;
        }
        entity.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        CitizenVisit visit = new CitizenVisit(door).setReach(1.0D).setLookAt(player.getUUID());
        entity.setVisit(visit);
        Visitor visitor = new Visitor(entity.citizenId(), player.getUUID(), Kind.RECIPIENT, visit);
        visitor.team = team.key;
        visitor.stop = stop;
        visitor.patienceUntil = Long.MAX_VALUE;
        VISITORS.put(visitor.id, visitor);
    }

    /** The delivery team's route ended or was cancelled: recipients still waiting go about their business. */
    static void releaseTeam(MinecraftServer server, String teamKey) {
        CALLED.remove(teamKey);
        for (Visitor visitor : List.copyOf(VISITORS.values())) {
            if (teamKey.equals(visitor.team)) {
                VISITORS.remove(visitor.id);
                CitizenManager.entity(server, visitor.id).ifPresent(entity -> entity.setVisit(null));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ interaction

    /**
     * A player right-clicked a citizen. Returns {@code true} if the citizen is the player's visitor and the click
     * was handled (otherwise the normal conversation opens).
     */
    public static boolean onInteract(ServerPlayer player, CitizenEntity entity) {
        CitizenId id = entity.citizenId();
        Visitor visitor = id == null ? null : VISITORS.get(id);
        if (visitor == null) {
            return false;
        }
        ActiveShift shift = JobService.shift(player.getUUID());
        if (visitor.kind == Kind.RECIPIENT) {
            return deliver(player, shift, visitor, entity);
        }
        if (shift == null || !visitor.player.equals(player.getUUID())) {
            return false;
        }
        MinecraftServer server = player.server;
        RandomSource random = player.getRandom();
        if (visitor.kind.desk()) {
            if (isServed(shift, id)) {
                openScreen(player);
            } else if (shift.desk == null && !shift.queue.isEmpty() && id.equals(shift.queue.getFirst())
                    && shift.workplace.contains(player) && entity.distanceToSqr(player) <= 8.0D * 8.0D) {
                // Called over to the counter: served right away.
                visitor.entered = true;
                if (startDeskTask(player, shift, visitor, entity)) {
                    openScreen(player);
                } else {
                    send(server, shift, visitor, entity, null);
                }
            } else {
                say(player, entity, Kind.SHARED, "queue", Kind.QUEUE_LINES);
            }
            return true;
        }
        if (!visitor.greeted) {
            visitor.greeted = true;
            greetWorld(player, visitor, entity);
        }
        switch (visitor.kind) {
            case REPORTER -> {
                if (shift.desk != null) {
                    if (isServed(shift, id)) {
                        openScreen(player);
                    } else {
                        JobService.feedback(player, Component.translatable(LCLang.JOB_VISITOR_BUSY), false);
                    }
                    return true;
                }
                Employment employment = JobService.data(server).of(player.getUUID()).job(shift.job);
                DeskTask task = JobDesk.create(player, shift, employment == null ? 0 : employment.level, random);
                if (task == null) {
                    send(server, shift, visitor, entity, null);
                    return false;
                }
                Component name = name(player, entity);
                shift.desk = task.forVisitor(id, List.of(
                        Component.translatable(LCLang.JOB_VISITOR_HEADER, visitor.kind.role(), name).withStyle(ChatFormatting.GOLD)));
                visitor.patienceUntil = player.serverLevel().getGameTime() + LCGameplayConfig.JOBS.customerPatienceTicks.get();
                visitor.visit.setTarget(entity.blockPosition());
                LCSounds.DISPATCH_IN.play(player.serverLevel(), player.blockPosition(), 0.38F);
                openScreen(player);
            }
            case REQUESTER -> {
                JobTeams.Team team = JobTeams.teamOf(shift);
                int placed = team == null ? 0 : JobTeams.addLitter(player.serverLevel(), team, entity.blockPosition(), 1 + random.nextInt(3));
                say(player, entity, visitor.kind.id, "thanks", visitor.kind.thanks);
                if (placed > 0) {
                    player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_MESS, placed).withStyle(ChatFormatting.AQUA), false);
                }
                adjustMood(entity, 1);
                send(server, shift, visitor, entity, null);
            }
            case SUPPLIER -> {
                Item material = shift.definition.task().material().orElse(null);
                if (material != null && visitor.amount > 0) {
                    JobTeams.giveMaterial(player, shift, visitor.amount);
                    player.displayClientMessage(Component.translatable(LCLang.JOB_MATERIAL_GIVEN, visitor.amount,
                            new ItemStack(material).getHoverName()), false);
                    visitor.amount = 0;
                }
                entity.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                say(player, entity, visitor.kind.id, "thanks", visitor.kind.thanks);
                send(server, shift, visitor, entity, null);
            }
            case BUYER -> sell(player, shift, visitor, entity);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void sell(ServerPlayer player, ActiveShift shift, Visitor visitor, CitizenEntity entity) {
        Item item = visitor.item;
        if (item == null) {
            send(player.server, shift, visitor, entity, null);
            return;
        }
        Component itemName = new ItemStack(item).getHoverName();
        var inventory = player.getInventory();
        if (inventory.countItem(item) < visitor.amount) {
            DialogueService.chat(player, name(player, entity), Component.translatable(
                    visitor.kind.line("need", visitor.kind.need, player.getRandom()), visitor.amount, itemName));
            JobService.feedback(player, Component.translatable(LCLang.JOB_VISITOR_NOT_ENOUGH, visitor.amount, itemName), false);
            return;
        }
        int remaining = visitor.amount;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        inventory.setChanged();
        long price = JobService.scaled(player, shift, Math.max(10L, shift.definition.task().pay() * 3L) * visitor.amount);
        shift.earned += price;
        shift.xp += shift.definition.task().xp() * visitor.amount;
        JobService.markDirty(player.getUUID());
        player.sendSystemMessage(Component.translatable(LCLang.JOB_VISITOR_SOLD, visitor.amount, itemName, Money.text(price, player))
                .withStyle(ChatFormatting.GREEN));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
        say(player, entity, visitor.kind.id, "thanks", visitor.kind.thanks);
        adjustMood(entity, 3);
        send(player.server, shift, visitor, entity, null);
    }

    private static boolean deliver(ServerPlayer player, @Nullable ActiveShift shift, Visitor visitor, CitizenEntity entity) {
        JobTeams.Team team = shift == null ? null : JobTeams.teamOf(shift);
        if (shift == null || team == null || !team.key.equals(visitor.team)) {
            return false;
        }
        if (!JobTeams.deliverTo(player, shift, team, visitor.stop)) {
            VISITORS.remove(visitor.id);
            entity.setVisit(null);
            return false;
        }
        VISITORS.remove(visitor.id);
        entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(LCItems.QUEST_PARCEL.get()));
        say(player, entity, visitor.kind.id, "thanks", visitor.kind.thanks);
        player.displayClientMessage(Component.translatable(LCLang.JOB_VISITOR_DELIVERED, name(player, entity))
                .withStyle(ChatFormatting.GREEN), false);
        adjustMood(entity, 3);
        // Stays at the door a moment, then goes on.
        entity.setVisit(new CitizenVisit(entity.blockPosition()).setLookAt(player.getUUID())
                .setStayUntil(player.serverLevel().getGameTime() + 60L));
        return true;
    }

    private static void openScreen(ServerPlayer player) {
        JobService.sync(player);
        LCNetwork.sendToPlayer(player, new OpenWorkScreenPayload(true));
    }

    // ------------------------------------------------------------------------------------------------ leaving

    /** The visitor stops being one and walks out (to {@code exit}, or the workplace entrance for desk visitors). */
    private static void send(MinecraftServer server, ActiveShift shift, Visitor visitor, CitizenEntity entity, @Nullable BlockPos exit) {
        drop(server, shift, visitor);
        BlockPos target = exit != null ? exit : visitor.kind.desk() ? shift.workplace.anchor() : null;
        if (target != null && entity.level().dimension() == shift.workplace.dimension()) {
            entity.setVisit(new CitizenVisit(target).setReach(2.0D).setStayUntil(0L));
        } else {
            entity.setVisit(null);
        }
    }

    private static void drop(MinecraftServer server, ActiveShift shift, Visitor visitor) {
        VISITORS.remove(visitor.id);
        removeFromQueue(shift, visitor.id);
        if (isServed(shift, visitor.id)) {
            shift.desk = null;
        }
    }

    private static void removeFromQueue(ActiveShift shift, CitizenId id) {
        shift.queue.remove(id);
    }

    /** Removes queue entries whose visitor vanished (or was never registered) and a desk task left without them. */
    private static void prune(MinecraftServer server, ActiveShift shift) {
        shift.queue.removeIf(id -> !VISITORS.containsKey(id) || CitizenManager.entity(server, id).isEmpty());
        if (shift.desk != null && shift.desk.visitor != null && !shift.queue.contains(shift.desk.visitor)
                && shift.definition.task().type().desk()) {
            VISITORS.remove(shift.desk.visitor);
            shift.desk = null;
        }
        if (shift.desk != null && shift.desk.visitor != null && !shift.definition.task().type().desk()
                && (!VISITORS.containsKey(shift.desk.visitor) || CitizenManager.entity(server, shift.desk.visitor).isEmpty())) {
            VISITORS.remove(shift.desk.visitor);
            shift.desk = null;
        }
    }

    /** The shift ended: everyone who came for the player goes about their business. */
    static void onShiftEnd(MinecraftServer server, UUID player, ActiveShift shift) {
        for (Visitor visitor : List.copyOf(VISITORS.values())) {
            if (visitor.player.equals(player) && visitor.kind != Kind.RECIPIENT) {
                VISITORS.remove(visitor.id);
                CitizenEntity entity = CitizenManager.entity(server, visitor.id).orElse(null);
                if (entity != null) {
                    if (visitor.kind.desk() && entity.level().dimension() == shift.workplace.dimension()) {
                        entity.setVisit(new CitizenVisit(shift.workplace.anchor()).setReach(2.0D).setStayUntil(0L));
                    } else {
                        entity.setVisit(null);
                    }
                }
            }
        }
        shift.queue.clear();
    }

    /** Debug: the next visitor is sent right away. */
    public static boolean callNow(ServerPlayer player) {
        ActiveShift shift = JobService.shift(player.getUUID());
        if (shift == null) {
            JobService.feedback(player, Component.translatable(LCLang.JOB_NOT_ON_SHIFT), false);
            return false;
        }
        Kind kind = Kind.of(shift.definition.task().type());
        if (kind == null) {
            return false;
        }
        long now = player.serverLevel().getGameTime();
        shift.dispatchFailures = 0;
        if (kind.desk()) {
            shift.nextVisitorAt = now;
            return dispatchDesk(player, shift, kind);
        }
        if (kind == Kind.RECIPIENT || worldVisitor(player.getUUID()) != null) {
            return false;
        }
        if (kind == Kind.SUPPLIER) {
            return callWorld(player, shift, kind, Math.max(1, Math.min(64, shift.definition.task().size())));
        }
        if (kind == Kind.BUYER && shift.harvested.isEmpty()) {
            shift.harvested.add(net.minecraft.world.item.Items.WHEAT);
        }
        shift.nextVisitorAt = now + LCGameplayConfig.JOBS.visitorIntervalTicks.get();
        return callWorld(player, shift, kind, 0);
    }

    static void clear() {
        VISITORS.clear();
        CALLED.clear();
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Component name(ServerPlayer player, CitizenEntity entity) {
        CitizenRecord record = entity.record();
        return record == null ? entity.getName() : DialogueService.nameOf(entity, record, player);
    }

    private static void say(ServerPlayer player, CitizenEntity entity, String kind, String moment, int count) {
        if (count <= 0) {
            return;
        }
        DialogueService.chat(player, name(player, entity),
                Component.translatable(LCLang.jobVisitorLine(kind, moment, player.getRandom().nextInt(count))));
        entity.getLookControl().setLookAt(player, 30.0F, 30.0F);
    }

    private static void adjustMood(CitizenEntity entity, int delta) {
        CitizenRecord record = entity.record();
        if (record != null) {
            record.adjustMood(delta);
        }
    }
}
