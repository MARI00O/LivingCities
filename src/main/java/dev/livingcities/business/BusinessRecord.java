package dev.livingcities.business;

import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.property.PropertyId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A running business on a BUSINESS property: who owns, co-owns and works there, the hired city staff, stock and prices
 * of the counter, the business account and the reports of the last days. Server thread only; changes must be followed
 * by {@link BusinessSavedData#setDirty()}.
 */
public final class BusinessRecord {
    /** Days of reports kept. */
    public static final int HISTORY_DAYS = 14;
    public static final int DEFAULT_PRICE = 100;

    /** A hired citizen (or a candidate when {@code hiredDay < 0}). The name is resolved per viewer language. */
    public record StaffMember(int name, Gender gender, int skill, long wage, long hiredDay) {
        public CitizenName citizenName() {
            return CitizenName.unpack(name);
        }

        public StaffMember hired(long day) {
            return new StaffMember(name, gender, skill, wage, day);
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("name", name);
            tag.putString("gender", gender.getSerializedName());
            tag.putInt("skill", skill);
            tag.putLong("wage", wage);
            tag.putLong("hired", hiredDay);
            return tag;
        }

        static StaffMember load(CompoundTag tag) {
            Gender gender = "female".equals(tag.getString("gender")) ? Gender.FEMALE : Gender.MALE;
            return new StaffMember(tag.getInt("name"), gender, Math.clamp(tag.getInt("skill"), 1, 5),
                    Math.max(0L, tag.getLong("wage")), tag.contains("hired") ? tag.getLong("hired") : -1L);
        }
    }

    /** A player working at the business for a daily wage (paid for days they were there long enough). */
    public static final class Employee {
        public String name;
        public long wage;
        public int daysWorked;
        public long earned;

        public Employee(String name, long wage) {
            this.name = name;
            this.wage = wage;
        }
    }

    /** A pending invitation to join as co-owner or employee. */
    public record Invite(String name, BusinessRole role, long wage, String fromName) {
    }

    /** What happened on one business day. Money in cents. */
    public record DayReport(long day, long revenue, long otherIncome, long wages, long stockCost, long taxes, long losses,
                            long payouts, BusinessEvent event, int customers, int sales, int missed) {
        public long income() {
            return revenue + otherIncome;
        }

        public long expenses() {
            return wages + stockCost + taxes + losses;
        }

        public long profit() {
            return income() - expenses();
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("day", day);
            tag.putLong("revenue", revenue);
            tag.putLong("other", otherIncome);
            tag.putLong("wages", wages);
            tag.putLong("stock", stockCost);
            tag.putLong("taxes", taxes);
            tag.putLong("losses", losses);
            tag.putLong("payouts", payouts);
            tag.putInt("event", event.ordinal());
            tag.putInt("customers", customers);
            tag.putInt("sales", sales);
            tag.putInt("missed", missed);
            return tag;
        }

        static DayReport load(CompoundTag tag) {
            return new DayReport(tag.getLong("day"), tag.getLong("revenue"), tag.getLong("other"), tag.getLong("wages"),
                    tag.getLong("stock"), tag.getLong("taxes"), tag.getLong("losses"), tag.getLong("payouts"),
                    BusinessEvent.byOrdinal(tag.getInt("event")), tag.getInt("customers"), tag.getInt("sales"), tag.getInt("missed"));
        }
    }

    private final PropertyId id;
    UUID owner;
    String ownerName;
    final Map<UUID, String> coOwners = new LinkedHashMap<>();
    final Map<UUID, Employee> employees = new LinkedHashMap<>();
    final Map<UUID, Invite> invites = new LinkedHashMap<>();
    final List<StaffMember> staff = new ArrayList<>();
    int[] stock = new int[0];
    int[] prices = new int[0];
    boolean autoRestock = true;
    int payoutPercent;
    long balance;
    long createdDay;
    long lastProcessedDay;
    int negativeDays;
    /** Event forced for the next processed day by a command, or {@code null}. */
    @Nullable
    BusinessEvent forcedEvent;

    // Today's live takings at the counter (players and walking citizens).
    long todayRevenue;
    long todayOther;
    long todayStockCost;
    /** Severance pay of citizens let go today. */
    long todayWages;
    int todaySales;
    /** Ticks each member or employee spent inside the business today. */
    final Map<UUID, Integer> presence = new HashMap<>();
    final Deque<DayReport> history = new ArrayDeque<>();

    BusinessRecord(PropertyId id, UUID owner, String ownerName) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
    }

    public PropertyId id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public Map<UUID, String> coOwners() {
        return java.util.Collections.unmodifiableMap(coOwners);
    }

    public Map<UUID, Employee> employees() {
        return java.util.Collections.unmodifiableMap(employees);
    }

    public Map<UUID, Invite> invites() {
        return java.util.Collections.unmodifiableMap(invites);
    }

    public List<StaffMember> staff() {
        return java.util.Collections.unmodifiableList(staff);
    }

    public long balance() {
        return balance;
    }

    public boolean autoRestock() {
        return autoRestock;
    }

    public int payoutPercent() {
        return payoutPercent;
    }

    public int negativeDays() {
        return negativeDays;
    }

    public long createdDay() {
        return createdDay;
    }

    public long lastProcessedDay() {
        return lastProcessedDay;
    }

    public long todayRevenue() {
        return todayRevenue;
    }

    public int todaySales() {
        return todaySales;
    }

    public List<DayReport> history() {
        return List.copyOf(history);
    }

    /** The player's role, or {@code null} if they are not part of the business. */
    @Nullable
    public BusinessRole role(UUID player) {
        if (owner.equals(player)) {
            return BusinessRole.OWNER;
        }
        if (coOwners.containsKey(player)) {
            return BusinessRole.CO_OWNER;
        }
        return employees.containsKey(player) ? BusinessRole.EMPLOYEE : null;
    }

    /** Owner first, then co-owners: the people sharing the profit. */
    public List<UUID> partners() {
        List<UUID> list = new ArrayList<>(1 + coOwners.size());
        list.add(owner);
        list.addAll(coOwners.keySet());
        return list;
    }

    /** Partners and employees. */
    public List<UUID> people() {
        List<UUID> list = partners();
        list.addAll(employees.keySet());
        return list;
    }

    public int presenceTicks(UUID player) {
        return presence.getOrDefault(player, 0);
    }

    /** Stock of an offer in lots (0 for unknown offers). */
    public int stock(int index) {
        return index >= 0 && index < stock.length ? stock[index] : 0;
    }

    /** Price of an offer in percent of the base price. */
    public int price(int index) {
        return index >= 0 && index < prices.length ? prices[index] : DEFAULT_PRICE;
    }

    /** Makes the stock and price arrays match the offer count of the shop definition. */
    void resize(int offers) {
        if (stock.length != offers) {
            stock = Arrays.copyOf(stock, offers);
        }
        if (prices.length != offers) {
            int old = prices.length;
            prices = Arrays.copyOf(prices, offers);
            for (int i = old; i < offers; i++) {
                prices[i] = DEFAULT_PRICE;
            }
        }
    }

    void addReport(DayReport report) {
        history.addFirst(report);
        while (history.size() > HISTORY_DAYS) {
            history.removeLast();
        }
    }

    void resetToday() {
        todayRevenue = 0L;
        todayOther = 0L;
        todayStockCost = 0L;
        todayWages = 0L;
        todaySales = 0;
        presence.clear();
    }

    // ------------------------------------------------------------------------------------------------ save

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putUUID("owner", owner);
        tag.putString("owner_name", ownerName);
        ListTag partners = new ListTag();
        coOwners.forEach((uuid, name) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("name", name);
            partners.add(entry);
        });
        tag.put("co_owners", partners);
        ListTag workers = new ListTag();
        employees.forEach((uuid, employee) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("name", employee.name);
            entry.putLong("wage", employee.wage);
            entry.putInt("days", employee.daysWorked);
            entry.putLong("earned", employee.earned);
            workers.add(entry);
        });
        tag.put("employees", workers);
        ListTag invitations = new ListTag();
        invites.forEach((uuid, invite) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("name", invite.name());
            entry.putInt("role", invite.role().ordinal());
            entry.putLong("wage", invite.wage());
            entry.putString("from", invite.fromName());
            invitations.add(entry);
        });
        tag.put("invites", invitations);
        ListTag hired = new ListTag();
        staff.forEach(member -> hired.add(member.save()));
        tag.put("staff", hired);
        tag.putIntArray("stock", stock);
        tag.putIntArray("prices", prices);
        tag.putBoolean("auto_restock", autoRestock);
        tag.putInt("payout", payoutPercent);
        tag.putLong("balance", balance);
        tag.putLong("created", createdDay);
        tag.putLong("processed", lastProcessedDay);
        tag.putInt("negative_days", negativeDays);
        if (forcedEvent != null) {
            tag.putInt("forced_event", forcedEvent.ordinal());
        }
        tag.putLong("today_revenue", todayRevenue);
        tag.putLong("today_other", todayOther);
        tag.putLong("today_stock", todayStockCost);
        tag.putLong("today_wages", todayWages);
        tag.putInt("today_sales", todaySales);
        CompoundTag present = new CompoundTag();
        presence.forEach((uuid, ticks) -> present.putInt(uuid.toString(), ticks));
        tag.put("presence", present);
        ListTag reports = new ListTag();
        history.forEach(report -> reports.add(report.save()));
        tag.put("history", reports);
        return tag;
    }

    @Nullable
    static BusinessRecord load(CompoundTag tag) {
        PropertyId id = PropertyId.parse(tag.getString("id"));
        if (id == null || !tag.hasUUID("owner")) {
            return null;
        }
        BusinessRecord record = new BusinessRecord(id, tag.getUUID("owner"), tag.getString("owner_name"));
        ListTag partners = tag.getList("co_owners", Tag.TAG_COMPOUND);
        for (int i = 0; i < partners.size(); i++) {
            CompoundTag entry = partners.getCompound(i);
            if (entry.hasUUID("uuid")) {
                record.coOwners.put(entry.getUUID("uuid"), entry.getString("name"));
            }
        }
        ListTag workers = tag.getList("employees", Tag.TAG_COMPOUND);
        for (int i = 0; i < workers.size(); i++) {
            CompoundTag entry = workers.getCompound(i);
            if (entry.hasUUID("uuid")) {
                Employee employee = new Employee(entry.getString("name"), Math.max(0L, entry.getLong("wage")));
                employee.daysWorked = entry.getInt("days");
                employee.earned = entry.getLong("earned");
                record.employees.put(entry.getUUID("uuid"), employee);
            }
        }
        ListTag invitations = tag.getList("invites", Tag.TAG_COMPOUND);
        for (int i = 0; i < invitations.size(); i++) {
            CompoundTag entry = invitations.getCompound(i);
            if (entry.hasUUID("uuid")) {
                record.invites.put(entry.getUUID("uuid"), new Invite(entry.getString("name"),
                        BusinessRole.byOrdinal(entry.getInt("role")), Math.max(0L, entry.getLong("wage")), entry.getString("from")));
            }
        }
        ListTag hired = tag.getList("staff", Tag.TAG_COMPOUND);
        for (int i = 0; i < hired.size(); i++) {
            record.staff.add(StaffMember.load(hired.getCompound(i)));
        }
        record.stock = tag.getIntArray("stock");
        record.prices = tag.getIntArray("prices");
        if (record.prices.length != record.stock.length) {
            int[] prices = new int[record.stock.length];
            Arrays.fill(prices, DEFAULT_PRICE);
            System.arraycopy(record.prices, 0, prices, 0, Math.min(prices.length, record.prices.length));
            record.prices = prices;
        }
        record.autoRestock = !tag.contains("auto_restock") || tag.getBoolean("auto_restock");
        record.payoutPercent = Math.clamp(tag.getInt("payout"), 0, 100);
        record.balance = tag.getLong("balance");
        record.createdDay = tag.getLong("created");
        record.lastProcessedDay = tag.getLong("processed");
        record.negativeDays = tag.getInt("negative_days");
        record.forcedEvent = tag.contains("forced_event") ? BusinessEvent.byOrdinal(tag.getInt("forced_event")) : null;
        record.todayRevenue = tag.getLong("today_revenue");
        record.todayOther = tag.getLong("today_other");
        record.todayStockCost = tag.getLong("today_stock");
        record.todayWages = tag.getLong("today_wages");
        record.todaySales = tag.getInt("today_sales");
        CompoundTag present = tag.getCompound("presence");
        for (String key : present.getAllKeys()) {
            try {
                record.presence.put(UUID.fromString(key), present.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // skip unreadable entries
            }
        }
        ListTag reports = tag.getList("history", Tag.TAG_COMPOUND);
        for (int i = 0; i < reports.size() && i < HISTORY_DAYS; i++) {
            record.history.addLast(DayReport.load(reports.getCompound(i)));
        }
        return record;
    }
}
