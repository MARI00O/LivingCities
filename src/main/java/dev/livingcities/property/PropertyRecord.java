package dev.livingcities.property;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The changing state of a property held by a player: owner or tenant, roommates, lock number, rent accounting and
 * the mailbox. Properties nobody holds have no record. Changed only on the server thread by
 * {@link PropertyService}; every change marks {@link PropertySavedData} dirty.
 */
public final class PropertyRecord {
    /** Slots of a mailbox. */
    public static final int MAILBOX_SLOTS = 9;

    private final PropertyId id;
    UUID owner;
    String ownerName;
    Tenure tenure;
    long sinceDay;
    /** Paid purchase price (owned) in cents; the base of the sell-back price. */
    long price;
    /** Rent per day fixed when the lease was signed (rented). */
    long dailyRent;
    /** Roommates: player id to last known name, in order of moving in. */
    final LinkedHashMap<UUID, String> roommates = new LinkedHashMap<>();
    /** Lock number; keys cut for an older number no longer open anything. */
    int lockVersion = 1;
    /** Rented: day up to which each member has paid their share. */
    final Map<UUID, Long> paidThrough = new HashMap<>();
    /** Unpaid rent in cents. */
    long debt;
    /** Day the current debt started, or -1. */
    long debtSince = -1L;
    /** Last day an overdue warning was sent. */
    long lastWarnDay = -1L;
    @Nullable
    BlockPos mailboxPos;
    final SimpleContainer mailbox = new SimpleContainer(MAILBOX_SLOTS);
    /** A pending sale to another player (not saved: offers end with the session). */
    @Nullable
    Offer offer;

    /** A sale offer to another player, waiting for the buyer's confirmation. */
    public record Offer(UUID buyer, String buyerName, long price) {
    }

    PropertyRecord(PropertyId id, UUID owner, String ownerName, Tenure tenure, long sinceDay) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.tenure = tenure;
        this.sinceDay = sinceDay;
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

    public Tenure tenure() {
        return tenure;
    }

    public long sinceDay() {
        return sinceDay;
    }

    public long price() {
        return price;
    }

    public long dailyRent() {
        return dailyRent;
    }

    public Map<UUID, String> roommates() {
        return Collections.unmodifiableMap(roommates);
    }

    public int lockVersion() {
        return lockVersion;
    }

    public long debt() {
        return debt;
    }

    public long debtSince() {
        return debtSince;
    }

    public Optional<BlockPos> mailboxPos() {
        return Optional.ofNullable(mailboxPos);
    }

    public SimpleContainer mailbox() {
        return mailbox;
    }

    public Optional<Offer> offer() {
        return Optional.ofNullable(offer);
    }

    public boolean isMember(UUID player) {
        return owner.equals(player) || roommates.containsKey(player);
    }

    /** Owner or tenant first, then roommates. */
    public List<UUID> members() {
        List<UUID> members = new ArrayList<>(1 + roommates.size());
        members.add(owner);
        members.addAll(roommates.keySet());
        return members;
    }

    /** A member's part of the daily rent; the owner pays the remainder of an uneven split. */
    public long share(UUID member) {
        int count = 1 + roommates.size();
        long base = dailyRent / count;
        return member.equals(owner) ? dailyRent - base * (count - 1) : base;
    }

    /** Takes everything out of the mailbox. */
    List<ItemStack> emptyMailbox() {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < mailbox.getContainerSize(); i++) {
            ItemStack stack = mailbox.removeItemNoUpdate(i);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    // ------------------------------------------------------------------------------------------------ saving

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.toString());
        tag.putUUID("owner", owner);
        tag.putString("owner_name", ownerName);
        tag.putString("tenure", tenure.getSerializedName());
        tag.putLong("since", sinceDay);
        tag.putLong("price", price);
        tag.putLong("rent", dailyRent);
        tag.putInt("lock", lockVersion);
        tag.putLong("debt", debt);
        tag.putLong("debt_since", debtSince);
        tag.putLong("last_warn", lastWarnDay);
        ListTag mates = new ListTag();
        roommates.forEach((uuid, name) -> {
            CompoundTag mate = new CompoundTag();
            mate.putUUID("id", uuid);
            mate.putString("name", name);
            mates.add(mate);
        });
        tag.put("roommates", mates);
        ListTag paid = new ListTag();
        paidThrough.forEach((uuid, day) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", uuid);
            entry.putLong("day", day);
            paid.add(entry);
        });
        tag.put("paid", paid);
        if (mailboxPos != null) {
            tag.put("mailbox_pos", NbtUtils.writeBlockPos(mailboxPos));
        }
        NonNullList<ItemStack> items = NonNullList.withSize(MAILBOX_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < MAILBOX_SLOTS; i++) {
            items.set(i, mailbox.getItem(i));
        }
        tag.put("mailbox", ContainerHelper.saveAllItems(new CompoundTag(), items, registries));
        return tag;
    }

    @Nullable
    static PropertyRecord load(CompoundTag tag, HolderLookup.Provider registries) {
        PropertyId id = PropertyId.parse(tag.getString("id"));
        if (id == null || !tag.hasUUID("owner")) {
            return null;
        }
        PropertyRecord record = new PropertyRecord(id, tag.getUUID("owner"), tag.getString("owner_name"),
                Tenure.byName(tag.getString("tenure")), tag.getLong("since"));
        record.price = Math.max(0L, tag.getLong("price"));
        record.dailyRent = Math.max(0L, tag.getLong("rent"));
        record.lockVersion = Math.max(1, tag.getInt("lock"));
        record.debt = Math.max(0L, tag.getLong("debt"));
        record.debtSince = tag.contains("debt_since") ? tag.getLong("debt_since") : -1L;
        record.lastWarnDay = tag.contains("last_warn") ? tag.getLong("last_warn") : -1L;
        ListTag mates = tag.getList("roommates", Tag.TAG_COMPOUND);
        for (int i = 0; i < mates.size(); i++) {
            CompoundTag mate = mates.getCompound(i);
            if (mate.hasUUID("id") && !mate.getUUID("id").equals(record.owner)) {
                record.roommates.put(mate.getUUID("id"), mate.getString("name"));
            }
        }
        ListTag paid = tag.getList("paid", Tag.TAG_COMPOUND);
        for (int i = 0; i < paid.size(); i++) {
            CompoundTag entry = paid.getCompound(i);
            if (entry.hasUUID("id")) {
                record.paidThrough.put(entry.getUUID("id"), entry.getLong("day"));
            }
        }
        record.mailboxPos = NbtUtils.readBlockPos(tag, "mailbox_pos").orElse(null);
        NonNullList<ItemStack> items = NonNullList.withSize(MAILBOX_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("mailbox"), items, registries);
        for (int i = 0; i < MAILBOX_SLOTS; i++) {
            record.mailbox.setItem(i, items.get(i));
        }
        return record;
    }

}
