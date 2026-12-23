package dev.livingcities.economy;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.BankSyncPayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.registry.LCAttachments;
import dev.livingcities.time.GameCalendar;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.math.RoundingMode;

/**
 * All bank logic. Runs only on the logical server (integrated server in single-player, host in LAN).
 * Every mutation records a {@link Transaction} and synchronizes the account to its owner's client.
 */
public final class BankService {
    /** Transactions sent to the client with each sync. */
    public static final int SYNC_HISTORY_SIZE = 30;
    /** Safety limit for day processing loops (e.g. after a huge /time add). */
    private static final long MAX_DAYS_PER_UPDATE = 3_650L;

    private BankService() {
    }

    /** The player's account, opened with the starting balance on first access. */
    public static BankAccount account(ServerPlayer player) {
        BankAccount account = player.getData(LCAttachments.BANK_ACCOUNT);
        if (!account.opened) {
            account.opened = true;
            account.checking = BankAccount.clamp(LCGameplayConfig.ECONOMY.startingBalance.get());
            account.lastProcessedDay = GameCalendar.day(player.server);
            record(player, account, TransactionType.OPENING, account.checking, "");
        }
        return account;
    }

    // ---------------------------------------------------------------- ATM operations

    public static OperationResult deposit(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        BankAccount account = account(player);
        if (CashHelper.countCash(player) < amount) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT_CASH);
        }
        if (!fits(account.checking, amount)) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        CashHelper.take(player, amount);
        account.checking += amount;
        record(player, account, TransactionType.DEPOSIT, amount, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_DEPOSITED, Money.text(amount, player));
    }

    public static OperationResult withdraw(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        long limit = LCGameplayConfig.ECONOMY.maxCashWithdrawal.get();
        if (amount > limit) {
            return OperationResult.fail(LCLang.BANK_WITHDRAW_LIMIT, Money.text(limit, player));
        }
        BankAccount account = account(player);
        if (account.checking < amount) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        account.checking -= amount;
        CashHelper.give(player, amount);
        record(player, account, TransactionType.WITHDRAWAL, -amount, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_WITHDREW, Money.text(amount, player));
    }

    /** Transfers money to another online player (LAN). */
    public static OperationResult transfer(ServerPlayer sender, String recipientName, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        String name = recipientName == null ? "" : recipientName.trim();
        ServerPlayer recipient = name.isEmpty() ? null : sender.server.getPlayerList().getPlayerByName(name);
        if (recipient == null) {
            return OperationResult.fail(LCLang.BANK_TRANSFER_OFFLINE, name);
        }
        if (recipient == sender) {
            return OperationResult.fail(LCLang.BANK_TRANSFER_SELF);
        }
        BankAccount from = account(sender);
        BankAccount to = account(recipient);
        if (from.checking < amount) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        if (!fits(to.checking, amount)) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        String senderName = sender.getGameProfile().getName();
        String recipientDisplay = recipient.getGameProfile().getName();
        from.checking -= amount;
        to.checking += amount;
        record(sender, from, TransactionType.TRANSFER_OUT, -amount, recipientDisplay);
        record(recipient, to, TransactionType.TRANSFER_IN, amount, senderName);
        sync(sender);
        sync(recipient);
        LCNetwork.sendToPlayer(recipient, new ToastPayload(
                Component.translatable(LCLang.BANK_TRANSFER_RECEIVED_TITLE),
                Component.translatable(LCLang.BANK_TRANSFER_RECEIVED, senderName, Money.text(amount, recipient))));
        return OperationResult.ok(LCLang.BANK_TRANSFER_SENT, Money.text(amount, sender), recipientDisplay);
    }

    public static OperationResult toSavings(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        BankAccount account = account(player);
        if (account.checking < amount) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        if (!fits(account.savings, amount)) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        account.checking -= amount;
        account.savings += amount;
        record(player, account, TransactionType.SAVINGS_IN, -amount, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_TO_SAVINGS, Money.text(amount, player));
    }

    public static OperationResult fromSavings(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        BankAccount account = account(player);
        if (account.savings < amount) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT_SAVINGS);
        }
        if (!fits(account.checking, amount)) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        account.savings -= amount;
        account.checking += amount;
        record(player, account, TransactionType.SAVINGS_OUT, amount, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_FROM_SAVINGS, Money.text(amount, player));
    }

    public static OperationResult takeLoan(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        BankAccount account = account(player);
        long available = Math.max(0L, LCGameplayConfig.ECONOMY.maxLoanAmount.get() - account.loanDebt);
        if (amount > available) {
            return OperationResult.fail(LCLang.BANK_LOAN_LIMIT, Money.text(available, player));
        }
        if (!fits(account.checking, amount)) {
            return OperationResult.fail(LCLang.BANK_BALANCE_FULL);
        }
        account.loanDebt += amount;
        account.checking += amount;
        record(player, account, TransactionType.LOAN_TAKEN, amount, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_LOAN_TAKEN, Money.text(amount, player));
    }

    public static OperationResult repayLoan(ServerPlayer player, long amount) {
        if (!isValid(amount)) {
            return OperationResult.fail(LCLang.BANK_INVALID_AMOUNT);
        }
        BankAccount account = account(player);
        if (account.loanDebt <= 0) {
            return OperationResult.fail(LCLang.BANK_NO_LOAN);
        }
        long payment = Math.min(amount, account.loanDebt);
        if (account.checking < payment) {
            return OperationResult.fail(LCLang.BANK_INSUFFICIENT);
        }
        account.checking -= payment;
        account.loanDebt -= payment;
        record(player, account, TransactionType.LOAN_REPAID, -payment, "");
        sync(player);
        return OperationResult.ok(LCLang.BANK_LOAN_REPAID, Money.text(payment, player), Money.text(account.loanDebt, player));
    }

    // ---------------------------------------------------------------- Used by other systems (shops, jobs…)

    /** Charges the checking account. Returns {@code false} without changes if funds are insufficient. */
    public static boolean charge(ServerPlayer player, long amount, TransactionType type, String detail) {
        BankAccount account = account(player);
        if (amount < 0 || account.checking < amount) {
            return false;
        }
        account.checking -= amount;
        record(player, account, type, -amount, detail);
        sync(player);
        return true;
    }

    /** Credits the checking account. Returns {@code false} without changes if the balance would overflow. */
    public static boolean credit(ServerPlayer player, long amount, TransactionType type, String detail) {
        BankAccount account = account(player);
        if (amount < 0 || !fits(account.checking, amount)) {
            return false;
        }
        account.checking += amount;
        record(player, account, type, amount, detail);
        sync(player);
        return true;
    }

    /**
     * Collects a fine: the checking account pays what it can and the rest is added to the loan debt (the bank
     * pays the police and lends the difference). Always succeeds.
     */
    public static void chargeFine(ServerPlayer player, long amount) {
        if (amount <= 0) {
            return;
        }
        BankAccount account = account(player);
        long fromChecking = Math.min(account.checking, amount);
        account.checking -= fromChecking;
        long rest = amount - fromChecking;
        if (rest > 0) {
            account.loanDebt = BankAccount.clamp(account.loanDebt + rest);
        }
        record(player, account, TransactionType.FINE, -amount, "");
        sync(player);
    }

    // ---------------------------------------------------------------- Commands (/money)

    public static void adminSet(ServerPlayer player, long amount) {
        BankAccount account = account(player);
        long target = BankAccount.clamp(amount);
        long delta = target - account.checking;
        account.checking = target;
        record(player, account, TransactionType.ADMIN, delta, "");
        sync(player);
    }

    /** Takes up to {@code amount}; returns the amount actually taken. */
    public static long adminTake(ServerPlayer player, long amount) {
        BankAccount account = account(player);
        long taken = Math.min(account.checking, Math.max(0L, amount));
        account.checking -= taken;
        record(player, account, TransactionType.ADMIN, -taken, "");
        sync(player);
        return taken;
    }

    // ---------------------------------------------------------------- Daily processing and sync

    /**
     * Applies savings and loan interest for every in-game day elapsed since the last update.
     *
     * @param catchUp {@code true} on login: elapsed days are capped by {@code economy.maxCatchUpDays}
     * @return whether the account changed
     */
    public static boolean processDays(ServerPlayer player, boolean catchUp) {
        BankAccount account = account(player);
        long today = GameCalendar.day(player.server);
        if (account.lastProcessedDay < 0 || today < account.lastProcessedDay) {
            // First run, or time was turned back with /time set: restart counting from today.
            account.lastProcessedDay = today;
            return false;
        }
        long elapsed = today - account.lastProcessedDay;
        if (elapsed == 0) {
            return false;
        }
        account.lastProcessedDay = today;
        long days = Math.min(elapsed, MAX_DAYS_PER_UPDATE);
        if (catchUp) {
            days = Math.min(days, LCGameplayConfig.ECONOMY.maxCatchUpDays.get());
        }
        double savingsRate = LCGameplayConfig.ECONOMY.savingsDailyInterestPercent.get();
        double loanRate = LCGameplayConfig.ECONOMY.loanDailyInterestPercent.get();
        long savingsInterest = 0L;
        long loanInterest = 0L;
        for (long i = 0; i < days; i++) {
            long s = Math.min(Money.percentOf(account.savings, savingsRate, RoundingMode.DOWN), Money.MAX_AMOUNT - account.savings);
            account.savings += s;
            savingsInterest += s;
            long l = Math.min(Money.percentOf(account.loanDebt, loanRate, RoundingMode.UP), Money.MAX_AMOUNT - account.loanDebt);
            account.loanDebt += l;
            loanInterest += l;
        }
        if (savingsInterest > 0) {
            record(player, account, TransactionType.SAVINGS_INTEREST, savingsInterest, "");
        }
        if (loanInterest > 0) {
            record(player, account, TransactionType.LOAN_INTEREST, -loanInterest, "");
        }
        return savingsInterest > 0 || loanInterest > 0;
    }

    /** Sends the full account state (and current cash) to the owner's client. */
    public static void sync(ServerPlayer player) {
        BankAccount account = account(player);
        LCNetwork.sendToPlayer(player, new BankSyncPayload(
                account.checking, account.savings, account.loanDebt, CashHelper.countCash(player),
                LCGameplayConfig.ECONOMY.maxLoanAmount.get(),
                LCGameplayConfig.ECONOMY.maxCashWithdrawal.get(),
                LCGameplayConfig.ECONOMY.savingsDailyInterestPercent.get(),
                LCGameplayConfig.ECONOMY.loanDailyInterestPercent.get(),
                account.recentHistory(SYNC_HISTORY_SIZE)));
    }

    private static void record(ServerPlayer player, BankAccount account, TransactionType type, long amount, String detail) {
        account.record(new Transaction(GameCalendar.day(player.server), type, amount, detail),
                LCGameplayConfig.ECONOMY.transactionHistorySize.get());
    }

    private static boolean isValid(long amount) {
        return amount > 0 && amount <= Money.MAX_AMOUNT;
    }

    private static boolean fits(long balance, long amount) {
        return balance <= Money.MAX_AMOUNT - amount;
    }
}
