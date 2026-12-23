package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.business.BusinessEvent;
import dev.livingcities.business.BusinessRecord;
import dev.livingcities.business.BusinessRole;
import dev.livingcities.business.BusinessService;
import dev.livingcities.business.BusinessType;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * {@code /lc business ...}: test player businesses.
 * <ul>
 *     <li>{@code list [player]} – businesses a player owns, co-owns or works at</li>
 *     <li>{@code info} – the business where you stand (or your first one): account, staff, people, last day</li>
 *     <li>{@code open} – open the business screen for it</li>
 *     <li>{@code day [n]} – work off n business days at once (as if they had passed)</li>
 *     <li>{@code cash <dollars>} – add (or with a negative amount take) money from the business account</li>
 *     <li>{@code event <type>} – force the event of the next business day</li>
 *     <li>{@code selftest} – check the business bookkeeping on a free shop and office (works from the console)</li>
 *     <li>{@code presence <minutes>} – count you as having been inside the business for that long today</li>
 * </ul>
 */
public final class BusinessCommand {
    private BusinessCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("business")
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> list(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                .then(Commands.literal("open").executes(ctx -> {
                    BusinessRecord record = here(ctx.getSource());
                    if (record == null) {
                        return 0;
                    }
                    BusinessService.open(ctx.getSource().getPlayerOrException(), record.id());
                    return 1;
                }))
                .then(Commands.literal("day")
                        .executes(ctx -> days(ctx.getSource(), 1))
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                .executes(ctx -> days(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "days")))))
                .then(Commands.literal("cash")
                        .then(Commands.argument("dollars", IntegerArgumentType.integer(-10_000_000, 10_000_000))
                                .executes(ctx -> cash(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "dollars")))))
                .then(Commands.literal("event")
                        .then(Commands.argument("event", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(BusinessEvent.FORCEABLE).map(e -> e.name().toLowerCase(Locale.ROOT)), builder))
                                .executes(ctx -> event(ctx.getSource(), StringArgumentType.getString(ctx, "event")))))
                .then(Commands.literal("selftest").executes(ctx -> {
                    List<String> lines = dev.livingcities.business.BusinessSelfTest.run(ctx.getSource().getServer());
                    lines.forEach(line -> ctx.getSource().sendSuccess(() -> Component.literal(line), false));
                    return lines.stream().anyMatch(line -> line.startsWith("FAIL")) ? 0 : 1;
                }))
                .then(Commands.literal("presence")
                        .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 1_000))
                                .executes(ctx -> presence(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "minutes")))));
    }

    /** The business where the player stands, else their first one; tells the player if there is none. */
    @Nullable
    private static BusinessRecord here(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<PropertyInfo> info = PropertyCatalog.at(player.serverLevel(), player.blockPosition());
        BusinessRecord record = info.map(found -> BusinessService.business(source.getServer(), found.id())).orElse(null);
        if (record == null) {
            List<BusinessRecord> mine = BusinessService.of(source.getServer(), player.getUUID());
            record = mine.isEmpty() ? null : mine.get(0);
        }
        if (record == null) {
            source.sendFailure(Component.translatable(LCLang.CMD_BUSINESS_NONE));
        }
        return record;
    }

    private static Component label(CommandSourceStack source, BusinessRecord record) {
        PropertyInfo info = PropertyCatalog.get(source.getServer(), record.id());
        return info == null ? Component.literal(record.id().toString()) : info.label();
    }

    private static int list(CommandSourceStack source, ServerPlayer player) {
        List<BusinessRecord> records = BusinessService.of(source.getServer(), player.getUUID());
        if (records.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_LIST_EMPTY, player.getDisplayName()), false);
            return 0;
        }
        for (BusinessRecord record : records) {
            BusinessRole role = record.role(player.getUUID());
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_LIST_ENTRY, record.id().toString(), label(source, record),
                    role == null ? Component.literal("?") : role.component(),
                    Money.format(record.balance(), Money.styleOf(source))), false);
        }
        return records.size();
    }

    private static int info(CommandSourceStack source) throws CommandSyntaxException {
        BusinessRecord record = here(source);
        if (record == null) {
            return 0;
        }
        PropertyInfo info = PropertyCatalog.get(source.getServer(), record.id());
        BusinessType type = info == null ? null : BusinessType.of(info);
        Money.Style style = Money.styleOf(source);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_INFO, label(source, record),
                type == null ? Component.literal("?") : type.component(), record.ownerName(),
                Money.format(record.balance(), style), record.staff().size(), record.coOwners().size(), record.employees().size(),
                record.payoutPercent()), false);
        if (!record.history().isEmpty()) {
            BusinessRecord.DayReport last = record.history().get(0);
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_LAST_DAY, last.day() + 1,
                    Money.format(last.income(), style), Money.format(last.expenses(), style), Money.format(last.profit(), style),
                    last.customers(), last.sales(), last.event().component()), false);
        }
        return 1;
    }

    private static int days(CommandSourceStack source, int days) throws CommandSyntaxException {
        BusinessRecord record = here(source);
        if (record == null) {
            return 0;
        }
        BusinessService.simulate(source.getServer(), record, days);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_DAYS, label(source, record), days,
                Money.format(record.balance(), Money.styleOf(source))), true);
        return days;
    }

    private static int cash(CommandSourceStack source, int dollars) throws CommandSyntaxException {
        BusinessRecord record = here(source);
        if (record == null) {
            return 0;
        }
        BusinessService.adjustBalance(source.getServer(), record, dollars * 100L);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_CASH, label(source, record),
                Money.format(record.balance(), Money.styleOf(source))), true);
        return 1;
    }

    private static int event(CommandSourceStack source, String name) throws CommandSyntaxException {
        BusinessEvent event = Arrays.stream(BusinessEvent.FORCEABLE).filter(e -> e.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (event == null) {
            source.sendFailure(Component.translatable(LCLang.CMD_BUSINESS_UNKNOWN_EVENT, name));
            return 0;
        }
        BusinessRecord record = here(source);
        if (record == null) {
            return 0;
        }
        BusinessService.forceEvent(source.getServer(), record, event);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_EVENT, event.component(), label(source, record)), true);
        return 1;
    }

    private static int presence(CommandSourceStack source, int minutes) throws CommandSyntaxException {
        BusinessRecord record = here(source);
        if (record == null) {
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        if (record.role(player.getUUID()) == null) {
            source.sendFailure(Component.translatable(LCLang.BUSINESS_NOT_FOUND));
            return 0;
        }
        BusinessService.setPresence(source.getServer(), record, player.getUUID(), minutes * 1200);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_BUSINESS_PRESENCE, minutes, label(source, record)), true);
        return 1;
    }
}
