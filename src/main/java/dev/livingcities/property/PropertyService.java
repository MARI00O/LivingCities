package dev.livingcities.property;

import dev.livingcities.city.PlotType;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.District;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.city.JobRole;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.job.JobService;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.PropertyActionPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.PropertyOfferPayload;
import dev.livingcities.network.s2c.RealEstatePayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCItems;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Real estate (Stage 7): buying, renting and selling city property, daily rent with offline catch-up and eviction,
 * keys and roommates, sales between players, mailboxes and the ownership map.
 * <p>
 * All state lives in {@link PropertySavedData}; static facts and prices come from {@link PropertyCatalog}. Every
 * method runs on the server thread. Protection of property is in {@link PropertyProtection}.
 */
public final class PropertyService {
    /** Blocks from the agency (board or agent) within which buying, renting and selling to the city works. */
    public static final double AGENCY_REACH = 8.0D;
    /** Most listings sent to the client at once (the filter narrows them down). */
    public static final int MAX_LISTINGS = 150;
    private static final int DAY_CHECK_INTERVAL = 100;
    private static final long MAX_DAYS_PER_UPDATE = 3_650L;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    /** Properties whose automatic mailbox could not be placed (no free spot); not retried until restart. */
    private static final Set<PropertyId> MAILBOX_TRIED = new HashSet<>();

    private PropertyService() {
    }

    /**
     * An open Real Estate screen.
     *
     * @param origin the agency board or agent, or {@code null} when opened with a key (management only)
     * @param city   the city whose market is shown
     */
    private record Session(@Nullable GlobalPos origin, @Nullable ResourceLocation city, Filter filter, boolean remote) {
        /** Deals are allowed: at the agency, or from the phone app when the config allows it. */
        boolean canDeal() {
            return origin != null || remote && LCGameplayConfig.PHONE.remoteRealEstate.get();
        }
    }

    /**
     * Listing filter.
     *
     * @param kind     {@link PropertyKind} ordinal or -1
     * @param district {@link District} ordinal or -1
     * @param sort     0 cheapest, 1 most expensive, 2 nearest, 3 largest first
     * @param maxPrice highest price in whole dollars (0 = any)
     */
    public record Filter(int kind, int district, int sort, int maxPrice) {
        public static final Filter DEFAULT = new Filter(-1, -1, 0, 0);

        /** Packs into one int: kind (4 bits) | district (4 bits) | sort (4 bits) | price step (8 bits). */
        public int pack() {
            return (kind + 1) | ((district + 1) << 4) | (sort << 8) | (priceStep(maxPrice) << 12);
        }

        public static Filter unpack(int packed) {
            int kind = (packed & 0xF) - 1;
            int district = ((packed >> 4) & 0xF) - 1;
            int sort = (packed >> 8) & 0xF;
            int step = (packed >> 12) & 0xFF;
            kind = kind >= PropertyKind.values().length ? -1 : kind;
            district = district >= District.values().length ? -1 : district;
            return new Filter(kind, district, Math.min(sort, 3), PRICE_STEPS[Math.min(step, PRICE_STEPS.length - 1)]);
        }

        /** Price limits offered by the screen, in whole dollars (0 = any). */
        public static final int[] PRICE_STEPS = {0, 5_000, 10_000, 20_000, 35_000, 50_000, 100_000, 250_000};

        private static int priceStep(int dollars) {
            for (int i = 0; i < PRICE_STEPS.length; i++) {
                if (PRICE_STEPS[i] == dollars) {
                    return i;
                }
            }
            return 0;
        }
    }

    public static void register(IEventBus bus) {
        bus.addListener(PropertyService::onServerTick);
        bus.addListener(PropertyService::onLogin);
        bus.addListener(PropertyService::onLogout);
        bus.addListener(PropertyService::onServerStopped);
        PropertyProtection.register(bus);
    }

