package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.livingcities.economy.Money;
import dev.livingcities.job.Employment;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.JobService;
import dev.livingcities.job.PlayerJobs;
import dev.livingcities.lang.LCLang;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /lc job ...}: test and administer jobs.
 * <ul>
 *     <li>{@code list} – all loaded job definitions</li>
 *     <li>{@code status [player]} – held jobs and the current shift</li>
 *     <li>{@code hire <job> [player]} – hire at the nearest workplace, skipping requirements</li>
 *     <li>{@code quit <job>}, {@code clockin <job>} (ignores the clock and the place), {@code clockout}</li>
 *     <li>{@code level <job> <n>}, {@code xp <job> <n>}, {@code strike <job>}</li>
 *     <li>{@code task} – finish the current task; {@code center} – open the Job Center screen here</li>
 * </ul>
 */
public final class JobCommand {
    private static final SuggestionProvider<CommandSourceStack> JOBS = (context, builder) -> SharedSuggestionProvider.suggestResource(
            JobService.jobIds(context.getSource().getServer()), builder);

    private JobCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("job")
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> status(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("hire")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .executes(ctx -> hire(ctx, ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> hire(ctx, EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("quit")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .executes(ctx -> result(ctx.getSource(),
                                        JobService.quit(ctx.getSource().getPlayerOrException(), job(ctx))))))
                .then(Commands.literal("clockin")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .executes(ctx -> result(ctx.getSource(),
                                        JobService.clockIn(ctx.getSource().getPlayerOrException(), job(ctx), true)))))
                .then(Commands.literal("clockout")
                        .executes(ctx -> result(ctx.getSource(), JobService.clockOut(ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("level")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, JobDefinition.MAX_LEVELS))
                                        .executes(ctx -> held(ctx, JobService.setLevel(ctx.getSource().getPlayerOrException(), job(ctx),
                                                IntegerArgumentType.getInteger(ctx, "level") - 1))))))
                .then(Commands.literal("xp")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(-100_000, 100_000))
                                        .executes(ctx -> held(ctx, JobService.addXp(ctx.getSource().getPlayerOrException(), job(ctx),
                                                IntegerArgumentType.getInteger(ctx, "amount")))))))
                .then(Commands.literal("strike")
                        .then(Commands.argument("job", ResourceLocationArgument.id()).suggests(JOBS)
                                .executes(ctx -> held(ctx, JobService.addStrike(ctx.getSource().getPlayerOrException(), job(ctx))))))
                .then(Commands.literal("task")
                        .executes(ctx -> result(ctx.getSource(), JobService.completeTask(ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("visitor")
                        .executes(ctx -> result(ctx.getSource(), dev.livingcities.job.JobVisitors.callNow(ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("center")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            JobService.openCenter(player, player.blockPosition());
                            return 1;
                        }));
    }

    private static ResourceLocation job(CommandContext<CommandSourceStack> ctx) {
        return ResourceLocationArgument.getId(ctx, "job");
    }

    private static int result(CommandSourceStack source, boolean success) {
        if (success) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_DONE), true);
            return 1;
        }
        source.sendFailure(Component.translatable(LCLang.CMD_JOB_FAILED));
        return 0;
    }

    /** Result of an admin change that needs the player to hold the job. */
    private static int held(CommandContext<CommandSourceStack> ctx, boolean success) throws CommandSyntaxException {
        if (success) {
            ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_DONE), true);
            return 1;
        }
        ctx.getSource().sendFailure(Component.translatable(LCLang.CMD_JOB_NOT_HELD,
                ctx.getSource().getPlayerOrException().getDisplayName(), job(ctx).toString()));
        return 0;
    }

    private static int list(CommandSourceStack source) {
        var ids = JobService.jobIds(source.getServer());
        if (ids.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_JOB_LIST_EMPTY));
            return 0;
        }
        for (ResourceLocation id : ids) {
            JobDefinition definition = JobService.definition(source.getServer(), id);
            if (definition == null) {
                continue;
            }
            String hours = GameCalendar.formatHour(definition.shift().start()) + "–" + GameCalendar.formatHour(definition.shift().end());
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_LIST_ENTRY, id.toString(), definition.name(),
                    definition.task().type().component(), hours), false);
        }
        return ids.size();
    }

    private static int status(CommandSourceStack source, ServerPlayer player) {
        PlayerJobs jobs = JobService.data(source.getServer()).find(player.getUUID());
        if (jobs == null || jobs.jobs.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_STATUS_NONE, player.getDisplayName()), false);
        } else {
            for (Employment employment : jobs.jobs) {
                JobDefinition definition = JobService.definition(source.getServer(), employment.job);
                Component name = definition == null ? Component.literal(employment.job.toString()) : definition.name();
                Component title = definition == null ? Component.literal(Integer.toString(employment.level + 1))
                        : definition.level(employment.level).title();
                source.sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_STATUS_ENTRY, name, title, employment.xp,
                        employment.shifts, employment.strikes, Money.text(employment.earned, player),
                        employment.workplace.label(source.getServer(), dev.livingcities.citizen.name.CitizenNames.languageOf(player))), false);
            }
        }
        Component shift = JobService.shiftSummary(player.getUUID());
        if (shift != null) {
            source.sendSuccess(() -> shift.copy().withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    private static int hire(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        CommandSourceStack source = ctx.getSource();
        ResourceLocation id = job(ctx);
        JobDefinition definition = JobService.definition(source.getServer(), id);
        if (definition == null) {
            source.sendFailure(Component.translatable(LCLang.CMD_JOB_UNKNOWN, id.toString()));
            return 0;
        }
        Component blocker = JobService.blocker(player, id, definition);
        if (blocker != null) {
            source.sendFailure(blocker);
            return 0;
        }
        JobService.hire(player, id, definition, JobService.nearestWorkplace(player, definition), null);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_JOB_HIRED, player.getDisplayName(), definition.name()), true);
        return 1;
    }
}
