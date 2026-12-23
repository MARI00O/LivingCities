package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.family.FamilyGenetics;
import dev.livingcities.family.FamilyNeed;
import dev.livingcities.family.FamilySelfTest;
import dev.livingcities.family.FamilyService;
import dev.livingcities.family.Household;
import dev.livingcities.family.WeddingCeremony;
import dev.livingcities.lang.LCLang;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.social.SocialService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * {@code /lc family …} – test helpers for families (operators):
 * <ul>
 *     <li>{@code status} – the player's family in one line</li>
 *     <li>{@code engage} – the nearest citizen becomes the fiancé(e), without ring or relationship</li>
 *     <li>{@code wedding} – start the wedding ceremony where the player stands (same as the family screen)</li>
 *     <li>{@code marry} – marry the fiancé(e) (or the nearest citizen) at once, without ceremony</li>
 *     <li>{@code adopt} – a child of 6 joins the family without the fee</li>
 *     <li>{@code baby} – the baby arrives now (needs a spouse)</li>
 *     <li>{@code grow <years>} – all children grow older</li>
 *     <li>{@code day [n]} – live n family days at once (meals, groceries, needs)</li>
 *     <li>{@code needs <value>} – set every need of every member</li>
 *     <li>{@code home} – move the family into the home again and hand out the beds</li>
 *     <li>{@code selftest} – check the family rules on a free home (works from the console)</li>
 * </ul>
 */
public final class FamilyCommand {
    private static final double NEAR = 8.0D;

