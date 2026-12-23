package dev.livingcities.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.livingcities.economy.BankAccount;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.OptionalLong;

/**
 * {@code /money balance [player]}, {@code /money give|take|set <players> <amount>}.
 * <p>
 * Uses vanilla permission level 2, i.e. "Allow Cheats" in single-player or the LAN host with cheats on.
 * No custom permission system is involved. Amounts accept {@code 150}, {@code 12.50} or {@code 12,50}.
 */
public final class MoneyCommand {
    private static final int CHEATS_LEVEL = 2;
    private static final SimpleCommandExceptionType INVALID_AMOUNT =
            new SimpleCommandExceptionType(Component.translatable(LCLang.CMD_INVALID_AMOUNT));

    private enum Mode { GIVE, TAKE, SET }

    private MoneyCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("money")
                .then(Commands.literal("balance")
                        .executes(ctx -> balance(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(CHEATS_LEVEL))
                                .executes(ctx -> balance(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(modify("give", Mode.GIVE))
                .then(modify("take", Mode.TAKE))
                .then(modify("set", Mode.SET)));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> modify(String name, Mode mode) {
        return Commands.literal(name)
                .requires(source -> source.hasPermission(CHEATS_LEVEL))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("amount", StringArgumentType.word())
                                .executes(ctx -> modify(ctx, mode))));
    }

    private static int balance(CommandSourceStack source, ServerPlayer player) {
        BankAccount account = BankService.account(player);
        Money.Style style = Money.styleOf(source);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BALANCE, player.getDisplayName(),
                Money.text(account.checking(), style), Money.text(account.savings(), style),
                Money.text(account.loanDebt(), style)), false);
        return (int) Math.min(Integer.MAX_VALUE, account.checking() / 100);
    }

    private static int modify(CommandContext<CommandSourceStack> ctx, Mode mode) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        OptionalLong parsed = Money.parse(StringArgumentType.getString(ctx, "amount"));
        if (parsed.isEmpty() || (mode != Mode.SET && parsed.getAsLong() <= 0)) {
            throw INVALID_AMOUNT.create();
        }
        long amount = parsed.getAsLong();
        Money.Style style = Money.styleOf(source);
        for (ServerPlayer target : targets) {
            switch (mode) {
                case GIVE -> {
                    if (!BankService.credit(target, amount, TransactionType.ADMIN, "")) {
                        source.sendFailure(Component.translatable(LCLang.BANK_BALANCE_FULL));
                        continue;
                    }
                    source.sendSuccess(() -> Component.translatable(LCLang.CMD_GIVE, Money.text(amount, style),
                            target.getDisplayName()), true);
                }
                case TAKE -> {
                    long taken = BankService.adminTake(target, amount);
                    source.sendSuccess(() -> Component.translatable(LCLang.CMD_TAKE, Money.text(taken, style),
                            target.getDisplayName()), true);
                }
                case SET -> {
                    BankService.adminSet(target, amount);
                    source.sendSuccess(() -> Component.translatable(LCLang.CMD_SET, target.getDisplayName(),
                            Money.text(amount, style)), true);
                }
            }
        }
        return targets.size();
    }
}