    public static PropertySavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PropertySavedData.FACTORY, PropertySavedData.NAME);
    }

    // ------------------------------------------------------------------------------------------------ queries

    /** The record of the property at the position, if a player holds it. */
    public static Optional<PropertyRecord> recordAt(ServerLevel level, BlockPos pos) {
        return PropertyCatalog.at(level, pos).map(info -> data(level.getServer()).get(info.id()));
    }

    public static PropertyAccess access(Player player, PropertyRecord record) {
        UUID id = player.getUUID();
        if (record.owner().equals(id)) {
            return PropertyAccess.OWNER;
        }
        if (record.roommates.containsKey(id)) {
            return PropertyAccess.ROOMMATE;
        }
        // Stage 9: co-owners and employees of a business may use its building.
        if (player.getServer() != null && dev.livingcities.business.BusinessService.isStaff(player.getServer(), record.id(), id)) {
            return PropertyAccess.ROOMMATE;
        }
        if (hasKey(player, record)) {
            return PropertyAccess.KEY;
        }
        // Stage 10: friends invited over by the family living here.
        if (player.getServer() != null && dev.livingcities.family.FamilyService.isVisitor(player.getServer(), record, id)) {
            return PropertyAccess.KEY;
        }
        return PropertyAccess.NONE;
    }

    /** Whether the player carries a key cut for the property's current locks. */
    public static boolean hasKey(Player player, PropertyRecord record) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(LCItems.HOUSE_KEY.get())) {
                PropertyKey key = stack.get(LCDataComponents.PROPERTY_KEY.get());
                if (key != null && key.property().equals(record.id()) && key.lock() == record.lockVersion) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the property can be bought or rented right now. */
    public static boolean available(MinecraftServer server, @Nullable PropertyInfo info) {
        return info != null && !info.occupied() && data(server).get(info.id()) == null;
    }

    /** Whether the citizen works as a real estate agent (offers the listings in a dialogue). */
    public static boolean isAgent(MinecraftServer server, CitizenRecord record) {
        JobService.Employer employer = JobService.employerOf(server, record);
        return employer != null && employer.role() == JobRole.REAL_ESTATE_AGENT;
    }

    // ------------------------------------------------------------------------------------------------ screen

    /**
     * Opens the Real Estate screen.
     *
     * @param origin the agency board or agent (enables buying, renting and selling to the city), or {@code null}
     *               to manage the player's property from anywhere (house key)
     * @param focus  tab to show: 0 listings, 1 my property, 2 map
     */
    public static void openAgency(ServerPlayer player, @Nullable BlockPos origin, int focus) {
        open(player, origin, focus, false);
    }

    /** Architectural models are browsing aids. Only models on an agency plot can originate a deal. */
    public static void openShowroom(ServerPlayer player, BlockPos model, @Nullable PropertyKind kind) {
        ServerLevel level = player.serverLevel();
        var city = CityRegistry.cityAt(level, model);
        boolean agency = PropertyCatalog.buildingAt(level, model).filter(plot -> plot.type() == PlotType.REAL_ESTATE_AGENCY).isPresent();
        Filter filter = kind == null ? Filter.DEFAULT : new Filter(kind.ordinal(), -1, 2, 0);
        SESSIONS.put(player.getUUID(), new Session(agency ? GlobalPos.of(level.dimension(), model.immutable()) : null,
                city.map(CityRecord::id).orElse(null), filter, false));
        send(player, kind == null ? 2 : 0);
    }

    /** Opens the Real Estate screen from the phone's Real Estate app (Stage 11). */
    public static void openFromPhone(ServerPlayer player, int focus) {
        open(player, null, focus, true);
    }

    private static void open(ServerPlayer player, @Nullable BlockPos origin, int focus, boolean remote) {
        ServerLevel level = player.serverLevel();
        Session old = SESSIONS.get(player.getUUID());
        ResourceLocation city = CityRegistry.cityAt(level, origin != null ? origin : player.blockPosition())
                .map(CityRecord::id).orElse(null);
        if (city == null) {
            city = data(player.server).of(player.getUUID()).stream().findFirst().map(record -> record.id().city()).orElse(null);
        }
        if (city == null && old != null) {
            city = old.city();
        }
        SESSIONS.put(player.getUUID(), new Session(origin == null ? null : GlobalPos.of(level.dimension(), origin.immutable()),
                city, old == null ? Filter.DEFAULT : old.filter(), remote));
        send(player, focus);
    }

    /** Re-sends the open screen's data (after an action). */
    private static void refresh(ServerPlayer player) {
        if (SESSIONS.containsKey(player.getUUID())) {
            send(player, -1);
        }
    }

    private static void send(ServerPlayer player, int focus) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        MinecraftServer server = player.server;
        PropertySavedData data = data(server);
        String language = CitizenNames.languageOf(player);
        CityRecord city = session.city() == null ? null : CityRegistry.get(server, session.city());
        BlockPos from = session.origin() != null ? session.origin().pos() : player.blockPosition();
        Filter filter = session.filter();

        List<RealEstatePayload.Listing> listings = new ArrayList<>();
        int matches = 0;
        if (city != null) {
            List<PropertyInfo> found = new ArrayList<>();
            for (PropertyInfo info : PropertyCatalog.of(city).all()) {
                if (info.occupied() || data.get(info.id()) != null) {
                    continue;
                }
                if (filter.kind() >= 0 && info.kind().ordinal() != filter.kind()) {
                    continue;
                }
                if (filter.district() >= 0 && info.district().ordinal() != filter.district()) {
                    continue;
                }
                if (filter.maxPrice() > 0 && PropertyCatalog.price(info) > filter.maxPrice() * 100L) {
                    continue;
                }
                found.add(info);
            }
            Comparator<PropertyInfo> order = switch (filter.sort()) {
                case 1 -> Comparator.comparingLong(PropertyCatalog::price).reversed();
                case 2 -> Comparator.comparingDouble(info -> info.entrance().distSqr(from));
                case 3 -> Comparator.comparingInt(PropertyInfo::size).reversed();
                default -> Comparator.comparingLong(PropertyCatalog::price);
            };
            found.sort(order.thenComparing(info -> info.id().toString()));
            matches = found.size();
            for (PropertyInfo info : found.subList(0, Math.min(MAX_LISTINGS, found.size()))) {
                listings.add(new RealEstatePayload.Listing(info.id().toString(), info.label(), info.kind().ordinal(),
                        info.district().ordinal(), info.size(), info.floors(), info.floor(), info.beds(),
                        PropertyCatalog.price(info), PropertyCatalog.dailyRent(info), distance(info.entrance(), from)));
            }
        }

        long today = GameCalendar.day(server);
        List<RealEstatePayload.Holding> holdings = new ArrayList<>();
        for (PropertyRecord record : data.of(player.getUUID())) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info == null) {
                continue;
            }
            int evictIn = record.tenure() == Tenure.RENTED && record.debt() > 0 && record.debtSince() >= 0
                    ? (int) Math.max(0L, LCGameplayConfig.PROPERTY.evictionDays.get() - (today - record.debtSince())) : -1;
            List<RealEstatePayload.PlayerRef> mates = new ArrayList<>();
            record.roommates().forEach((id, name) -> mates.add(new RealEstatePayload.PlayerRef(id, name)));
            int mail = 0;
            for (int i = 0; i < record.mailbox().getContainerSize(); i++) {
                mail += record.mailbox().getItem(i).getCount();
            }
            boolean owner = record.owner().equals(player.getUUID());
            holdings.add(new RealEstatePayload.Holding(record.id().toString(), info.labelWithCity(language),
                    info.kind().ordinal(), info.district().ordinal(), info.size(), info.beds(), owner,
                    record.tenure().ordinal(), record.dailyRent(), record.tenure() == Tenure.RENTED ? record.share(player.getUUID()) : 0L,
                    record.debt(), evictIn, record.tenure() == Tenure.OWNED ? PropertyCatalog.sellBackPrice(record.price()) : 0L,
                    record.ownerName(), mates, record.lockVersion(), mail,
                    record.offer().filter(offer -> owner).map(PropertyRecord.Offer::buyerName).orElse(""),
                    record.offer().filter(offer -> owner).map(PropertyRecord.Offer::price).orElse(0L),
                    distance(info.entrance(), player.blockPosition())));
        }

        List<RealEstatePayload.IncomingOffer> offers = new ArrayList<>();
        for (PropertyRecord record : data.all()) {
            if (record.offer().isPresent() && record.offer().get().buyer().equals(player.getUUID())) {
                PropertyInfo info = PropertyCatalog.get(server, record.id());
                if (info != null) {
                    offers.add(new RealEstatePayload.IncomingOffer(record.id().toString(), info.labelWithCity(language),
                            record.ownerName(), record.offer().get().price()));
                }
            }
        }

        List<RealEstatePayload.PlayerRef> players = new ArrayList<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (!other.getUUID().equals(player.getUUID())) {
                players.add(new RealEstatePayload.PlayerRef(other.getUUID(), other.getGameProfile().getName()));
            }
        }

        Optional<RealEstatePayload.CityMap> map = city == null ? Optional.empty() : Optional.of(cityMap(server, city, player, language));
        Component title = city == null ? Component.translatable(LCLang.PROPERTY_AGENCY_TITLE)
                : Component.translatable(LCLang.PROPERTY_AGENCY_TITLE_CITY, city.name(language));
        LCNetwork.sendToPlayer(player, new RealEstatePayload(title, session.canDeal(), filter.kind(), filter.district(),
                filter.sort(), filter.maxPrice() * 100L, listings, matches, holdings, offers, players, map, focus));
    }

    /** Ownership map data of a city as seen by the viewer (also meant for a future phone map app). */
    public static RealEstatePayload.CityMap cityMap(MinecraftServer server, CityRecord city, ServerPlayer viewer, String language) {
        PropertySavedData data = data(server);
        PropertyCatalog.CityCatalog catalog = PropertyCatalog.of(city);
        List<RealEstatePayload.MapPlot> plots = new ArrayList<>(city.plots().size());
        for (PlotRecord plot : city.plots()) {
            PropertyMapStatus status = mapStatus(data, catalog, plot, viewer.getUUID());
            int forSale = 0;
            Set<String> owners = new LinkedHashSet<>();
            for (PropertyInfo info : catalog.onPlot(plot.id())) {
                PropertyRecord record = data.get(info.id());
                if (record != null) {
                    owners.add(record.ownerName());
                } else if (!info.occupied()) {
                    forSale++;
                }
            }
            BoundingBox b = plot.bounds();
            plots.add(new RealEstatePayload.MapPlot(b.minX(), b.minZ(), b.maxX(), b.maxZ(), plot.type().ordinal(),
                    status.ordinal(), forSale, String.join(", ", owners)));
        }
        BoundingBox bounds = city.bounds();
        return new RealEstatePayload.CityMap(Component.literal(city.name(language)), bounds.minX(), bounds.minZ(),
                bounds.maxX(), bounds.maxZ(), viewer.getBlockX(), viewer.getBlockZ(), plots);
    }

    /** Map colour class of a plot for the viewer. */
    public static PropertyMapStatus mapStatus(PropertySavedData data, PropertyCatalog.CityCatalog catalog, PlotRecord plot, UUID viewer) {
        if (!plot.type().isBuilding()) {
            return PropertyMapStatus.OPEN_SPACE;
        }
        boolean mine = false;
        boolean shared = false;
        boolean other = false;
        boolean forSale = false;
        boolean occupied = false;
        for (PropertyInfo info : catalog.onPlot(plot.id())) {
            PropertyRecord record = data.get(info.id());
            if (record != null) {
                mine |= record.owner().equals(viewer);
                shared |= record.roommates.containsKey(viewer);
                other |= !record.isMember(viewer);
            } else if (info.occupied()) {
                occupied = true;
            } else {
                forSale = true;
            }
        }
        if (mine) {
            return PropertyMapStatus.MINE;
        }
        if (shared) {
            return PropertyMapStatus.SHARED;
        }
        if (other) {
            return PropertyMapStatus.OTHER_PLAYER;
        }
        if (forSale) {
            return PropertyMapStatus.FOR_SALE;
        }
        return occupied ? PropertyMapStatus.OCCUPIED : PropertyMapStatus.CITY;
    }

    private static int distance(BlockPos a, BlockPos b) {
        return (int) Math.round(Math.sqrt(a.distSqr(b)));
    }

    // ------------------------------------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer player, PropertyActionPayload payload) {
        Session session = SESSIONS.get(player.getUUID());
        PropertyActionPayload.Action action = payload.action();
        if (action == PropertyActionPayload.Action.ACCEPT_OFFER || action == PropertyActionPayload.Action.DECLINE_OFFER) {
            PropertyId id = PropertyId.parse(payload.property());
            if (id != null) {
                if (action == PropertyActionPayload.Action.ACCEPT_OFFER) {
                    acceptOffer(player, id);
                } else {
                    declineOffer(player, id);
                }
            }
            refresh(player);
            return;
        }
        if (session == null) {
            return;
        }
        if (action == PropertyActionPayload.Action.FILTER) {
            SESSIONS.put(player.getUUID(), new Session(session.origin(), session.city(), Filter.unpack(payload.arg()), session.remote()));
            send(player, 0);
            return;
        }
        PropertyId id = PropertyId.parse(payload.property());
        if (id == null) {
            return;
        }
        MinecraftServer server = player.server;
        PropertyInfo info = PropertyCatalog.get(server, id);
        if (info == null) {
            return;
        }
        switch (action) {
            case PLAN -> {
                LCNetwork.sendToPlayer(player, PropertyPlans.plan(server.overworld(), info, payload.arg()));
                return;
            }
            case BUY -> acquire(player, session, info, Tenure.OWNED);
            case RENT -> acquire(player, session, info, Tenure.RENTED);
            case SELL_TO_CITY -> sellToCity(player, session, info);
            case END_LEASE -> endLease(player, session, info);
            case MOVE_OUT -> moveOut(player, info);
            case MAKE_KEY -> makeKey(player, info);
            case CHANGE_LOCKS -> changeLocks(player, info);
            case PAY_DEBT -> payDebt(player, info);
            case ADD_ROOMMATE -> addRoommate(player, info, parseUuid(payload.target()));
            case REMOVE_ROOMMATE -> removeRoommate(player, info, parseUuid(payload.target()));
            case OFFER -> offer(player, info, parseUuid(payload.target()), payload.amount());
            case CANCEL_OFFER -> cancelOffer(player, info);
            case WAYPOINT -> LCNetwork.sendToPlayer(player, new WaypointPayload(info.entrance(),
                    info.labelWithCity(CitizenNames.languageOf(player)), LCGameplayConfig.SOCIAL.waypointTicks.get()));
            default -> {
                return;
            }
        }
        refresh(player);
    }

    @Nullable
    private static UUID parseUuid(String text) {
        try {
            return text.isEmpty() ? null : UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean atAgency(ServerPlayer player, Session session) {
        if (session.remote() && LCGameplayConfig.PHONE.remoteRealEstate.get()) {
            return true;
        }
        GlobalPos origin = session.origin();
        boolean near = origin != null && origin.dimension() == player.level().dimension()
                && player.distanceToSqr(origin.pos().getCenter()) <= AGENCY_REACH * AGENCY_REACH;
        if (!near) {
            feedback(player, Component.translatable(LCLang.PROPERTY_TOO_FAR), false);
        }
        return near;
    }

    /** Buys or rents a property on the market. */
    private static void acquire(ServerPlayer player, @Nullable Session session, PropertyInfo info, Tenure tenure) {
        if (session != null && !atAgency(player, session)) {
            return;
        }
        MinecraftServer server = player.server;
        if (!available(server, info)) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NOT_AVAILABLE), false);
            return;
        }
        long cost = tenure == Tenure.OWNED ? PropertyCatalog.price(info) : PropertyCatalog.dailyRent(info);
        TransactionType type = tenure == Tenure.OWNED ? TransactionType.PROPERTY_PURCHASE : TransactionType.RENT;
        if (!BankService.charge(player, cost, type, kindDetail(info))) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NO_MONEY, Money.text(cost, player)), false);
            return;
        }
        long today = GameCalendar.day(server);
        PropertyRecord record = data(server).create(info.id(), player.getUUID(), player.getGameProfile().getName(), tenure, today);
        if (tenure == Tenure.OWNED) {
            record.price = cost;
        } else {
            record.dailyRent = cost;
            record.paidThrough.put(player.getUUID(), today);
        }
        data(server).setDirty();
        giveKey(player, info, record);
        ensureMailbox(server, record);
        String language = CitizenNames.languageOf(player);
        if (tenure == Tenure.OWNED) {
            feedback(player, Component.translatable(LCLang.PROPERTY_BOUGHT, info.label(), Money.text(cost, player)), true);
            LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.PROPERTY_TOAST_BOUGHT), info.labelWithCity(language)));
            dev.livingcities.phone.PhoneNews.achievement(player.server, player.getUUID(),
                    Component.translatable(dev.livingcities.lang.LCPhoneLang.NEWS_ACH_PROPERTY, info.labelWithCity(language)));
        } else {
            feedback(player, Component.translatable(LCLang.PROPERTY_RENTED, info.label(), Money.text(cost, player)), true);
            LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.PROPERTY_TOAST_RENTED), info.labelWithCity(language)));
        }
        LCNetwork.sendToPlayer(player, new WaypointPayload(info.entrance(), info.labelWithCity(language),
                LCGameplayConfig.SOCIAL.waypointTicks.get()));
    }

    // ------------------------------------------------------------------------------------------------ commands

    /**
     * Test helper ({@code /lc business selftest}): gives a free property to a player who may be offline. Returns the new
     * record, or {@code null} if somebody already holds it.
     */
    @Nullable
    public static PropertyRecord grantForTest(MinecraftServer server, PropertyInfo info, UUID owner, String ownerName) {
        PropertySavedData data = data(server);
        if (data.get(info.id()) != null) {
            return null;
        }
        return data.create(info.id(), owner, ownerName, Tenure.OWNED, GameCalendar.day(server));
    }

    /** {@code /lc property buy|rent}: same as at the agency (the price is charged) but without the distance check. */
    public static void acquireByCommand(ServerPlayer player, PropertyInfo info, Tenure tenure) {
        acquire(player, null, info, tenure);
    }

    /**
     * {@code /lc property days <n>}: pretends {@code days} in-game days passed for the player's rentals (rent becomes
     * due, overdue debt ages) and runs the daily rent and eviction checks at once.
     */
    public static void simulateDays(ServerPlayer player, int days) {
        MinecraftServer server = player.server;
        PropertySavedData data = data(server);
        for (PropertyRecord record : data.of(player.getUUID())) {
            if (record.tenure() != Tenure.RENTED) {
                continue;
            }
            record.paidThrough.replaceAll((member, day) -> day - days);
            if (record.debtSince >= 0) {
                record.debtSince -= days;
            }
            record.lastWarnDay = -1;
        }
        data.setDirty();
        long today = GameCalendar.day(server);
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            processRent(online, false);
        }
        checkOverdue(server, data, today);
    }

    @Nullable
    private static PropertyRecord ownRecord(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = data(player.server).get(info.id());
        if (record == null || !record.owner().equals(player.getUUID())) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NOT_YOURS), false);
            return null;
        }
        return record;
    }

    private static void sellToCity(ServerPlayer player, Session session, PropertyInfo info) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || !atAgency(player, session)) {
            return;
        }
        if (record.tenure() != Tenure.OWNED) {
            feedback(player, Component.translatable(LCLang.PROPERTY_OFFER_ONLY_OWNED), false);
            return;
        }
        long refund = PropertyCatalog.sellBackPrice(record.price());
        if (refund > 0 && !BankService.credit(player, refund, TransactionType.PROPERTY_SALE, kindDetail(info))) {
            feedback(player, Component.translatable(LCLang.BANK_BALANCE_FULL), false);
            return;
        }
        notifyRoommates(player.server, record, Component.translatable(LCLang.PROPERTY_ROOMMATE_YOU_REMOVED, info.label()));
        vacate(player.server, record, info, true);
        feedback(player, Component.translatable(LCLang.PROPERTY_SOLD_CITY, info.label(), Money.text(refund, player)), true);
    }

    private static void endLease(ServerPlayer player, Session session, PropertyInfo info) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || !atAgency(player, session)) {
            return;
        }
        if (record.tenure() != Tenure.RENTED) {
            return;
        }
        notifyRoommates(player.server, record, Component.translatable(LCLang.PROPERTY_ROOMMATE_YOU_REMOVED, info.label()));
        vacate(player.server, record, info, true);
        feedback(player, Component.translatable(LCLang.PROPERTY_LEASE_ENDED, info.label()), true);
    }

    private static void moveOut(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = data(player.server).get(info.id());
        if (record == null || !record.roommates.containsKey(player.getUUID())) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NOT_YOURS), false);
            return;
        }
        record.roommates.remove(player.getUUID());
        record.paidThrough.remove(player.getUUID());
        data(player.server).setDirty();
        notify(player.server, record.owner(), Component.translatable(LCLang.PROPERTY_ROOMMATE_REMOVED,
                player.getGameProfile().getName(), info.label()));
        feedback(player, Component.translatable(LCLang.PROPERTY_MOVED_OUT, info.label()), true);
        refreshOwner(player.server, record);
    }

    private static void makeKey(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null) {
            return;
        }
        long price = LCGameplayConfig.PROPERTY.keyCopyPrice.get();
        if (price > 0 && !BankService.charge(player, price, TransactionType.KEY_COPY, kindDetail(info))) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NO_MONEY, Money.text(price, player)), false);
            return;
        }
        giveKey(player, info, record);
        feedback(player, Component.translatable(LCLang.PROPERTY_KEY_MADE, Money.text(price, player)), true);
    }

    private static void changeLocks(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null) {
            return;
        }
        long price = LCGameplayConfig.PROPERTY.lockChangePrice.get();
        if (price > 0 && !BankService.charge(player, price, TransactionType.LOCK_CHANGE, kindDetail(info))) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NO_MONEY, Money.text(price, player)), false);
            return;
        }
        record.lockVersion++;
        data(player.server).setDirty();
        giveKey(player, info, record);
        feedback(player, Component.translatable(LCLang.PROPERTY_LOCKS_CHANGED, info.label()), true);
    }

    private static void payDebt(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = data(player.server).get(info.id());
        if (record == null || !record.isMember(player.getUUID())) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NOT_YOURS), false);
            return;
        }
        if (record.debt() <= 0) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NO_DEBT), false);
            return;
        }
        long paid = payTowardsDebt(player, record, info);
        if (paid <= 0) {
            feedback(player, Component.translatable(LCLang.PROPERTY_NO_MONEY, Money.text(record.debt(), player)), false);
            return;
        }
        feedback(player, Component.translatable(LCLang.PROPERTY_DEBT_PAID, Money.text(paid, player)), true);
    }

    /** Pays as much of the property's overdue rent as the player's checking account allows. */
    private static long payTowardsDebt(ServerPlayer player, PropertyRecord record, PropertyInfo info) {
        long pay = Math.min(BankService.account(player).checking(), record.debt);
        if (pay <= 0 || !BankService.charge(player, pay, TransactionType.RENT, kindDetail(info))) {
            return 0L;
        }
        record.debt -= pay;
        if (record.debt <= 0) {
            record.debt = 0;
            record.debtSince = -1L;
            record.lastWarnDay = -1L;
        }
        data(player.server).setDirty();
        return pay;
    }

    private static void addRoommate(ServerPlayer player, PropertyInfo info, @Nullable UUID target) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || target == null || target.equals(player.getUUID())) {
            return;
        }
        ServerPlayer mate = player.server.getPlayerList().getPlayer(target);
        if (mate == null) {
            feedback(player, Component.translatable(LCLang.PROPERTY_PLAYER_OFFLINE), false);
            return;
        }
        String name = mate.getGameProfile().getName();
        if (record.roommates.containsKey(target)) {
            feedback(player, Component.translatable(LCLang.PROPERTY_ROOMMATE_ALREADY, name), false);
            return;
        }
        int max = LCGameplayConfig.PROPERTY.maxRoommates.get();
        if (record.roommates.size() >= max) {
            feedback(player, Component.translatable(LCLang.PROPERTY_ROOMMATE_LIMIT, max), false);
            return;
        }
        record.roommates.put(target, name);
        if (record.tenure() == Tenure.RENTED) {
            record.paidThrough.put(target, GameCalendar.day(player.server));
        }
        data(player.server).setDirty();
        feedback(player, Component.translatable(LCLang.PROPERTY_ROOMMATE_ADDED, name, info.label()), true);
        mate.sendSystemMessage(Component.translatable(LCLang.PROPERTY_ROOMMATE_YOU_ADDED, player.getGameProfile().getName(),
                info.labelWithCity(CitizenNames.languageOf(mate))).withStyle(ChatFormatting.GREEN));
        refresh(mate);
    }

    private static void removeRoommate(ServerPlayer player, PropertyInfo info, @Nullable UUID target) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || target == null || !record.roommates.containsKey(target)) {
            return;
        }
        String name = record.roommates.remove(target);
        record.paidThrough.remove(target);
        data(player.server).setDirty();
        feedback(player, Component.translatable(LCLang.PROPERTY_ROOMMATE_REMOVED, name, info.label()), true);
        notify(player.server, target, Component.translatable(LCLang.PROPERTY_ROOMMATE_YOU_REMOVED, info.label()));
        ServerPlayer mate = player.server.getPlayerList().getPlayer(target);
        if (mate != null) {
            refresh(mate);
        }
    }

    // ------------------------------------------------------------------------------------------------ sales between players

    private static void offer(ServerPlayer player, PropertyInfo info, @Nullable UUID target, long price) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || target == null || target.equals(player.getUUID())) {
            return;
        }
        if (record.tenure() != Tenure.OWNED) {
            feedback(player, Component.translatable(LCLang.PROPERTY_OFFER_ONLY_OWNED), false);
            return;
        }
        if (price <= 0 || price > Money.MAX_AMOUNT) {
            feedback(player, Component.translatable(LCLang.PROPERTY_INVALID_PRICE), false);
            return;
        }
        ServerPlayer buyer = player.server.getPlayerList().getPlayer(target);
        if (buyer == null) {
            feedback(player, Component.translatable(LCLang.PROPERTY_PLAYER_OFFLINE), false);
            return;
        }
        String buyerName = buyer.getGameProfile().getName();
        record.offer = new PropertyRecord.Offer(target, buyerName, price);
        feedback(player, Component.translatable(LCLang.PROPERTY_OFFER_SENT, buyerName, info.label(), Money.text(price, player)), true);
        Component label = info.labelWithCity(CitizenNames.languageOf(buyer));
        buyer.sendSystemMessage(Component.translatable(LCLang.PROPERTY_OFFER_RECEIVED, player.getGameProfile().getName(), label,
                Money.text(price, buyer)).withStyle(ChatFormatting.GOLD));
        LCNetwork.sendToPlayer(buyer, new PropertyOfferPayload(record.id().toString(), label, player.getGameProfile().getName(), price));
        refresh(buyer);
    }

    private static void cancelOffer(ServerPlayer player, PropertyInfo info) {
        PropertyRecord record = ownRecord(player, info);
        if (record == null || record.offer == null) {
            return;
        }
        ServerPlayer buyer = player.server.getPlayerList().getPlayer(record.offer.buyer());
        record.offer = null;
        feedback(player, Component.translatable(LCLang.PROPERTY_OFFER_CANCELLED), true);
        if (buyer != null) {
            buyer.sendSystemMessage(Component.translatable(LCLang.PROPERTY_OFFER_WITHDRAWN, player.getGameProfile().getName(),
                    info.label()).withStyle(ChatFormatting.GRAY));
            refresh(buyer);
        }
    }

    private static void acceptOffer(ServerPlayer buyer, PropertyId id) {
        MinecraftServer server = buyer.server;
        PropertyRecord record = data(server).get(id);
        PropertyInfo info = PropertyCatalog.get(server, id);
        if (record == null || info == null || record.offer == null || !record.offer.buyer().equals(buyer.getUUID())
                || record.tenure() != Tenure.OWNED) {
            feedback(buyer, Component.translatable(LCLang.PROPERTY_OFFER_GONE), false);
            return;
        }
        ServerPlayer seller = server.getPlayerList().getPlayer(record.owner());
        if (seller == null) {
            feedback(buyer, Component.translatable(LCLang.PROPERTY_SELLER_OFFLINE), false);
            return;
        }
        long price = record.offer.price();
        if (!BankService.charge(buyer, price, TransactionType.PROPERTY_PURCHASE, kindDetail(info))) {
            feedback(buyer, Component.translatable(LCLang.PROPERTY_NO_MONEY, Money.text(price, buyer)), false);
            return;
        }
        if (!BankService.credit(seller, price, TransactionType.PROPERTY_SALE, kindDetail(info))) {
            BankService.credit(buyer, price, TransactionType.PROPERTY_SALE, kindDetail(info));
            feedback(buyer, Component.translatable(LCLang.PROPERTY_OFFER_GONE), false);
            return;
        }
        notifyRoommates(server, record, Component.translatable(LCLang.PROPERTY_ROOMMATE_YOU_REMOVED, info.label()));
        giveBack(server, seller.getUUID(), record.emptyMailbox(), info);
        String sellerName = seller.getGameProfile().getName();
        record.owner = buyer.getUUID();
        record.ownerName = buyer.getGameProfile().getName();
        record.roommates.clear();
        record.paidThrough.clear();
        record.debt = 0;
        record.debtSince = -1L;
        record.lockVersion++;
        record.price = price;
        record.sinceDay = GameCalendar.day(server);
        record.offer = null;
        data(server).setDirty();
        giveKey(buyer, info, record);
        String language = CitizenNames.languageOf(buyer);
        feedback(buyer, Component.translatable(LCLang.PROPERTY_SALE_DONE_BUYER, info.label(), sellerName, Money.text(price, buyer)), true);
        LCNetwork.sendToPlayer(buyer, new ToastPayload(Component.translatable(LCLang.PROPERTY_TOAST_BOUGHT), info.labelWithCity(language)));
        seller.sendSystemMessage(Component.translatable(LCLang.PROPERTY_SALE_DONE_SELLER, buyer.getGameProfile().getName(),
                info.labelWithCity(CitizenNames.languageOf(seller)), Money.text(price, seller)).withStyle(ChatFormatting.GREEN));
        refresh(seller);
    }

    private static void declineOffer(ServerPlayer buyer, PropertyId id) {
        PropertyRecord record = data(buyer.server).get(id);
        if (record == null || record.offer == null || !record.offer.buyer().equals(buyer.getUUID())) {
            return;
        }
        record.offer = null;
        PropertyInfo info = PropertyCatalog.get(buyer.server, id);
        feedback(buyer, Component.translatable(LCLang.PROPERTY_OFFER_DECLINED_SELF), true);
        ServerPlayer seller = buyer.server.getPlayerList().getPlayer(record.owner());
        if (seller != null && info != null) {
            seller.sendSystemMessage(Component.translatable(LCLang.PROPERTY_OFFER_DECLINED, buyer.getGameProfile().getName(),
                    info.label()).withStyle(ChatFormatting.GRAY));
            refresh(seller);
        }
    }

    // ------------------------------------------------------------------------------------------------ rent

    /**
     * Charges every rented property's share of the player for the in-game days since they last paid, then pays down
     * overdue rent with whatever is in the account.
     *
     * @param catchUp {@code true} on login: elapsed days are capped by {@code economy.maxCatchUpDays}
     */
    public static void processRent(ServerPlayer player, boolean catchUp) {
        MinecraftServer server = player.server;
        PropertySavedData data = data(server);
        long today = GameCalendar.day(server);
        UUID id = player.getUUID();
        for (PropertyRecord record : data.of(id)) {
            if (record.tenure() != Tenure.RENTED) {
                continue;
            }
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info == null) {
                continue;
            }
            Long last = record.paidThrough.get(id);
            if (last == null || last > today) {
                // New member, or time was turned back with /time set: start counting from today.
                record.paidThrough.put(id, today);
                data.setDirty();
                continue;
            }
            long days = Math.min(today - last, MAX_DAYS_PER_UPDATE);
            if (days <= 0) {
                continue;
            }
            if (catchUp) {
                days = Math.min(days, LCGameplayConfig.ECONOMY.maxCatchUpDays.get());
            }
            record.paidThrough.put(id, today);
            data.setDirty();
            long due = days <= 0 ? 0L : saturatedMultiply(record.share(id), days);
            if (due <= 0) {
                continue;
            }
            long paid = Math.min(BankService.account(player).checking(), due);
            if (paid > 0 && !BankService.charge(player, paid, TransactionType.RENT, kindDetail(info))) {
                paid = 0;
            }
            long missing = due - paid;
            if (missing > 0) {
                record.debt = Math.min(Money.MAX_AMOUNT, record.debt + missing);
                if (record.debtSince < 0) {
                    record.debtSince = today;
                }
                warnOverdue(player, record, info, today);
            } else {
                player.sendSystemMessage(Component.translatable(LCLang.PROPERTY_RENT_PAID, info.label(),
                        Money.text(paid, player), days).withStyle(ChatFormatting.GRAY));
            }
        }
        for (PropertyRecord record : data.of(id)) {
            if (record.debt() > 0) {
                PropertyInfo info = PropertyCatalog.get(server, record.id());
                if (info != null) {
                    long paid = payTowardsDebt(player, record, info);
                    if (paid > 0) {
                        player.sendSystemMessage(Component.translatable(LCLang.PROPERTY_DEBT_PAID, Money.text(paid, player))
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        }
    }

    private static void warnOverdue(ServerPlayer player, PropertyRecord record, PropertyInfo info, long today) {
        long left = Math.max(0L, LCGameplayConfig.PROPERTY.evictionDays.get() - (today - record.debtSince()));
        player.sendSystemMessage(Component.translatable(LCLang.PROPERTY_RENT_OVERDUE, info.label(),
                Money.text(record.debt(), player), left).withStyle(ChatFormatting.RED));
    }

    /** Evicts tenants whose rent has been overdue for too long and reminds the others once a day. */
    private static void checkOverdue(MinecraftServer server, PropertySavedData data, long today) {
        int evictionDays = LCGameplayConfig.PROPERTY.evictionDays.get();
        for (PropertyRecord record : new ArrayList<>(data.all())) {
            if (record.tenure() != Tenure.RENTED || record.debt() <= 0 || record.debtSince() < 0) {
                continue;
            }
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info == null) {
                continue;
            }
            if (today < record.debtSince()) {
                record.debtSince = today;
                data.setDirty();
            }
            if (today - record.debtSince() >= evictionDays) {
                evict(server, record, info);
            } else if (record.lastWarnDay != today) {
                record.lastWarnDay = today;
                data.setDirty();
                for (UUID member : record.members()) {
                    ServerPlayer online = server.getPlayerList().getPlayer(member);
                    if (online != null) {
                        warnOverdue(online, record, info, today);
                    }
                }
            }
        }
    }

    /** Ends a lease for unpaid rent: everyone moves out and the tenant gets the belongings back. */
    public static void evict(MinecraftServer server, PropertyRecord record, PropertyInfo info) {
        for (UUID member : record.members()) {
            notify(server, member, Component.translatable(LCLang.PROPERTY_EVICTED, info.label()));
            ServerPlayer online = server.getPlayerList().getPlayer(member);
            if (online != null) {
                LCNetwork.sendToPlayer(online, new ToastPayload(Component.translatable(LCLang.PROPERTY_TOAST_EVICTED),
                        info.labelWithCity(CitizenNames.languageOf(online))));
            }
        }
        vacate(server, record, info, true);
    }

    /**
     * Gives up a property: its mailbox and (if {@code belongings}) everything stored in containers inside go back to
     * the owner or tenant, and it returns to the market.
     */
    public static void vacate(MinecraftServer server, PropertyRecord record, PropertyInfo info, boolean belongings) {
        dev.livingcities.furniture.FurnitureService.onVacate(server, record, info);
        dev.livingcities.business.BusinessService.onVacate(server, record, info);
        dev.livingcities.family.FamilyService.onVacate(server, record);
        List<ItemStack> items = new ArrayList<>(record.emptyMailbox());
        if (belongings) {
            items.addAll(collectBelongings(server.overworld(), info));
        }
        data(server).remove(record.id());
        MAILBOX_TRIED.remove(record.id());
        giveBack(server, record.owner(), items, info);
        for (UUID member : record.members()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member);
            if (online != null) {
                refresh(online);
            }
        }
    }

    /** Takes the contents of every container inside the property (loads its chunks if needed). */
    public static List<ItemStack> collectBelongings(ServerLevel level, PropertyInfo info) {
        List<ItemStack> items = new ArrayList<>();
        BoundingBox area = info.area();
        for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
            for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity blockEntity : new ArrayList<>(chunk.getBlockEntities().values())) {
                    if (!area.isInside(blockEntity.getBlockPos()) || !(blockEntity instanceof Container container)) {
                        continue;
                    }
                    if (blockEntity instanceof RandomizableContainer loot && loot.getLootTable() != null) {
                        continue;
                    }
                    for (int i = 0; i < container.getContainerSize(); i++) {
                        ItemStack stack = container.removeItemNoUpdate(i);
                        if (!stack.isEmpty()) {
                            items.add(stack);
                        }
                    }
                    container.setChanged();
                }
            }
        }
        return items;
    }

    /** Hands items to the player now with a chat line, or keeps both until the next login (Stage 8 furniture). */
    public static void returnItems(MinecraftServer server, UUID player, List<ItemStack> items, Component message) {
        if (items.isEmpty()) {
            return;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            for (ItemStack stack : items) {
                online.getInventory().placeItemBackInInventory(stack);
            }
            online.sendSystemMessage(message.copy().withStyle(ChatFormatting.YELLOW));
        } else {
            data(server).addReturned(player, items);
            data(server).addNotice(player, message);
        }
    }

    /** A chat line for a player now, or at the next login. */
    public static void notifyPlayer(MinecraftServer server, UUID player, Component message) {
        notify(server, player, message);
    }

    /** Hands items to the player now, or keeps them until the next login. */
    private static void giveBack(MinecraftServer server, UUID player, List<ItemStack> items, PropertyInfo info) {
        if (items.isEmpty()) {
            return;
        }
        int count = items.stream().mapToInt(ItemStack::getCount).sum();
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            for (ItemStack stack : items) {
                online.getInventory().placeItemBackInInventory(stack);
            }
            online.sendSystemMessage(Component.translatable(LCLang.PROPERTY_BELONGINGS, info.label(), count)
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            data(server).addReturned(player, items);
            data(server).addNotice(player, Component.translatable(LCLang.PROPERTY_BELONGINGS, info.label(), count));
        }
    }

    // ------------------------------------------------------------------------------------------------ keys

    /** Gives the player a key cut for the property's current locks. */
    public static void giveKey(ServerPlayer player, PropertyInfo info, PropertyRecord record) {
        ItemStack key = new ItemStack(LCItems.HOUSE_KEY.get());
        key.set(LCDataComponents.PROPERTY_KEY.get(), new PropertyKey(record.id(), record.lockVersion(),
                info.labelWithCity(CitizenNames.languageOf(player))));
        player.getInventory().placeItemBackInInventory(key);
    }

    // ------------------------------------------------------------------------------------------------ mailboxes

    /** Opens the mailbox of the home the block stands in, for its residents and key holders. */
    public static void openMailbox(ServerPlayer player, BlockPos pos) {
        Optional<PropertyInfo> info = PropertyCatalog.at(player.serverLevel(), pos);
        PropertyRecord record = info.map(i -> data(player.server).get(i.id())).orElse(null);
        if (info.isEmpty() || record == null) {
            player.displayClientMessage(Component.translatable(LCLang.PROPERTY_MAILBOX_NO_HOME).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!player.isCreative() && !access(player, record).allowed()) {
            player.displayClientMessage(Component.translatable(LCLang.PROPERTY_MAILBOX_LOCKED, record.ownerName())
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (record.mailboxPos == null) {
            record.mailboxPos = pos.immutable();
            data(player.server).setDirty();
        }
        Component title = Component.translatable(LCLang.PROPERTY_MAILBOX_TITLE, info.get().label());
        player.openMenu(new SimpleMenuProvider((containerId, inventory, viewer) ->
                new ChestMenu(MenuType.GENERIC_9x1, containerId, inventory, record.mailbox(), 1), title));
    }

    /** A mailbox was placed: inside a home its residents can use, it becomes that home's mailbox. */
    public static void onMailboxPlaced(ServerPlayer player, BlockPos pos) {
        recordAt(player.serverLevel(), pos).ifPresent(record -> {
            if (access(player, record).allowed()) {
                record.mailboxPos = pos.immutable();
                data(player.server).setDirty();
            }
        });
    }

    /**
     * Puts items into the mailbox of a property (used by deliveries, e.g. the Stage 11 online shop). Works whether
     * or not the home is loaded.
     *
     * @return what did not fit (empty if everything was delivered)
     */
    public static ItemStack deliverToMailbox(MinecraftServer server, PropertyId id, ItemStack stack) {
        PropertyRecord record = data(server).get(id);
        if (record == null || stack.isEmpty()) {
            return stack;
        }
        return record.mailbox().addItem(stack);
    }

    /**
     * Makes sure a held home has a mailbox block: finds one already standing there (generated houses have one by the
     * garden gate) or places one by the entrance. Waits until the chunk is loaded.
     */
    public static void ensureMailbox(MinecraftServer server, PropertyRecord record) {
        if (record.mailboxPos != null || MAILBOX_TRIED.contains(record.id())) {
            return;
        }
        PropertyInfo info = PropertyCatalog.get(server, record.id());
        if (info == null) {
            return;
        }
        ServerLevel level = server.overworld();
        BlockPos entrance = info.entrance();
        if (!level.isLoaded(entrance)) {
            return;
        }
        BoundingBox area = info.area();
        int radius = 10;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    cursor.set(entrance.getX() + dx, entrance.getY() + dy, entrance.getZ() + dz);
                    if (area.isInside(cursor) && level.isLoaded(cursor) && level.getBlockState(cursor).getBlock() instanceof MailboxBlock) {
                        record.mailboxPos = cursor.immutable();
                        data(server).setDirty();
                        return;
                    }
                }
            }
        }
        for (Placement placement : mailboxSpots(level, info)) {
            if (!area.isInside(placement.pos()) || !level.isLoaded(placement.pos())) {
                continue;
            }
            BlockState current = level.getBlockState(placement.pos());
            boolean free = current.isAir() || current.canBeReplaced() || current.getBlock() instanceof FenceBlock;
            if (free && level.getBlockState(placement.pos().below()).isFaceSturdy(level, placement.pos().below(), Direction.UP)) {
                MailboxBlock mailbox = info.kind() == PropertyKind.HOUSE ? LCBlocks.MAILBOX.get() : LCBlocks.CITY_MAILBOX.get();
                level.setBlock(placement.pos(), mailbox.defaultBlockState()
                        .setValue(MailboxBlock.FACING, placement.facing()), 3);
                record.mailboxPos = placement.pos().immutable();
                data(server).setDirty();
                return;
            }
        }
        MAILBOX_TRIED.add(record.id());
    }

    private record Placement(BlockPos pos, Direction facing) {
    }

    /** Candidate mailbox spots: by the garden gate of a house, otherwise beside the entrance inside. */
    private static List<Placement> mailboxSpots(Level level, PropertyInfo info) {
        List<Placement> spots = new ArrayList<>();
        BlockPos entrance = info.entrance();
        if (info.kind() == PropertyKind.HOUSE) {
            Direction out = info.plot().facing();
            BlockPos gate = entrance;
            for (int i = 0; i < 64 && info.plot().contains(gate.relative(out).getX(), gate.relative(out).getZ()); i++) {
                gate = gate.relative(out);
            }
            spots.add(new Placement(gate.relative(out.getClockWise()), out));
            spots.add(new Placement(gate.relative(out.getCounterClockWise()), out));
        }
        Direction door = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(entrance.relative(direction)).getBlock() instanceof DoorBlock) {
                door = direction;
                break;
            }
        }
        if (door == null) {
            door = info.plot().facing();
        }
        Direction cw = door.getClockWise();
        Direction ccw = door.getCounterClockWise();
        spots.add(new Placement(entrance.relative(cw), ccw));
        spots.add(new Placement(entrance.relative(ccw), cw));
        spots.add(new Placement(entrance.relative(door.getOpposite()).relative(cw), ccw));
        spots.add(new Placement(entrance.relative(door.getOpposite()).relative(ccw), cw));
        spots.add(new Placement(entrance.relative(cw, 2), ccw));
        spots.add(new Placement(entrance.relative(ccw, 2), cw));
        return spots;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** Transaction detail: the property kind, shown by the ATM history. */
    private static String kindDetail(PropertyInfo info) {
        return info.kind().name().toLowerCase(Locale.ROOT);
    }

    private static long saturatedMultiply(long a, long b) {
        long high = Math.multiplyHigh(a, b);
        long low = a * b;
        return high != 0 || low < 0 ? Money.MAX_AMOUNT : Math.min(low, Money.MAX_AMOUNT);
    }

    private static void feedback(ServerPlayer player, Component message, boolean success) {
        LCNetwork.sendToPlayer(player, new FeedbackPayload(message, success));
    }

    /** A chat line now, or at the next login. */
    private static void notify(MinecraftServer server, UUID player, Component message) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null) {
            online.sendSystemMessage(message.copy().withStyle(ChatFormatting.YELLOW));
        } else {
            data(server).addNotice(player, message);
        }
    }

    private static void notifyRoommates(MinecraftServer server, PropertyRecord record, Component message) {
        for (UUID mate : new ArrayList<>(record.roommates.keySet())) {
            notify(server, mate, message);
        }
    }

    private static void refreshOwner(MinecraftServer server, PropertyRecord record) {
        ServerPlayer owner = server.getPlayerList().getPlayer(record.owner());
        if (owner != null) {
            refresh(owner);
        }
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % DAY_CHECK_INTERVAL != 0) {
            return;
        }
        PropertySavedData data = data(server);
        if (data.all().isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            processRent(player, false);
        }
        checkOverdue(server, data, GameCalendar.day(server));
        for (PropertyRecord record : new ArrayList<>(data.all())) {
            ensureMailbox(server, record);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PropertySavedData data = data(player.server);
        String name = player.getGameProfile().getName();
        for (PropertyRecord record : data.all()) {
            if (record.owner().equals(player.getUUID()) && !record.ownerName().equals(name)) {
                record.ownerName = name;
                data.setDirty();
            }
            if (record.roommates.containsKey(player.getUUID()) && !name.equals(record.roommates.get(player.getUUID()))) {
                record.roommates.put(player.getUUID(), name);
                data.setDirty();
            }
        }
        for (Component notice : data.takeNotices(player.getUUID())) {
            player.sendSystemMessage(notice.copy().withStyle(ChatFormatting.YELLOW));
        }
        List<ItemStack> returned = data.takeReturned(player.getUUID());
        if (!returned.isEmpty()) {
            int count = 0;
            for (ItemStack stack : returned) {
                count += stack.getCount();
                player.getInventory().placeItemBackInInventory(stack);
            }
            player.sendSystemMessage(Component.translatable(LCLang.PROPERTY_BELONGINGS_LOGIN, count).withStyle(ChatFormatting.YELLOW));
        }
        processRent(player, true);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        SESSIONS.remove(id);
        if (event.getEntity() instanceof ServerPlayer player) {
            for (PropertyRecord record : data(player.server).all()) {
                if (record.offer != null && (record.owner().equals(id) || record.offer.buyer().equals(id))) {
                    record.offer = null;
                }
            }
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        MAILBOX_TRIED.clear();
        PropertyCatalog.clear();
    }
}
