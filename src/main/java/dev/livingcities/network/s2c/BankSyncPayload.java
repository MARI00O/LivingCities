package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.economy.Transaction;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot of the player's bank account plus the bank terms the client needs for display.
 * Sent on login, respawn and after every change.
 */
public record BankSyncPayload(long checking, long savings, long loanDebt, long cash,
                              long maxLoan, long maxWithdrawal, double savingsRatePercent, double loanRatePercent,
                              List<Transaction> history) implements CustomPacketPayload {
    public static final Type<BankSyncPayload> TYPE = new Type<>(LivingCities.id("bank_sync"));
    private static final int MAX_HISTORY = 64;

    public static final StreamCodec<FriendlyByteBuf, BankSyncPayload> STREAM_CODEC =
            StreamCodec.ofMember(BankSyncPayload::write, BankSyncPayload::read);

    public BankSyncPayload {
        history = List.copyOf(history);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarLong(checking);
        buf.writeVarLong(savings);
        buf.writeVarLong(loanDebt);
        buf.writeVarLong(cash);
        buf.writeVarLong(maxLoan);
        buf.writeVarLong(maxWithdrawal);
        buf.writeDouble(savingsRatePercent);
        buf.writeDouble(loanRatePercent);
        int size = Math.min(history.size(), MAX_HISTORY);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Transaction.STREAM_CODEC.encode(buf, history.get(i));
        }
    }

    private static BankSyncPayload read(FriendlyByteBuf buf) {
        long checking = buf.readVarLong();
        long savings = buf.readVarLong();
        long loanDebt = buf.readVarLong();
        long cash = buf.readVarLong();
        long maxLoan = buf.readVarLong();
        long maxWithdrawal = buf.readVarLong();
        double savingsRate = buf.readDouble();
        double loanRate = buf.readDouble();
        int size = Math.min(buf.readVarInt(), MAX_HISTORY);
        List<Transaction> history = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            history.add(Transaction.STREAM_CODEC.decode(buf));
        }
        return new BankSyncPayload(checking, savings, loanDebt, cash, maxLoan, maxWithdrawal, savingsRate, loanRate, history);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BankSyncPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleBankSync(payload);
    }
}
