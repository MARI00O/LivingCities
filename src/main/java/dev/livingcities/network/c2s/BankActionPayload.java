package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.economy.atm.AtmMenu;
import dev.livingcities.economy.card.DebitCardItem;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.PayloadChecks;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An ATM operation requested from the ATM screen.
 *
 * @param containerId id of the open ATM menu
 * @param action      operation
 * @param amount      amount in cents
 * @param recipient   recipient name for {@link Action#TRANSFER}, otherwise empty
 */
public record BankActionPayload(int containerId, Action action, long amount, String recipient) implements CustomPacketPayload {
    public static final Type<BankActionPayload> TYPE = new Type<>(LivingCities.id("bank_action"));

    public static final StreamCodec<ByteBuf, BankActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BankActionPayload::containerId,
            LCStreamCodecs.ofEnum(Action.values()), BankActionPayload::action,
            ByteBufCodecs.VAR_LONG, BankActionPayload::amount,
            ByteBufCodecs.stringUtf8(16), BankActionPayload::recipient,
            BankActionPayload::new);

    public enum Action {
        DEPOSIT, WITHDRAW, TRANSFER, TO_SAVINGS, FROM_SAVINGS, TAKE_LOAN, REPAY_LOAN
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BankActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof AtmMenu menu) || menu.containerId != payload.containerId()) {
            return;
        }
        if (!menu.stillValid(player) || !PayloadChecks.canReach(player, menu.pos())) {
            return;
        }
        OperationResult result;
        if (!DebitCardItem.hasOwnCard(player)) {
            result = OperationResult.fail(LCLang.ATM_NEED_CARD);
        } else {
            result = switch (payload.action()) {
                case DEPOSIT -> BankService.deposit(player, payload.amount());
                case WITHDRAW -> BankService.withdraw(player, payload.amount());
                case TRANSFER -> BankService.transfer(player, payload.recipient(), payload.amount());
                case TO_SAVINGS -> BankService.toSavings(player, payload.amount());
                case FROM_SAVINGS -> BankService.fromSavings(player, payload.amount());
                case TAKE_LOAN -> BankService.takeLoan(player, payload.amount());
                case REPAY_LOAN -> BankService.repayLoan(player, payload.amount());
            };
        }
        LCSounds.Effect feedback = !result.success() ? LCSounds.ATM_ERROR : switch (payload.action()) {
            case WITHDRAW -> LCSounds.ATM_CASH;
            case DEPOSIT -> LCSounds.ATM_DEPOSIT;
            default -> LCSounds.ATM_DONE;
        };
        feedback.play(player.level(), menu.pos(), .38F);
        LCNetwork.sendToPlayer(player, FeedbackPayload.of(result));
    }
}