    private FamilyCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("family")
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("engage").executes(ctx -> engage(ctx.getSource())))
                .then(Commands.literal("wedding").executes(ctx -> wedding(ctx.getSource())))
                .then(Commands.literal("marry").executes(ctx -> marry(ctx.getSource())))
                .then(Commands.literal("adopt").executes(ctx -> adopt(ctx.getSource())))
                .then(Commands.literal("baby").executes(ctx -> baby(ctx.getSource())))
                .then(Commands.literal("grow")
                        .then(Commands.argument("years", IntegerArgumentType.integer(1, 30))
                                .executes(ctx -> grow(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "years")))))
                .then(Commands.literal("day").executes(ctx -> days(ctx.getSource(), 1))
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 30))
                                .executes(ctx -> days(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "days")))))
                .then(Commands.literal("needs")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, FamilyNeed.MAX))
                                .executes(ctx -> needs(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "value")))))
                .then(Commands.literal("home").executes(ctx -> home(ctx.getSource())))
                .then(Commands.literal("selftest").executes(ctx -> {
                    List<String> lines = FamilySelfTest.run(ctx.getSource().getServer());
                    lines.forEach(line -> ctx.getSource().sendSuccess(() -> Component.literal(line), false));
                    return lines.stream().anyMatch(line -> line.startsWith("FAIL")) ? 0 : 1;
                }));
    }

    private static Component nameOrDash(ServerPlayer player, @Nullable dev.livingcities.citizen.CitizenId id) {
        if (id == null) {
            return Component.literal("—");
        }
        return CitizenManager.get(player.server, id).map(record -> FamilyService.displayName(player.server, record, player.getUUID()))
                .orElse(Component.literal("—"));
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        PropertyInfo home = FamilyService.homeInfo(player.server, household);
        Component homeText = home == null ? Component.literal("—")
                : home.labelWithCity(dev.livingcities.citizen.name.CitizenNames.languageOf(player));
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_STATUS, player.getDisplayName(), nameOrDash(player, household.spouse()),
                nameOrDash(player, household.fiance()), household.children().size(), homeText, household.pantry()), false);
        return 1;
    }

    @Nullable
    private static CitizenEntity nearest(ServerPlayer player) {
        List<CitizenEntity> around = player.serverLevel().getEntitiesOfClass(CitizenEntity.class, player.getBoundingBox().inflate(NEAR),
                entity -> !entity.isFamilyMember() && entity.record() != null && entity.record().age() >= FamilyService.ADULT_AGE);
        return around.stream().min(Comparator.comparingDouble(entity -> entity.distanceToSqr(player))).orElse(null);
    }

    private static int engage(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CitizenEntity citizen = nearest(player);
        if (citizen == null) {
            source.sendFailure(Component.translatable(LCLang.CMD_FAMILY_NO_CITIZEN));
            return 0;
        }
        CitizenRecord record = citizen.record();
        Household household = FamilyService.household(player);
        if (household.spouse() != null) {
            source.sendFailure(Component.translatable(LCLang.CMD_FAMILY_ALREADY_MARRIED));
            return 0;
        }
        FamilyService.engageForTest(player, record);
        SocialService.relationship(player, record).setFlag(FamilyService.FLAG_ENGAGED, true);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_ENGAGED, FamilyService.displayName(player.server, record, player.getUUID())), false);
        return 1;
    }

    private static int wedding(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Component error = WeddingCeremony.start(player);
        if (error != null) {
            source.sendFailure(error);
            return 0;
        }
        return 1;
    }

    private static int marry(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        if (household.spouse() != null) {
            source.sendFailure(Component.translatable(LCLang.CMD_FAMILY_ALREADY_MARRIED));
            return 0;
        }
        CitizenRecord record = household.fiance() == null ? null : CitizenManager.get(player.server, household.fiance()).orElse(null);
        if (record == null) {
            CitizenEntity citizen = nearest(player);
            record = citizen == null ? null : citizen.record();
        }
        if (record == null) {
            source.sendFailure(Component.translatable(LCLang.CMD_FAMILY_NO_CITIZEN));
            return 0;
        }
        if (WeddingCeremony.isRunning(player.getUUID())) {
            source.sendFailure(Component.translatable(LCLang.FAMILY_ERROR_WEDDING_RUNNING));
            return 0;
        }
        FamilyService.marry(player.server, player.getUUID(), player.getGameProfile().getName(), record);
        CitizenRecord spouse = record;
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_MARRIED, FamilyService.displayName(player.server, spouse, player.getUUID())), false);
        return 1;
    }

    private static int adopt(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        Component blocker = FamilyService.childBlocker(player.server, household);
        if (blocker != null) {
            source.sendFailure(blocker);
            return 0;
        }
        RandomSource random = player.getRandom();
        Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
        CitizenRecord child = FamilyService.addChild(player.server, household, CitizenName.random(random), gender, 6,
                FamilyGenetics.randomChild(random, gender), true);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_CHILD_ADDED, FamilyService.displayName(player.server, child, player.getUUID())), false);
        return 1;
    }

    private static int baby(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        if (household.babyDueDay() < 0) {
            Component blocker = FamilyService.babyBlocker(player.server, household);
            if (blocker != null) {
                source.sendFailure(blocker);
                return 0;
            }
        }
        FamilyService.deliverBabyNow(player.server, household);
        return 1;
    }

    private static int grow(CommandSourceStack source, int years) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        FamilyService.growForTest(player.server, household, years);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_GROWN, years), false);
        return household.children().size();
    }

    private static int days(CommandSourceStack source, int days) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        FamilyService.passDaysForTest(player.server, household, days);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_DAYS, days), false);
        return days;
    }

    private static int needs(CommandSourceStack source, int value) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        for (Household.Member member : household.members()) {
            for (FamilyNeed need : FamilyNeed.values()) {
                member.setNeed(need, value);
            }
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_NEEDS, value), false);
        return household.members().size();
    }

    private static int home(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Household household = FamilyService.household(player);
        PropertyInfo info = FamilyService.homeInfo(player.server, household);
        if (info == null || !FamilyService.moveIn(player.server, household)) {
            source.sendFailure(Component.translatable(LCLang.FAMILY_ERROR_NO_HOME));
            return 0;
        }
        int beds = FamilyService.bedsIn(player.serverLevel(), info).size();
        int members = household.members().size();
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FAMILY_HOME, beds, members).withStyle(
                beds >= members ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
        return 1;
    }
}
