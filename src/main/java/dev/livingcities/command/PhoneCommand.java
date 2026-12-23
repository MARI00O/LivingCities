package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.phone.PhoneDebug;
import dev.livingcities.phone.PhoneSelfTest;
import dev.livingcities.phone.PhoneTier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * {@code /lc phone …} – test helpers for the smartphone (operators):
 * <ul>
 *     <li>{@code status} – the player's phone, number, conversations, orders</li>
 *     <li>{@code give <lite|plus|pro>} – a new phone</li>
 *     <li>{@code charge <percent>} – set the battery</li>
 *     <li>{@code text [chat|quest|invite]} – the best citizen friend texts now</li>
 *     <li>{@code news} – generate today's city news again</li>
 *     <li>{@code deliver} – online orders arrive now</li>
 *     <li>{@code selftest} – check the phone systems (works from the console)</li>
 * </ul>
 */
public final class PhoneCommand {
    private PhoneCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("phone")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PhoneDebug.status(player).forEach(line -> ctx.getSource().sendSuccess(() -> Component.literal(line), false));
                    return 1;
                }))
                .then(Commands.literal("give")
                        .then(Commands.argument("model", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("lite", "plus", "pro"), builder))
                                .executes(ctx -> give(ctx.getSource(), StringArgumentType.getString(ctx, "model")))))
                .then(Commands.literal("charge")
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> {
                                    int percent = IntegerArgumentType.getInteger(ctx, "percent");
                                    boolean ok = PhoneDebug.charge(ctx.getSource().getPlayerOrException(), percent);
                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Battery set to " + percent + "%" : "No phone"), false);
                                    return ok ? 1 : 0;
                                })))
                .then(Commands.literal("text").executes(ctx -> text(ctx.getSource(), "chat"))
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("chat", "quest", "invite"), builder))
                                .executes(ctx -> text(ctx.getSource(), StringArgumentType.getString(ctx, "kind")))))
                .then(Commands.literal("news").executes(ctx -> {
                    PhoneDebug.news(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("City news generated"), true);
                    return 1;
                }))
                .then(Commands.literal("deliver").executes(ctx -> {
                    int count = PhoneDebug.deliverNow(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.literal(count + " order(s) will arrive now"), false);
                    return count;
                }))
                .then(Commands.literal("selftest").executes(ctx -> {
                    List<String> lines = PhoneSelfTest.run(ctx.getSource().getServer());
                    lines.forEach(line -> ctx.getSource().sendSuccess(() -> Component.literal(line), false));
                    return lines.stream().anyMatch(line -> line.startsWith("FAIL")) ? 0 : 1;
                }));
    }

    private static int give(CommandSourceStack source, String model) throws CommandSyntaxException {
        PhoneTier tier;
        try {
            tier = PhoneTier.valueOf(model.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Unknown model: " + model + " (lite, plus, pro)"));
            return 0;
        }
        PhoneDebug.give(source.getPlayerOrException(), tier);
        source.sendSuccess(() -> Component.literal("Smartphone " + tier.id() + " given"), false);
        return 1;
    }

    private static int text(CommandSourceStack source, String kind) throws CommandSyntaxException {
        Component name = PhoneDebug.text(source.getPlayerOrException(), kind);
        if (name == null) {
            source.sendFailure(Component.literal("You know no citizen yet: talk to one first"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Text from ").append(name), false);
        return 1;
    }
}
