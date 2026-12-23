package dev.livingcities.business;

import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.BusinessActionPayload;
import dev.livingcities.network.s2c.BusinessStatePayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyId;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.shop.ShopDefinition;
import dev.livingcities.shop.ShopOffer;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Businesses run by players (Stage 9). A business exists for every BUSINESS property somebody owns or rents; it is
 * created the first time it is needed and follows the property: when the property is given up it closes, when it
 * changes hands the old owner is paid out and the new owner starts fresh with the shop's staff and stock.
 * <p>
 * The counter of a running shop sells from the business stock at the business prices and the money goes to the
 * business account ({@link #counterBusiness}). Once per game day {@link BusinessEconomy} works out the day: customers,
 * sales, wages, restocking, taxes, events and payouts. Server thread only.
 */
public final class BusinessService {
    /** How often presence is counted and open screens are refreshed, in ticks. */
    private static final int PRESENCE_INTERVAL = 100;
    /** How often day changes are checked, in ticks. */
    private static final int DAY_CHECK_INTERVAL = 200;
    private static final long MAX_WAGE = 100_000_000L;

    /** Players with the business screen open and the business they look at. */
    private static final Map<UUID, PropertyId> VIEWERS = new HashMap<>();

    private BusinessService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(BusinessService::onServerTick);
        bus.addListener(BusinessService::onLogin);
        bus.addListener(BusinessService::onLogout);
        bus.addListener(BusinessService::onServerStopped);
    }

    public static BusinessSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BusinessSavedData.FACTORY, BusinessSavedData.NAME);
    }

    // ------------------------------------------------------------------------------------------------ lookups

    /**
     * The business of a property, created if somebody holds the property and it is a business; {@code null} otherwise.
     * Also catches up with a change of owner (sale to another player).
     */
    @Nullable
    public static BusinessRecord business(MinecraftServer server, PropertyId id) {
        BusinessSavedData data = data(server);
        PropertyRecord property = PropertyService.data(server).get(id);
        PropertyInfo info = PropertyCatalog.get(server, id);
        BusinessRecord record = data.get(id);
        if (property == null || info == null || info.kind() != PropertyKind.BUSINESS || BusinessType.of(info) == null) {
            if (record != null) {
                close(server, record, info);
            }
            return null;
        }
        if (record == null) {
            record = create(server, property, info);
            data.put(record);
        } else if (!record.owner.equals(property.owner())) {
            changeOwner(server, record, property, info);
        }
        return record;
    }

    /** The business run on the plot of a shop counter selling {@code shopId}, if any. */
    @Nullable
    public static BusinessRecord counterBusiness(ServerLevel level, BlockPos pos, @Nullable ResourceLocation shopId) {
        if (shopId == null) {
            return null;
        }
        Optional<PropertyInfo> info = PropertyCatalog.at(level, pos);
        if (info.isEmpty() || info.get().kind() != PropertyKind.BUSINESS || info.get().unit() != null
                || info.get().plot().shop().filter(shopId::equals).isEmpty()) {
            return null;
        }
        if (PropertyService.data(level.getServer()).get(info.get().id()) == null) {
            return null;
        }
        return business(level.getServer(), info.get().id());
    }

    /** Every business in which the player is owner, co-owner or employee. */
    public static List<BusinessRecord> of(MinecraftServer server, UUID player) {
        List<BusinessRecord> list = new ArrayList<>();
        // Create missing records for business properties the player holds.
        for (PropertyRecord property : PropertyService.data(server).of(player)) {
            if (property.owner().equals(player)) {
                business(server, property.id());
            }
        }
        for (BusinessRecord record : new ArrayList<>(data(server).all())) {
            if (record.role(player) != null && business(server, record.id()) == record) {
                list.add(record);
            }
        }
        return list;
    }

    /** Whether the player is a co-owner or employee of the business on that property (they may enter and use it). */
    public static boolean isStaff(MinecraftServer server, PropertyId id, UUID player) {
        BusinessRecord record = data(server).get(id);
        return record != null && (record.coOwners.containsKey(player) || record.employees.containsKey(player));
    }

    /** The shop definition sold by a business, or empty for offices and plots without a counter. */
    public static Optional<ShopDefinition> definition(MinecraftServer server, PropertyInfo info) {
        BusinessType type = BusinessType.of(info);
        if (type == null || !type.sellsGoods() || info.plot().shop().isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation id = info.plot().shop().get();
        return server.registryAccess().registry(LCDatapackRegistries.SHOP).map(registry -> registry.get(id));
    }

    // ------------------------------------------------------------------------------------------------ lifecycle

    private static BusinessRecord create(MinecraftServer server, PropertyRecord property, PropertyInfo info) {
        BusinessRecord record = new BusinessRecord(info.id(), property.owner(), property.ownerName());
        long today = GameCalendar.day(server);
        record.createdDay = today;
        record.lastProcessedDay = today;
        record.payoutPercent = LCGameplayConfig.BUSINESS.defaultPayoutPercent.get();
        RandomSource random = RandomSource.create(info.id().toString().hashCode() * 31L + today);
        record.staff.add(newStaff(random, 3).hired(today));
        definition(server, info).ifPresent(definition -> {
            List<ShopOffer> offers = definition.offers();
            record.resize(offers.size());
            for (int i = 0; i < offers.size(); i++) {
                record.stock[i] = offers.get(i).isSold() ? offers.get(i).maxStock() / 2 : 0;
            }
        });
        if (BusinessType.of(info) == BusinessType.OFFICE) {
            record.resize(1);
        }
        return record;
    }

    /** The property was sold to another player: settle with the old owner, keep staff and stock. */
    private static void changeOwner(MinecraftServer server, BusinessRecord record, PropertyRecord property, PropertyInfo info) {
        UUID old = record.owner;
        if (record.balance > 0) {
            pay(server, old, record.balance, TransactionType.BUSINESS_WITHDRAWAL,
                    Component.translatable(LCLang.BUSINESS_BALANCE_RETURNED, info.label(), money(server, old, record.balance)));
        }
        for (UUID person : record.people()) {
            if (!person.equals(old)) {
                PropertyService.notifyPlayer(server, person, Component.translatable(LCLang.BUSINESS_SOLD, info.label()));
            }
        }
        record.owner = property.owner();
        record.ownerName = property.ownerName();
        record.coOwners.clear();
        record.employees.clear();
        record.invites.clear();
        record.history.clear();
        record.balance = 0L;
        record.negativeDays = 0;
        record.payoutPercent = LCGameplayConfig.BUSINESS.defaultPayoutPercent.get();
        record.resetToday();
        record.lastProcessedDay = GameCalendar.day(server);
        data(server).setDirty();
    }

    /** Hook of {@code PropertyService.vacate}: the business closes and its account goes back to the owner. */
    public static void onVacate(MinecraftServer server, PropertyRecord property, PropertyInfo info) {
        BusinessRecord record = data(server).get(property.id());
        if (record != null) {
            close(server, record, info);
        }
    }

    private static void close(MinecraftServer server, BusinessRecord record, @Nullable PropertyInfo info) {
        data(server).remove(record.id());
        Component label = info == null ? Component.literal(record.id().toString()) : info.label();
        if (record.balance > 0) {
            pay(server, record.owner, record.balance, TransactionType.BUSINESS_WITHDRAWAL,
                    Component.translatable(LCLang.BUSINESS_BALANCE_RETURNED, label, money(server, record.owner, record.balance)));
        }
        for (UUID person : record.people()) {
            PropertyService.notifyPlayer(server, person, Component.translatable(LCLang.BUSINESS_CLOSED, label));
        }
        VIEWERS.values().removeIf(record.id()::equals);
    }

    // ------------------------------------------------------------------------------------------------ staff

    /** A random applicant (or the first employee with a fixed skill when {@code skill > 0}). */
    static BusinessRecord.StaffMember newStaff(RandomSource random, int skill) {
        int level = skill > 0 ? skill : switch (random.nextInt(10)) {
            case 0, 1 -> 1;
            case 2, 3, 4 -> 2;
            case 5, 6, 7 -> 3;
            case 8 -> 4;
            default -> 5;
        };
        LCGameplayConfig.Business config = LCGameplayConfig.BUSINESS;
        long base = config.staffWageBase.get() + config.staffWagePerSkill.get() * level;
        long wage = Math.max(0L, Math.round(base * (0.85D + random.nextDouble() * 0.3D) / 10.0D) * 10L);
        Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        return new BusinessRecord.StaffMember(CitizenName.random(random).pack(), gender, level, wage, -1L);
    }

    /** Today's applicants (the same list all day; hired ones are left out). */
    public static List<BusinessRecord.StaffMember> candidates(MinecraftServer server, BusinessRecord record) {
        long today = GameCalendar.day(server);
        RandomSource random = RandomSource.create(record.id().toString().hashCode() * 7919L + today * 104_729L);
        List<BusinessRecord.StaffMember> list = new ArrayList<>();
        int count = LCGameplayConfig.BUSINESS.candidatesPerDay.get();
        for (int i = 0; i < count; i++) {
            BusinessRecord.StaffMember candidate = newStaff(random, 0);
            if (record.staff.stream().noneMatch(member -> member.name() == candidate.name())) {
                list.add(candidate);
            }
        }
        return list;
    }

    public static String staffName(MinecraftServer server, BusinessRecord.StaffMember member, String language) {
        return CitizenNames.resolve(server.registryAccess(), member.citizenName(), member.gender(), language);
    }

    // ------------------------------------------------------------------------------------------------ counter

    /** Price of one lot at the business price. */
    public static long unitPrice(ShopOffer offer, int percent) {
        return Math.max(1L, Math.round(offer.buyPrice() * percent / 100.0D));
    }

    public static void setStock(MinecraftServer server, BusinessRecord record, int index, int value) {
        if (index >= 0) {
            if (index >= record.stock.length) {
                record.resize(index + 1);
            }
            record.stock[index] = Math.max(0, value);
            data(server).setDirty();
        }
    }

    /** A sale at the counter (player or walking citizen): the money goes to the business account. */
    public static void recordSale(MinecraftServer server, BusinessRecord record, long amount) {
        record.balance = Math.min(Money.MAX_AMOUNT, record.balance + amount);
        record.todayRevenue += amount;
        record.todaySales++;
        data(server).setDirty();
    }

    /** Whether the business account can buy goods from a player for that much. */
    public static boolean canAfford(BusinessRecord record, long amount) {
        return record.balance >= amount;
    }

    /** The business bought goods from a player at the counter. */
    public static void recordPurchase(MinecraftServer server, BusinessRecord record, long amount) {
        record.balance -= amount;
        record.todayStockCost += amount;
        data(server).setDirty();
    }

    /** Whether the counter serves customers: somebody works there (hired citizens or a partner/employee). */
    public static boolean counterOpen(BusinessRecord record, UUID visitor) {
        return !record.staff.isEmpty() || record.role(visitor) != null;
    }

    /**
     * Sneak + right-click on the counter of one's own business opens the business screen instead of grabbing goods.
     *
     * @return whether the click was handled
     */
    public static boolean openFromCounter(ServerPlayer player, BlockPos pos, @Nullable ResourceLocation shopId) {
        BusinessRecord record = counterBusiness(player.serverLevel(), pos, shopId);
        if (record == null || record.role(player.getUUID()) == null) {
            return false;
        }
        open(player, record.id());
        return true;
    }

    // ------------------------------------------------------------------------------------------------ screen

    /** Opens (or refreshes) the business screen showing the business, or the first one of the player. */
    public static void open(ServerPlayer player, @Nullable PropertyId focus) {
        VIEWERS.put(player.getUUID(), focus == null ? PropertyId.parse("") : focus);
        send(player, true);
    }

    private static void send(ServerPlayer player, boolean open) {
        MinecraftServer server = player.server;
        UUID uuid = player.getUUID();
        String language = CitizenNames.languageOf(player);
        List<BusinessRecord> mine = of(server, uuid);
        PropertyId focus = VIEWERS.get(uuid);
        BusinessRecord selected = mine.stream().filter(record -> record.id().equals(focus)).findFirst()
                .orElse(mine.isEmpty() ? null : mine.get(0));
        if (selected != null) {
            VIEWERS.put(uuid, selected.id());
        }
        List<BusinessStatePayload.Entry> entries = new ArrayList<>();
        for (BusinessRecord record : mine) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            BusinessType type = info == null ? BusinessType.SHOP : BusinessType.of(info);
            entries.add(new BusinessStatePayload.Entry(record.id().toString(), label(server, record.id(), language),
                    (type == null ? BusinessType.SHOP : type).ordinal(), record.role(uuid).ordinal()));
        }
        List<BusinessStatePayload.Invitation> invitations = new ArrayList<>();
        for (BusinessRecord record : data(server).all()) {
            BusinessRecord.Invite invite = record.invites.get(uuid);
            if (invite != null) {
                invitations.add(new BusinessStatePayload.Invitation(record.id().toString(), label(server, record.id(), language),
                        invite.fromName(), invite.role().ordinal(), invite.wage()));
            }
        }
        Optional<BusinessStatePayload.Detail> detail = selected == null ? Optional.empty()
                : Optional.ofNullable(detail(server, selected, uuid, language));
        LCGameplayConfig.Business config = LCGameplayConfig.BUSINESS;
        BusinessStatePayload.Limits limits = new BusinessStatePayload.Limits(config.maxStaff.get(), config.maxPartners.get(),
                config.minPricePercent.get(), config.maxPricePercent.get(), config.wholesalePercent.get(), config.taxPercent.get(),
                config.licenseFee.get(), config.workMinutes.get(), config.bankruptcyDays.get());
        LCNetwork.sendToPlayer(player, new BusinessStatePayload(open, entries, invitations, detail, limits));
    }

    private static Component label(MinecraftServer server, PropertyId id, String language) {
        PropertyInfo info = PropertyCatalog.get(server, id);
        return info == null ? Component.literal(id.toString()) : info.labelWithCity(language);
    }

    @Nullable
    static BusinessStatePayload.Detail detail(MinecraftServer server, BusinessRecord record, UUID viewer, String language) {
        PropertyInfo info = PropertyCatalog.get(server, record.id());
        if (info == null) {
            return null;
        }
        BusinessType type = BusinessType.of(info);
        BusinessRole role = record.role(viewer);
        if (type == null || role == null) {
            return null;
        }
        long today = GameCalendar.day(server);
        List<BusinessStatePayload.Staff> staff = new ArrayList<>();
        long wages = 0L;
        for (BusinessRecord.StaffMember member : record.staff) {
            staff.add(new BusinessStatePayload.Staff(staffName(server, member, language), member.skill(), member.wage(),
                    (int) Math.max(0L, today - member.hiredDay())));
            wages += member.wage();
        }
        List<BusinessStatePayload.Staff> candidates = new ArrayList<>();
        if (role.manages()) {
            for (BusinessRecord.StaffMember member : candidates(server, record)) {
                candidates.add(new BusinessStatePayload.Staff(staffName(server, member, language), member.skill(), member.wage(), 0));
            }
        }
        List<BusinessStatePayload.Person> people = new ArrayList<>();
        int workTicks = workTicks();
        record.coOwners.forEach((uuid, name) -> people.add(new BusinessStatePayload.Person(uuid.toString(), name,
                BusinessRole.CO_OWNER.ordinal(), 0L, server.getPlayerList().getPlayer(uuid) != null,
                record.presenceTicks(uuid) / 1200, 0)));
        record.employees.forEach((uuid, employee) -> people.add(new BusinessStatePayload.Person(uuid.toString(), employee.name,
                BusinessRole.EMPLOYEE.ordinal(), employee.wage, server.getPlayerList().getPlayer(uuid) != null,
                record.presenceTicks(uuid) / 1200, employee.daysWorked)));
        record.invites.forEach((uuid, invite) -> people.add(new BusinessStatePayload.Person(uuid.toString(), invite.name(),
                invite.role().ordinal(), invite.wage(), server.getPlayerList().getPlayer(uuid) != null, -1, 0)));
        List<BusinessStatePayload.Offer> offers = new ArrayList<>();
        Optional<ShopDefinition> definition = definition(server, info);
        if (definition.isPresent()) {
            List<ShopOffer> list = definition.get().offers();
            record.resize(list.size());
            for (int i = 0; i < list.size(); i++) {
                ShopOffer offer = list.get(i);
                offers.add(new BusinessStatePayload.Offer(offer.lot(), record.stock(i), offer.maxStock(),
                        offer.isSold() ? offer.buyPrice() : 0L, offer.isBought() ? offer.sellPrice() : 0L, record.price(i), offer.isSold()));
            }
        }
        List<BusinessStatePayload.Report> history = new ArrayList<>();
        for (BusinessRecord.DayReport r : record.history) {
            history.add(new BusinessStatePayload.Report(r.day(), r.revenue(), r.otherIncome(), r.wages(), r.stockCost(), r.taxes(),
                    r.losses(), r.payouts(), r.event().ordinal(), r.customers(), r.sales(), r.missed()));
        }
        List<String> invitable = new ArrayList<>();
        if (role == BusinessRole.OWNER) {
            for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                if (record.role(online.getUUID()) == null && !record.invites.containsKey(online.getUUID())) {
                    invitable.add(online.getGameProfile().getName());
                }
            }
        }
        boolean open = !record.staff.isEmpty() || record.people().stream().anyMatch(uuid -> record.presenceTicks(uuid) > 0
                && server.getPlayerList().getPlayer(uuid) != null);
        return new BusinessStatePayload.Detail(record.id().toString(), info.labelWithCity(language), type.ordinal(), role.ordinal(),
                record.ownerName, record.balance, record.payoutPercent, record.autoRestock, open, record.todayRevenue,
                record.todaySales, record.presenceTicks(viewer) / 1200, record.negativeDays, wages, staff, candidates,
                people, offers, record.price(0), LCGameplayConfig.BUSINESS.officeFee.get(), history, invitable);
    }

    /** Ticks inside the business needed in one day to count as working there. */
    static int workTicks() {
        return LCGameplayConfig.BUSINESS.workMinutes.get() * 1200;
    }

    /** Sends fresh state to everybody looking at this business. */
    static void refreshViewers(MinecraftServer server, BusinessRecord record) {
        for (UUID uuid : record.people()) {
            if (VIEWERS.containsKey(uuid)) {
                ServerPlayer online = server.getPlayerList().getPlayer(uuid);
                if (online != null) {
                    send(online, false);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer player, BusinessActionPayload payload) {
        MinecraftServer server = player.server;
        BusinessActionPayload.Action action = payload.action();
        PropertyId id = payload.business().isEmpty() ? null : PropertyId.parse(payload.business());
        switch (action) {
            case CLOSE -> {
                VIEWERS.remove(player.getUUID());
                return;
            }
            case OPEN -> {
                open(player, id);
                return;
            }
            case ACCEPT, DECLINE -> {
                OperationResult result = id == null ? null : answerInvite(player, id, action == BusinessActionPayload.Action.ACCEPT);
                finish(player, result, id == null ? null : data(server).get(id));
                return;
            }
            default -> {
            }
        }
        if (id == null) {
            return;
        }
        BusinessRecord record = business(server, id);
        BusinessRole role = record == null ? null : record.role(player.getUUID());
        if (record == null || role == null) {
            finish(player, OperationResult.fail(LCLang.BUSINESS_NOT_FOUND), null);
            return;
        }
        PropertyInfo info = PropertyCatalog.get(server, id);
        if (info == null) {
            return;
        }
        OperationResult result = switch (action) {
            case HIRE -> managers(role, () -> hire(server, record, payload.a(), player));
            case FIRE -> managers(role, () -> fire(server, record, payload.a(), player));
            case SET_PRICE -> managers(role, () -> setPrice(server, record, info, payload.a(), (int) payload.amount(), false));
            case SET_ALL_PRICES -> managers(role, () -> setPrice(server, record, info, -1, (int) payload.amount(), true));
            case ORDER -> managers(role, () -> order(server, record, info, payload.a(), player));
            case AUTO_RESTOCK -> managers(role, () -> {
                record.autoRestock = payload.a() != 0;
                data(server).setDirty();
                return OperationResult.ok(record.autoRestock ? LCLang.BUSINESS_AUTO_ON : LCLang.BUSINESS_AUTO_OFF);
            });
            case DEPOSIT -> managers(role, () -> deposit(server, record, player, payload.amount()));
            case WITHDRAW -> owner(role, () -> withdraw(server, record, player, payload.amount()));
            case PAYOUT_PERCENT -> owner(role, () -> {
                record.payoutPercent = Math.clamp(payload.a(), 0, 100);
                data(server).setDirty();
                return OperationResult.ok(LCLang.BUSINESS_PAYOUT_SET, record.payoutPercent);
            });
            case INVITE -> owner(role, () -> invite(server, record, info, player, payload.target(), BusinessRole.byOrdinal(payload.a()),
                    payload.amount()));
            case SET_WAGE -> owner(role, () -> setWage(server, record, payload.target(), payload.amount(), player));
            case REMOVE_PERSON -> owner(role, () -> removePerson(server, record, info, payload.target()));
            case LEAVE -> leave(server, record, info, player, role);
            default -> null;
        };
        finish(player, result, record);
    }

    private interface Action {
        OperationResult run();
    }

    private static OperationResult managers(BusinessRole role, Action action) {
        return role.manages() ? action.run() : OperationResult.fail(LCLang.BUSINESS_MANAGERS_ONLY);
    }

    private static OperationResult owner(BusinessRole role, Action action) {
        return role == BusinessRole.OWNER ? action.run() : OperationResult.fail(LCLang.BUSINESS_OWNER_ONLY);
    }

    private static void finish(ServerPlayer player, @Nullable OperationResult result, @Nullable BusinessRecord record) {
        if (result != null) {
            LCNetwork.sendToPlayer(player, FeedbackPayload.of(result));
        }
        if (record != null) {
            refreshViewers(player.server, record);
        }
        if (VIEWERS.containsKey(player.getUUID())) {
            send(player, false);
        }
    }

    private static OperationResult hire(MinecraftServer server, BusinessRecord record, int index, ServerPlayer player) {
        if (record.staff.size() >= LCGameplayConfig.BUSINESS.maxStaff.get()) {
            return OperationResult.fail(LCLang.BUSINESS_STAFF_FULL, LCGameplayConfig.BUSINESS.maxStaff.get());
        }
        List<BusinessRecord.StaffMember> candidates = candidates(server, record);
        if (index < 0 || index >= candidates.size()) {
            return OperationResult.fail(LCLang.BUSINESS_CANDIDATE_GONE);
        }
        BusinessRecord.StaffMember hired = candidates.get(index).hired(GameCalendar.day(server));
        record.staff.add(hired);
        data(server).setDirty();
        return OperationResult.ok(LCLang.BUSINESS_HIRED, staffName(server, hired, CitizenNames.languageOf(player)),
                Money.text(hired.wage(), player));
    }

    private static OperationResult fire(MinecraftServer server, BusinessRecord record, int index, ServerPlayer player) {
        if (index < 0 || index >= record.staff.size()) {
            return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
        }
        BusinessRecord.StaffMember member = record.staff.remove(index);
        record.balance -= member.wage();
        record.todayWages += member.wage();
        data(server).setDirty();
        return OperationResult.ok(LCLang.BUSINESS_FIRED, staffName(server, member, CitizenNames.languageOf(player)),
                Money.text(member.wage(), player));
    }

    private static OperationResult setPrice(MinecraftServer server, BusinessRecord record, PropertyInfo info, int index, int percent,
                                            boolean all) {
        LCGameplayConfig.Business config = LCGameplayConfig.BUSINESS;
        int price = Math.clamp(percent, config.minPricePercent.get(), config.maxPricePercent.get());
        int offers = definition(server, info).map(definition -> definition.offers().size()).orElse(1);
        record.resize(offers);
        if (all) {
            java.util.Arrays.fill(record.prices, price);
        } else {
            if (index < 0 || index >= offers) {
                return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
            }
            record.prices[index] = price;
        }
        data(server).setDirty();
        return OperationResult.ok(LCLang.BUSINESS_PRICE_SET, price);
    }

    /** Fills one sold offer (or all with {@code index < 0}) up to its maximum stock at the wholesale price. */
    private static OperationResult order(MinecraftServer server, BusinessRecord record, PropertyInfo info, int index, ServerPlayer player) {
        Optional<ShopDefinition> definition = definition(server, info);
        if (definition.isEmpty()) {
            return OperationResult.fail(LCLang.BUSINESS_NO_GOODS);
        }
        List<ShopOffer> offers = definition.get().offers();
        record.resize(offers.size());
        long spent = 0L;
        int lots = 0;
        boolean shortOfMoney = false;
        for (int i = 0; i < offers.size(); i++) {
            if ((index >= 0 && i != index) || !offers.get(i).isSold()) {
                continue;
            }
            int need = offers.get(i).maxStock() - record.stock[i];
            long cost = wholesale(offers.get(i));
            if (need <= 0) {
                continue;
            }
            int affordable = cost <= 0 ? need : (int) Math.min(need, Math.max(0L, record.balance) / cost);
            if (affordable < need) {
                shortOfMoney = true;
            }
            record.stock[i] += affordable;
            record.balance -= cost * affordable;
            record.todayStockCost += cost * affordable;
            spent += cost * affordable;
            lots += affordable;
        }
        data(server).setDirty();
        if (lots == 0) {
            return OperationResult.fail(shortOfMoney ? LCLang.BUSINESS_ACCOUNT_EMPTY : LCLang.BUSINESS_STOCK_FULL);
        }
        return OperationResult.ok(shortOfMoney ? LCLang.BUSINESS_ORDERED_PART : LCLang.BUSINESS_ORDERED, lots, Money.text(spent, player));
    }

    /** Wholesale price of one lot. */
    static long wholesale(ShopOffer offer) {
        return Math.max(1L, Math.round(offer.buyPrice() * LCGameplayConfig.BUSINESS.wholesalePercent.get() / 100.0D));
    }

    private static OperationResult deposit(MinecraftServer server, BusinessRecord record, ServerPlayer player, long amount) {
        if (amount <= 0 || amount > Money.MAX_AMOUNT || record.balance + amount > Money.MAX_AMOUNT) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        if (!BankService.charge(player, amount, TransactionType.BUSINESS_DEPOSIT, record.id().toString())) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        record.balance += amount;
        data(server).setDirty();
        return OperationResult.ok(LCLang.BUSINESS_DEPOSITED, Money.text(amount, player));
    }

    private static OperationResult withdraw(MinecraftServer server, BusinessRecord record, ServerPlayer player, long amount) {
        if (amount <= 0 || amount > record.balance) {
            return OperationResult.fail(record.balance <= 0 ? LCLang.BUSINESS_ACCOUNT_EMPTY : LCLang.BANK_INVALID_AMOUNT);
        }
        if (!BankService.credit(player, amount, TransactionType.BUSINESS_WITHDRAWAL, record.id().toString())) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        record.balance -= amount;
        data(server).setDirty();
        return OperationResult.ok(LCLang.BUSINESS_WITHDRAWN, Money.text(amount, player));
    }

    private static OperationResult invite(MinecraftServer server, BusinessRecord record, PropertyInfo info, ServerPlayer owner,
                                          String name, BusinessRole role, long wage) {
        ServerPlayer target = server.getPlayerList().getPlayerByName(name);
        if (target == null) {
            return OperationResult.fail(LCLang.BUSINESS_PLAYER_OFFLINE, name);
        }
        if (role == BusinessRole.OWNER) {
            return null;
        }
        UUID uuid = target.getUUID();
        if (record.role(uuid) != null) {
            return OperationResult.fail(LCLang.BUSINESS_ALREADY_MEMBER, target.getGameProfile().getName());
        }
        if (record.coOwners.size() + record.employees.size() + record.invites.size() >= LCGameplayConfig.BUSINESS.maxPartners.get()) {
            return OperationResult.fail(LCLang.BUSINESS_PARTNERS_FULL, LCGameplayConfig.BUSINESS.maxPartners.get());
        }
        long pay = role == BusinessRole.EMPLOYEE ? Math.clamp(wage, 0L, MAX_WAGE) : 0L;
        record.invites.put(uuid, new BusinessRecord.Invite(target.getGameProfile().getName(), role, pay, owner.getGameProfile().getName()));
        data(server).setDirty();
        Component message = role == BusinessRole.EMPLOYEE
                ? Component.translatable(LCLang.BUSINESS_INVITED_EMPLOYEE, owner.getDisplayName(), info.label(), Money.text(pay, target))
                : Component.translatable(LCLang.BUSINESS_INVITED_CO_OWNER, owner.getDisplayName(), info.label());
        target.sendSystemMessage(message.copy().withStyle(ChatFormatting.GOLD));
        LCNetwork.sendToPlayer(target, new ToastPayload(Component.translatable(LCLang.BUSINESS_TOAST_INVITE), info.label()));
        if (VIEWERS.containsKey(uuid)) {
            send(target, false);
        }
        return OperationResult.ok(LCLang.BUSINESS_INVITE_SENT, target.getGameProfile().getName());
    }

    @Nullable
    private static OperationResult answerInvite(ServerPlayer player, PropertyId id, boolean accept) {
        MinecraftServer server = player.server;
        BusinessRecord record = business(server, id);
        BusinessRecord.Invite invite = record == null ? null : record.invites.remove(player.getUUID());
        if (invite == null) {
            return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
        }
        data(server).setDirty();
        PropertyInfo info = PropertyCatalog.get(server, id);
        Component label = info == null ? Component.literal(id.toString()) : info.label();
        String name = player.getGameProfile().getName();
        if (!accept) {
            PropertyService.notifyPlayer(server, record.owner, Component.translatable(LCLang.BUSINESS_INVITE_DECLINED, name, label));
            return OperationResult.ok(LCLang.BUSINESS_DECLINED);
        }
        if (invite.role() == BusinessRole.CO_OWNER) {
            record.coOwners.put(player.getUUID(), name);
        } else {
            record.employees.put(player.getUUID(), new BusinessRecord.Employee(name, invite.wage()));
        }
        VIEWERS.put(player.getUUID(), id);
        PropertyService.notifyPlayer(server, record.owner, Component.translatable(LCLang.BUSINESS_INVITE_ACCEPTED, name, label,
                invite.role().component()));
        return OperationResult.ok(LCLang.BUSINESS_JOINED, label, invite.role().component());
    }

    @Nullable
    private static UUID uuid(String text) {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static OperationResult setWage(MinecraftServer server, BusinessRecord record, String target, long wage, ServerPlayer owner) {
        UUID uuid = uuid(target);
        BusinessRecord.Employee employee = uuid == null ? null : record.employees.get(uuid);
        if (employee == null) {
            return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
        }
        employee.wage = Math.clamp(wage, 0L, MAX_WAGE);
        data(server).setDirty();
        PropertyService.notifyPlayer(server, uuid, Component.translatable(LCLang.BUSINESS_WAGE_CHANGED,
                money(server, uuid, employee.wage)));
        return OperationResult.ok(LCLang.BUSINESS_WAGE_SET, employee.name, Money.text(employee.wage, owner));
    }

    private static OperationResult removePerson(MinecraftServer server, BusinessRecord record, PropertyInfo info, String target) {
        UUID uuid = uuid(target);
        if (uuid == null) {
            return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
        }
        String name;
        if (record.coOwners.containsKey(uuid)) {
            name = record.coOwners.remove(uuid);
        } else if (record.employees.containsKey(uuid)) {
            name = record.employees.remove(uuid).name;
        } else if (record.invites.containsKey(uuid)) {
            name = record.invites.remove(uuid).name();
        } else {
            return OperationResult.fail(LCLang.BUSINESS_NOT_FOUND);
        }
        record.presence.remove(uuid);
        VIEWERS.remove(uuid, record.id());
        data(server).setDirty();
        PropertyService.notifyPlayer(server, uuid, Component.translatable(LCLang.BUSINESS_REMOVED, info.label()));
        return OperationResult.ok(LCLang.BUSINESS_PERSON_REMOVED, name);
    }

    private static OperationResult leave(MinecraftServer server, BusinessRecord record, PropertyInfo info, ServerPlayer player,
                                         BusinessRole role) {
        if (role == BusinessRole.OWNER) {
            return OperationResult.fail(LCLang.BUSINESS_OWNER_CANNOT_LEAVE);
        }
        record.coOwners.remove(player.getUUID());
        record.employees.remove(player.getUUID());
        record.presence.remove(player.getUUID());
        VIEWERS.put(player.getUUID(), PropertyId.parse(""));
        data(server).setDirty();
        PropertyService.notifyPlayer(server, record.owner, Component.translatable(LCLang.BUSINESS_PERSON_LEFT,
                player.getGameProfile().getName(), info.label()));
        return OperationResult.ok(LCLang.BUSINESS_LEFT, info.label());
    }

    // ------------------------------------------------------------------------------------------------ money

    /** Formats money for a player who may be offline (then in English style). */
    static Component money(MinecraftServer server, UUID player, long cents) {
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        return online != null ? Money.text(cents, online) : Money.text(cents, Money.Style.EN);
    }

    /**
     * Pays a player: straight into the bank account if online, otherwise kept until the next login. The message is
     * shown now or with the login summary.
     */
    static void pay(MinecraftServer server, UUID player, long amount, TransactionType type, @Nullable Component message) {
        if (amount <= 0) {
            return;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online != null && BankService.credit(online, amount, type, "")) {
            if (message != null) {
                online.sendSystemMessage(message.copy().withStyle(ChatFormatting.GREEN));
            }
            return;
        }
        data(server).addPending(player, amount);
        if (message != null) {
            PropertyService.notifyPlayer(server, player, message);
        }
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % PRESENCE_INTERVAL == 0) {
            countPresence(server);
        }
        if (tick % DAY_CHECK_INTERVAL == 0) {
            processDays(server);
        }
    }

    private static void countPresence(MinecraftServer server) {
        BusinessSavedData data = data(server);
        if (data.all().isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Optional<PropertyInfo> here = PropertyCatalog.at(player.serverLevel(), player.blockPosition());
            if (here.isEmpty() || here.get().kind() != PropertyKind.BUSINESS) {
                continue;
            }
            BusinessRecord record = data.get(here.get().id());
            if (record != null && record.role(player.getUUID()) != null) {
                record.presence.merge(player.getUUID(), PRESENCE_INTERVAL, Integer::sum);
                data.setDirty();
            }
        }
        for (Map.Entry<UUID, PropertyId> viewer : new ArrayList<>(VIEWERS.entrySet())) {
            ServerPlayer online = server.getPlayerList().getPlayer(viewer.getKey());
            if (online != null && viewer.getValue() != null && data.get(viewer.getValue()) != null) {
                send(online, false);
            }
        }
    }

    /** Works off every finished business day (at most {@code maxCatchUpDays} at once). */
    public static void processDays(MinecraftServer server) {
        BusinessSavedData data = data(server);
        // A business opens as soon as its property is bought or rented.
        for (PropertyRecord property : new ArrayList<>(PropertyService.data(server).all())) {
            if (data.get(property.id()) == null) {
                business(server, property.id());
            }
        }
        if (data.all().isEmpty()) {
            return;
        }
        long today = GameCalendar.day(server);
        for (BusinessRecord record : new ArrayList<>(data.all())) {
            if (record.lastProcessedDay >= today) {
                continue;
            }
            if (business(server, record.id()) != record) {
                continue;
            }
            simulate(server, record, today - record.lastProcessedDay);
            record.lastProcessedDay = today;
            data.setDirty();
        }
    }

    /** Runs {@code days} business days now (days beyond the catch-up limit are skipped). */
    public static void simulate(MinecraftServer server, BusinessRecord record, long days) {
        PropertyInfo info = PropertyCatalog.get(server, record.id());
        if (info == null || days <= 0) {
            return;
        }
        int run = (int) Math.min(days, LCGameplayConfig.BUSINESS.maxCatchUpDays.get());
        long first = record.lastProcessedDay;
        BusinessEconomy.Summary summary = new BusinessEconomy.Summary();
        for (int i = 0; i < run; i++) {
            BusinessEconomy.day(server, record, info, first + i, i == 0, summary);
            record.resetToday();
        }
        BusinessEconomy.report(server, record, info, summary, run);
        data(server).setDirty();
        refreshViewers(server, record);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.server;
        BusinessSavedData data = data(server);
        String name = player.getGameProfile().getName();
        UUID uuid = player.getUUID();
        for (BusinessRecord record : data.all()) {
            if (record.coOwners.containsKey(uuid) && !name.equals(record.coOwners.get(uuid))) {
                record.coOwners.put(uuid, name);
                data.setDirty();
            }
            BusinessRecord.Employee employee = record.employees.get(uuid);
            if (employee != null && !name.equals(employee.name)) {
                employee.name = name;
                data.setDirty();
            }
            if (record.owner.equals(uuid) && !name.equals(record.ownerName)) {
                record.ownerName = name;
                data.setDirty();
            }
            if (record.invites.containsKey(uuid)) {
                player.sendSystemMessage(Component.translatable(LCLang.BUSINESS_INVITE_WAITING).withStyle(ChatFormatting.GOLD));
            }
        }
        BusinessSavedData.Pending pending = data.takePending(uuid);
        if (pending != null && pending.amount > 0) {
            if (BankService.credit(player, pending.amount, TransactionType.BUSINESS_PAYOUT, "")) {
                player.sendSystemMessage(Component.translatable(LCLang.BUSINESS_PENDING_PAID, Money.text(pending.amount, player),
                        pending.payments).withStyle(ChatFormatting.GREEN));
            } else {
                data.addPending(uuid, pending.amount);
            }
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        VIEWERS.remove(event.getEntity().getUUID());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        VIEWERS.clear();
    }

    /** Test helper for commands: forces the event of the next processed day. */
    public static void forceEvent(MinecraftServer server, BusinessRecord record, BusinessEvent event) {
        record.forcedEvent = event;
        data(server).setDirty();
    }

    /** Test helper for commands: sets how long the player was inside the business today, in ticks. */
    public static void setPresence(MinecraftServer server, BusinessRecord record, UUID player, int ticks) {
        record.presence.put(player, Math.max(0, ticks));
        data(server).setDirty();
        refreshViewers(server, record);
    }

    /** Test helper for commands: adds (or with a negative amount takes) money from the business account. */
    public static void adjustBalance(MinecraftServer server, BusinessRecord record, long amount) {
        record.balance = Math.clamp(record.balance + amount, -Money.MAX_AMOUNT, Money.MAX_AMOUNT);
        data(server).setDirty();
        refreshViewers(server, record);
    }

    /** All item stacks of the business stock, for the command listing. */
    public static List<ItemStack> stockList(MinecraftServer server, BusinessRecord record, PropertyInfo info) {
        List<ItemStack> list = new ArrayList<>();
        definition(server, info).ifPresent(definition -> {
            for (int i = 0; i < definition.offers().size(); i++) {
                list.add(definition.offers().get(i).lot().copyWithCount(Math.max(1, record.stock(i))));
            }
        });
        return list;
    }
}
