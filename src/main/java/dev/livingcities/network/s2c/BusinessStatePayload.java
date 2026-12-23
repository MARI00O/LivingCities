package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Everything the business screen shows: the player's businesses and invitations and the details of the selected one.
 * Money is in cents; names are already resolved in the viewer's language.
 *
 * @param open whether the client should open the screen if it is not open yet
 */
public record BusinessStatePayload(boolean open, List<Entry> businesses, List<Invitation> invitations, Optional<Detail> detail,
                                   Limits limits) implements CustomPacketPayload {
    public static final Type<BusinessStatePayload> TYPE = new Type<>(LivingCities.id("business_state"));

    /** One business of the player. {@code role} is a {@code BusinessRole} ordinal, {@code type} a {@code BusinessType} ordinal. */
    public record Entry(String id, Component label, int type, int role) {
    }

    public record Invitation(String id, Component label, String from, int role, long wage) {
    }

    /** A hired citizen or an applicant. */
    public record Staff(String name, int skill, long wage, int days) {
    }

    /** A co-owner or employee (player). {@code role} is a {@code BusinessRole} ordinal. */
    public record Person(String uuid, String name, int role, long wage, boolean online, int minutesToday, int daysWorked) {
    }

    public record Offer(ItemStack item, int stock, int maxStock, long basePrice, long sellPrice, int price, boolean sold) {
    }

    public record Report(long day, long revenue, long otherIncome, long wages, long stockCost, long taxes, long losses,
                         long payouts, int event, int customers, int sales, int missed) {
        public long income() {
            return revenue + otherIncome;
        }

        public long expenses() {
            return wages + stockCost + taxes + losses;
        }

        public long profit() {
            return income() - expenses();
        }
    }

    /**
     * The selected business. For offices {@code offers} is empty and {@code officePrice} is the fee in percent.
     */
    public record Detail(String id, Component label, int type, int role, String ownerName, long balance, int payoutPercent,
                         boolean autoRestock, boolean open, long todayRevenue, int todaySales, int myMinutes, int negativeDays,
                         long staffWages, List<Staff> staff, List<Staff> candidates, List<Person> people, List<Offer> offers,
                         int officePrice, long officeFee, List<Report> history, List<String> invitable) {
    }

    /** Server settings the screen needs. */
    public record Limits(int maxStaff, int maxPartners, int minPrice, int maxPrice, int wholesalePercent, int taxPercent,
                         long licenseFee, int workMinutes, int bankruptcyDays) {
        public static final Limits NONE = new Limits(0, 0, 100, 100, 0, 0, 0L, 0, 0);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, BusinessStatePayload> STREAM_CODEC =
            StreamCodec.of(BusinessStatePayload::write, BusinessStatePayload::read);

    private static final int MAX_LIST = 256;

    private static void write(RegistryFriendlyByteBuf buf, BusinessStatePayload payload) {
        buf.writeBoolean(payload.open);
        buf.writeVarInt(payload.businesses.size());
        for (Entry entry : payload.businesses) {
            buf.writeUtf(entry.id);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, entry.label);
            buf.writeVarInt(entry.type);
            buf.writeVarInt(entry.role);
        }
        buf.writeVarInt(payload.invitations.size());
        for (Invitation invite : payload.invitations) {
            buf.writeUtf(invite.id);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, invite.label);
            buf.writeUtf(invite.from);
            buf.writeVarInt(invite.role);
            buf.writeVarLong(invite.wage);
        }
        Limits limits = payload.limits;
        buf.writeVarInt(limits.maxStaff);
        buf.writeVarInt(limits.maxPartners);
        buf.writeVarInt(limits.minPrice);
        buf.writeVarInt(limits.maxPrice);
        buf.writeVarInt(limits.wholesalePercent);
        buf.writeVarInt(limits.taxPercent);
        buf.writeVarLong(limits.licenseFee);
        buf.writeVarInt(limits.workMinutes);
        buf.writeVarInt(limits.bankruptcyDays);
        buf.writeBoolean(payload.detail.isPresent());
        if (payload.detail.isEmpty()) {
            return;
        }
        Detail d = payload.detail.get();
        buf.writeUtf(d.id);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, d.label);
        buf.writeVarInt(d.type);
        buf.writeVarInt(d.role);
        buf.writeUtf(d.ownerName);
        buf.writeLong(d.balance);
        buf.writeVarInt(d.payoutPercent);
        buf.writeBoolean(d.autoRestock);
        buf.writeBoolean(d.open);
        buf.writeVarLong(d.todayRevenue);
        buf.writeVarInt(d.todaySales);
        buf.writeVarInt(d.myMinutes);
        buf.writeVarInt(d.negativeDays);
        buf.writeVarLong(d.staffWages);
        writeStaff(buf, d.staff);
        writeStaff(buf, d.candidates);
        buf.writeVarInt(d.people.size());
        for (Person person : d.people) {
            buf.writeUtf(person.uuid);
            buf.writeUtf(person.name);
            buf.writeVarInt(person.role);
            buf.writeVarLong(person.wage);
            buf.writeBoolean(person.online);
            buf.writeVarInt(person.minutesToday);
            buf.writeVarInt(person.daysWorked);
        }
        buf.writeVarInt(d.offers.size());
        for (Offer offer : d.offers) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, offer.item);
            buf.writeVarInt(offer.stock);
            buf.writeVarInt(offer.maxStock);
            buf.writeVarLong(offer.basePrice);
            buf.writeVarLong(offer.sellPrice);
            buf.writeVarInt(offer.price);
            buf.writeBoolean(offer.sold);
        }
        buf.writeVarInt(d.officePrice);
        buf.writeVarLong(d.officeFee);
        buf.writeVarInt(d.history.size());
        for (Report r : d.history) {
            buf.writeVarLong(r.day);
            buf.writeLong(r.revenue);
            buf.writeLong(r.otherIncome);
            buf.writeLong(r.wages);
            buf.writeLong(r.stockCost);
            buf.writeLong(r.taxes);
            buf.writeLong(r.losses);
            buf.writeLong(r.payouts);
            buf.writeVarInt(r.event);
            buf.writeVarInt(r.customers);
            buf.writeVarInt(r.sales);
            buf.writeVarInt(r.missed);
        }
        buf.writeVarInt(d.invitable.size());
        d.invitable.forEach(buf::writeUtf);
    }

    private static void writeStaff(RegistryFriendlyByteBuf buf, List<Staff> list) {
        buf.writeVarInt(list.size());
        for (Staff staff : list) {
            buf.writeUtf(staff.name);
            buf.writeVarInt(staff.skill);
            buf.writeVarLong(staff.wage);
            buf.writeVarInt(staff.days);
        }
    }

    private static List<Staff> readStaff(RegistryFriendlyByteBuf buf) {
        int count = size(buf);
        List<Staff> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new Staff(buf.readUtf(), buf.readVarInt(), buf.readVarLong(), buf.readVarInt()));
        }
        return list;
    }

    private static int size(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_LIST) {
            throw new IllegalArgumentException("List too long: " + size);
        }
        return size;
    }

    private static BusinessStatePayload read(RegistryFriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        int count = size(buf);
        List<Entry> businesses = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            businesses.add(new Entry(buf.readUtf(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt()));
        }
        count = size(buf);
        List<Invitation> invitations = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            invitations.add(new Invitation(buf.readUtf(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readUtf(),
                    buf.readVarInt(), buf.readVarLong()));
        }
        Limits limits = new Limits(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarLong(), buf.readVarInt(), buf.readVarInt());
        if (!buf.readBoolean()) {
            return new BusinessStatePayload(open, businesses, invitations, Optional.empty(), limits);
        }
        String id = buf.readUtf();
        Component label = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
        int type = buf.readVarInt();
        int role = buf.readVarInt();
        String ownerName = buf.readUtf();
        long balance = buf.readLong();
        int payout = buf.readVarInt();
        boolean auto = buf.readBoolean();
        boolean isOpen = buf.readBoolean();
        long todayRevenue = buf.readVarLong();
        int todaySales = buf.readVarInt();
        int myMinutes = buf.readVarInt();
        int negativeDays = buf.readVarInt();
        long staffWages = buf.readVarLong();
        List<Staff> staff = readStaff(buf);
        List<Staff> candidates = readStaff(buf);
        count = size(buf);
        List<Person> people = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            people.add(new Person(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarLong(), buf.readBoolean(),
                    buf.readVarInt(), buf.readVarInt()));
        }
        count = size(buf);
        List<Offer> offers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            offers.add(new Offer(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarLong(),
                    buf.readVarLong(), buf.readVarInt(), buf.readBoolean()));
        }
        int officePrice = buf.readVarInt();
        long officeFee = buf.readVarLong();
        count = size(buf);
        List<Report> history = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            history.add(new Report(buf.readVarLong(), buf.readLong(), buf.readLong(), buf.readLong(), buf.readLong(), buf.readLong(),
                    buf.readLong(), buf.readLong(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        count = size(buf);
        List<String> invitable = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            invitable.add(buf.readUtf());
        }
        Detail detail = new Detail(id, label, type, role, ownerName, balance, payout, auto, isOpen, todayRevenue, todaySales, myMinutes,
                negativeDays, staffWages, staff, candidates, people, offers, officePrice, officeFee, history, invitable);
        return new BusinessStatePayload(open, businesses, invitations, Optional.of(detail), limits);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BusinessStatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleBusinessState(payload);
    }
}
