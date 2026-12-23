package dev.livingcities.phone;

import dev.livingcities.business.BusinessRecord;
import dev.livingcities.business.BusinessService;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.job.Employment;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.JobService;
import dev.livingcities.lang.LCLang;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import dev.livingcities.registry.LCItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/** The smaller apps of the phone (Stage 11): Bank, Real Estate, Jobs, Business and Settings. */
public final class PhoneApps {
    private PhoneApps() {
    }

    // ------------------------------------------------------------------------------------------------ bank

    /** Bank app extras (balances and history come with the regular bank sync). */
    public static CompoundTag bankState(ServerPlayer player) {
        MinecraftServer server = player.server;
        CompoundTag tag = new CompoundTag();
        tag.putLong("fine", CrimeService.fine(server, player.getUUID()));
        ListTag people = new ListTag();
        java.util.Set<String> names = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                names.add(other.getGameProfile().getName());
            }
        }
        for (PhoneProfile profile : PhoneService.data(server).profiles()) {
            if (!profile.owner.equals(player.getUUID()) && !profile.name.isEmpty()) {
                names.add(profile.name);
            }
        }
        for (String name : names) {
            CompoundTag entry = new CompoundTag();
            entry.putString("name", name);
            entry.putBoolean("online", server.getPlayerList().getPlayerByName(name) != null);
            people.add(entry);
        }
        tag.put("people", people);
        return tag;
    }

    public static void bankAction(ServerPlayer player, PhoneActionPayload p) {
        long amount = p.amount();
        OperationResult result = switch (p.action()) {
            case BANK_TRANSFER -> transfer(player, p.text(), amount);
            case BANK_SAVINGS_IN -> BankService.toSavings(player, amount);
            case BANK_SAVINGS_OUT -> BankService.fromSavings(player, amount);
            case BANK_LOAN -> BankService.takeLoan(player, amount);
            case BANK_REPAY -> BankService.repayLoan(player, amount);
            case BANK_PAY_FINE -> payFine(player);
            default -> null;
        };
        if (result != null) {
            PhoneService.feedback(player, result.message(), result.success());
        }
        BankService.sync(player);
        PhoneService.send(player, "bank", bankState(player));
    }

    /** A transfer to a player; offline players with a phone get it when they come back. */
    private static OperationResult transfer(ServerPlayer player, String name, long amount) {
        MinecraftServer server = player.server;
        String clean = name.strip();
        if (server.getPlayerList().getPlayerByName(clean) != null || clean.isEmpty()) {
            OperationResult result = BankService.transfer(player, clean, amount);
            ServerPlayer target = server.getPlayerList().getPlayerByName(clean);
            if (result.success() && target != null) {
                PhoneMessages.system(server, target.getUUID(), PhoneMessages.THREAD_BANK, Component.translatable(LCPhoneLang.BANK_RECEIVED,
                        player.getGameProfile().getName(), Money.text(amount, target)));
            }
            return result;
        }
        PhoneProfile target = null;
        for (PhoneProfile profile : PhoneService.data(server).profiles()) {
            if (profile.name.equalsIgnoreCase(clean)) {
                target = profile;
            }
        }
        if (target == null) {
            return OperationResult.fail(LCLang.BANK_TRANSFER_OFFLINE, clean);
        }
        if (target.owner.equals(player.getUUID())) {
            return OperationResult.fail(LCLang.BANK_TRANSFER_SELF);
        }
        if (amount <= 0 || amount > Money.MAX_AMOUNT) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        if (!BankService.charge(player, amount, TransactionType.TRANSFER_OUT, target.name)) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        target.pendingMoney.add(Map.entry(player.getGameProfile().getName(), amount));
        PhoneService.data(server).setDirty();
        return OperationResult.ok(LCPhoneLang.BANK_SENT_OFFLINE, Money.text(amount, player), target.name);
    }

    private static OperationResult payFine(ServerPlayer player) {
        long fine = CrimeService.fine(player.server, player.getUUID());
        if (fine <= 0) {
            return OperationResult.fail(LCPhoneLang.POLICE_NO_FINE);
        }
        CrimeService.payFine(player, null);
        return OperationResult.ok(LCPhoneLang.POLICE_FINE_PAID, Money.text(fine, player));
    }

    // ------------------------------------------------------------------------------------------------ real estate

    public static CompoundTag homesState(ServerPlayer player) {
        MinecraftServer server = player.server;
        String language = CitizenNames.languageOf(player);
        ListTag list = new ListTag();
        for (PropertyRecord record : PropertyService.data(server).of(player.getUUID())) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            if (info == null) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("id", record.id().toString());
            PhoneNbt.put(entry, "label", info.labelWithCity(language), server);
            PhoneNbt.put(entry, "kind", info.kind().component(), server);
            PhoneNbt.put(entry, "tenure", record.tenure().component(), server);
            entry.putBoolean("owner", record.owner().equals(player.getUUID()));
            entry.putBoolean("business", info.kind() == PropertyKind.BUSINESS);
            entry.putLong("rent", record.dailyRent());
            entry.putLong("debt", record.debt());
            int mail = 0;
            for (int i = 0; i < record.mailbox().getContainerSize(); i++) {
                if (!record.mailbox().getItem(i).isEmpty()) {
                    mail++;
                }
            }
            entry.putInt("mail", mail);
            BlockPos entrance = info.entrance();
            entry.putInt("x", entrance.getX());
            entry.putInt("y", entrance.getY());
            entry.putInt("z", entrance.getZ());
            entry.putInt("beds", info.beds());
            entry.putInt("size", info.size());
            list.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("homes", list);
        tag.putBoolean("remote", dev.livingcities.config.LCGameplayConfig.PHONE.remoteRealEstate.get());
        return tag;
    }

    // ------------------------------------------------------------------------------------------------ jobs

    public static CompoundTag jobsState(ServerPlayer player) {
        MinecraftServer server = player.server;
        String language = CitizenNames.languageOf(player);
        ListTag list = new ListTag();
        for (Employment employment : JobService.data(server).of(player.getUUID()).jobs) {
            JobDefinition definition = JobService.definition(server, employment.job);
            if (definition == null) {
                continue;
            }
            JobDefinition.Level level = definition.level(employment.level);
            CompoundTag entry = new CompoundTag();
            entry.putString("id", employment.job.toString());
            PhoneNbt.put(entry, "name", definition.name(), server);
            PhoneNbt.put(entry, "title", level.title(), server);
            entry.putLong("wage", level.wage());
            entry.putInt("level", employment.level + 1);
            PhoneNbt.put(entry, "workplace", employment.workplace.label(server, language), server);
            entry.putInt("start", definition.shift().start());
            entry.putInt("end", definition.shift().end());
            entry.putLong("earned", employment.earned);
            entry.putInt("shifts", employment.shifts);
            BlockPos anchor = employment.workplace.anchor();
            entry.putInt("x", anchor.getX());
            entry.putInt("y", anchor.getY());
            entry.putInt("z", anchor.getZ());
            list.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("jobs", list);
        tag.putBoolean("remote", dev.livingcities.config.LCGameplayConfig.PHONE.remoteJobApplications.get());
        return tag;
    }

    /** "Route to work". */
    public static void jobRoute(ServerPlayer player, String job) {
        for (Employment employment : JobService.data(player.server).of(player.getUUID()).jobs) {
            if (employment.job.toString().equals(job)) {
                JobDefinition definition = JobService.definition(player.server, employment.job);
                PhoneMap.routeTo(player, employment.workplace.anchor(), definition == null ? Component.literal(job) : definition.name());
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ business

    public static CompoundTag businessState(ServerPlayer player) {
        MinecraftServer server = player.server;
        String language = CitizenNames.languageOf(player);
        ListTag list = new ListTag();
        for (BusinessRecord record : BusinessService.of(server, player.getUUID())) {
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            CompoundTag entry = new CompoundTag();
            entry.putString("id", record.id().toString());
            PhoneNbt.put(entry, "label", info == null ? Component.literal(record.id().toString()) : info.labelWithCity(language), server);
            var role = record.role(player.getUUID());
            PhoneNbt.put(entry, "role", role == null ? Component.empty() : role.component(), server);
            entry.putLong("balance", record.balance());
            entry.putLong("revenue", record.todayRevenue());
            entry.putInt("sales", record.todaySales());
            entry.putInt("staff", record.staff().size());
            entry.putInt("people", record.people().size());
            list.add(entry);
        }
        ListTag invites = new ListTag();
        for (BusinessRecord record : BusinessService.data(server).all()) {
            BusinessRecord.Invite invite = record.invites().get(player.getUUID());
            if (invite == null) {
                continue;
            }
            PropertyInfo info = PropertyCatalog.get(server, record.id());
            CompoundTag entry = new CompoundTag();
            entry.putString("id", record.id().toString());
            PhoneNbt.put(entry, "label", info == null ? Component.literal(record.id().toString()) : info.labelWithCity(language), server);
            PhoneNbt.put(entry, "role", invite.role().component(), server);
            entry.putLong("wage", invite.wage());
            entry.putString("from", invite.fromName());
            invites.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("businesses", list);
        tag.put("invites", invites);
        return tag;
    }

    /** Invitations to join a player's business waiting for this player. */
    public static int businessInvites(ServerPlayer player) {
        int count = 0;
        for (BusinessRecord record : BusinessService.data(player.server).all()) {
            if (record.invites().containsKey(player.getUUID())) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------------------------------------ settings

    public static CompoundTag settingsState(ServerPlayer player) {
        PhoneProfile profile = PhoneService.profile(player);
        ItemStack phone = PhoneService.findPhone(player);
        CompoundTag tag = PhoneService.settingsTag(profile);
        tag.putString("number", profile.number);
        tag.putInt("tier", PhoneService.tierOf(phone).ordinal());
        PhoneState state = SmartphoneItem.state(phone);
        tag.putInt("case", state.phoneCase());
        tag.putInt("charge", state.charge());
        // Cases the player carries, by colour.
        int[] cases = new int[PhoneCase.values().length];
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof PhoneCaseItem item) {
                cases[item.phoneCase().ordinal()] += stack.getCount();
            }
        }
        tag.putIntArray("cases", cases);
        return tag;
    }

    /**
     * Saves the settings: {@code wallpaper} 0–5 (or -1 for the photo in {@code extra}), {@code ringtone}, the
     * interface language ({@code ""}, {@code en_us}, {@code ru_ru}) and flags {@code "<notifications><sounds>|photo"}.
     */
    public static void applySettings(ServerPlayer player, int wallpaper, long ringtone, String language, String extra) {
        PhoneProfile profile = PhoneService.profile(player);
        String[] parts = extra.split("\\|", 2);
        String flags = parts[0];
        String photo = parts.length > 1 ? parts[1].strip() : "";
        if (wallpaper < 0 && !photo.isEmpty() && photo.length() <= 96 && photo.matches("[A-Za-z0-9_.\\-]+")) {
            profile.photoWallpaper = photo;
        } else if (wallpaper >= 0) {
            profile.wallpaper = Math.floorMod(wallpaper, PhoneProfile.WALLPAPERS);
            profile.photoWallpaper = "";
        }
        profile.ringtone = (int) Math.floorMod(ringtone, (long) PhoneProfile.RINGTONES);
        profile.language = language.equals("en_us") || language.equals("ru_ru") ? language : "";
        if (flags.length() >= 2) {
            profile.notifications = flags.charAt(0) == '1';
            profile.sounds = flags.charAt(1) == '1';
        }
        PhoneService.data(player.server).setDirty();
        PhoneService.send(player, "settings", settingsState(player));
    }

    /** Puts a case of the colour from the inventory on the phone (the old case comes back). */
    public static void putOnCase(ServerPlayer player, int ordinal) {
        PhoneCase phoneCase = PhoneCase.byOrdinal(ordinal);
        ItemStack phone = PhoneService.findPhone(player);
        if (phoneCase == null || phone.isEmpty()) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof PhoneCaseItem item && item.phoneCase() == phoneCase) {
                stack.shrink(1);
                PhoneState state = SmartphoneItem.state(phone);
                giveCase(player, state.phoneCase());
                SmartphoneItem.setState(phone, state.withCase(ordinal));
                PhoneService.feedback(player, Component.translatable(LCPhoneLang.CASE_PUT_ON, phoneCase.component()), true);
                PhoneService.send(player, "settings", settingsState(player));
                PhoneService.send(player, "home", PhoneService.homeState(player, phone));
                return;
            }
        }
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.CASE_NONE), false);
    }

    public static void takeOffCase(ServerPlayer player) {
        ItemStack phone = PhoneService.findPhone(player);
        if (phone.isEmpty()) {
            return;
        }
        PhoneState state = SmartphoneItem.state(phone);
        if (state.phoneCase() < 0) {
            return;
        }
        giveCase(player, state.phoneCase());
        SmartphoneItem.setState(phone, state.withCase(-1));
        PhoneService.send(player, "settings", settingsState(player));
        PhoneService.send(player, "home", PhoneService.homeState(player, phone));
    }

    private static void giveCase(ServerPlayer player, int ordinal) {
        PhoneCase old = PhoneCase.byOrdinal(ordinal);
        if (old == null) {
            return;
        }
        ItemStack stack = new ItemStack(LCItems.phoneCase(old).get());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
