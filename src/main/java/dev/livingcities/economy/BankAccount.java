package dev.livingcities.economy;

import dev.livingcities.data.SchemaVersions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A player's bank account, stored as a player data attachment (saved with the player, kept on death).
 * Only {@link BankService} mutates it, always on the logical server.
 */
public final class BankAccount {
    /** Older saves have no "schema" field and are read as schema 1 (the layout has not changed since). */
    public static final Codec<BankAccount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema", SchemaVersions.BANK_ACCOUNT).forGetter(a -> SchemaVersions.BANK_ACCOUNT),
            Codec.BOOL.optionalFieldOf("opened", false).forGetter(a -> a.opened),
            Codec.LONG.optionalFieldOf("checking", 0L).forGetter(a -> a.checking),
            Codec.LONG.optionalFieldOf("savings", 0L).forGetter(a -> a.savings),
            Codec.LONG.optionalFieldOf("loan_debt", 0L).forGetter(a -> a.loanDebt),
            Codec.LONG.optionalFieldOf("last_processed_day", -1L).forGetter(a -> a.lastProcessedDay),
            Transaction.CODEC.listOf().optionalFieldOf("history", List.of()).forGetter(a -> List.copyOf(a.history))
    ).apply(instance, (schema, opened, checking, savings, loanDebt, lastProcessedDay, history) ->
            new BankAccount(opened, checking, savings, loanDebt, lastProcessedDay, history)));

    boolean opened;
    long checking;
    long savings;
    long loanDebt;
    long lastProcessedDay;
    private final ArrayDeque<Transaction> history;

    public BankAccount() {
        this(false, 0L, 0L, 0L, -1L, List.of());
    }

    private BankAccount(boolean opened, long checking, long savings, long loanDebt, long lastProcessedDay,
                        List<Transaction> history) {
        this.opened = opened;
        this.checking = clamp(checking);
        this.savings = clamp(savings);
        this.loanDebt = clamp(loanDebt);
        this.lastProcessedDay = lastProcessedDay;
        this.history = new ArrayDeque<>(history);
    }

    public long checking() {
        return checking;
    }

    public long savings() {
        return savings;
    }

    public long loanDebt() {
        return loanDebt;
    }

    /** Up to {@code max} transactions, newest first. */
    public List<Transaction> recentHistory(int max) {
        List<Transaction> result = new ArrayList<>(Math.min(max, history.size()));
        Iterator<Transaction> it = history.descendingIterator();
        while (it.hasNext() && result.size() < max) {
            result.add(it.next());
        }
        return result;
    }

    void record(Transaction transaction, int maxSize) {
        history.addLast(transaction);
        while (history.size() > maxSize) {
            history.removeFirst();
        }
    }

    static long clamp(long value) {
        return Math.max(0L, Math.min(Money.MAX_AMOUNT, value));
    }
}
