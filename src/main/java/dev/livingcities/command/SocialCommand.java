package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenInfo;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.quest.QuestDefinition;
import dev.livingcities.quest.QuestInstance;
import dev.livingcities.quest.QuestService;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.ReputationLevel;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Cheat commands for testing Stage 4: {@code /lc relationship}, {@code /lc reputation}, {@code /lc quest},
 * {@code /lc crime} and {@code /lc police}. They act on the executing player and, where needed, on the citizen
 * they look at (or one given by id).
 */
public final class SocialCommand {
    private static final DynamicCommandExceptionType UNKNOWN_QUEST =
            new DynamicCommandExceptionType(id -> Component.translatable(LCLang.CMD_QUEST_UNKNOWN, id));
    private static final SimpleCommandExceptionType NOT_LOADED =
            new SimpleCommandExceptionType(Component.translatable(LCLang.CMD_NEEDS_LOADED));

    private static final SuggestionProvider<CommandSourceStack> QUEST_IDS = (ctx, builder) -> SharedSuggestionProvider.suggestResource(
            QuestService.definitions(ctx.getSource().getServer()).map(registry -> registry.keySet().stream().toList()).orElse(List.of()),
            builder);

    private SocialCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> relationship() {
        return Commands.literal("relationship")
                .then(Commands.literal("get")
                        .executes(ctx -> relationshipInfo(ctx.getSource(), CitizenCommand.nearest(ctx.getSource())))
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                .executes(ctx -> relationshipInfo(ctx.getSource(), CitizenCommand.find(ctx, "id")))))
                .then(Commands.literal("friendship")
                        .then(Commands.argument("value", IntegerArgumentType.integer(RelationshipData.MIN_FRIENDSHIP, RelationshipData.MAX_FRIENDSHIP))
                                .executes(ctx -> setFriendship(ctx, CitizenCommand.nearest(ctx.getSource())))
                                .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                        .executes(ctx -> setFriendship(ctx, CitizenCommand.find(ctx, "id"))))))
                .then(Commands.literal("romance")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, RelationshipData.MAX_ROMANCE))
                                .executes(ctx -> setRomance(ctx, CitizenCommand.nearest(ctx.getSource())))
                                .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                        .executes(ctx -> setRomance(ctx, CitizenCommand.find(ctx, "id"))))))
                .then(Commands.literal("partner")
                        .executes(ctx -> makePartner(ctx.getSource(), CitizenCommand.nearest(ctx.getSource())))
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                .executes(ctx -> makePartner(ctx.getSource(), CitizenCommand.find(ctx, "id")))))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx.getSource(), CitizenCommand.nearest(ctx.getSource())))
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                .executes(ctx -> reset(ctx.getSource(), CitizenCommand.find(ctx, "id")))));
    }

    static LiteralArgumentBuilder<CommandSourceStack> reputation() {
        return Commands.literal("reputation")
                .then(Commands.literal("get").executes(ctx -> reputationInfo(ctx.getSource())))
                .then(Commands.literal("set")
                        .then(Commands.argument("value", IntegerArgumentType.integer(SocialService.MIN_REPUTATION, SocialService.MAX_REPUTATION))
                                .executes(ctx -> setReputation(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "value"), false))))
                .then(Commands.literal("add")
                        .then(Commands.argument("value", IntegerArgumentType.integer(-2_000, 2_000))
                                .executes(ctx -> setReputation(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "value"), true))));
    }

    static LiteralArgumentBuilder<CommandSourceStack> quest() {
        return Commands.literal("quest")
                .then(Commands.literal("list").executes(ctx -> listQuests(ctx.getSource())))
                .then(Commands.literal("ids").executes(ctx -> listIds(ctx.getSource())))
                .then(Commands.literal("start")
                        .then(Commands.argument("quest", net.minecraft.commands.arguments.ResourceLocationArgument.id()).suggests(QUEST_IDS)
                                .executes(ctx -> startQuest(ctx, CitizenCommand.nearest(ctx.getSource())))
                                .then(Commands.argument("id", StringArgumentType.word()).suggests(CitizenCommand.IDS)
                                        .executes(ctx -> startQuest(ctx, CitizenCommand.find(ctx, "id"))))))
                .then(Commands.literal("complete").executes(ctx -> {
                    int count = QuestService.completeAll(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_COMPLETED, count), true);
                    return count;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    int count = QuestService.clear(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_CLEARED, count), true);
                    return count;
                }));
    }

    static LiteralArgumentBuilder<CommandSourceStack> crime() {
        return Commands.literal("crime")
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    CrimeService.clear(player);
                    ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_CRIME_CLEARED, player.getDisplayName()), true);
                    return 1;
                }))
                .then(Commands.literal("fine")
                        .then(Commands.argument("cents", LongArgumentType.longArg(0L, 1_000_000_000L)).executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            long cents = LongArgumentType.getLong(ctx, "cents");
                            CrimeService.setFine(player, cents);
                            ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_CRIME_FINE, player.getDisplayName(),
                                    Money.text(cents, Money.styleOf(ctx.getSource()))), true);
                            return 1;
                        })));
    }

    static LiteralArgumentBuilder<CommandSourceStack> police() {
        return Commands.literal("police")
                .then(Commands.literal("spawn").executes(ctx -> spawnOfficer(ctx.getSource())));
    }

    // ------------------------------------------------------------------------------------------------ relationship

    private static Component name(CommandSourceStack source, CitizenRecord record) throws CommandSyntaxException {
        return DialogueService.nameOf(source.getServer(), record, source.getPlayerOrException());
    }

    private static int relationshipInfo(CommandSourceStack source, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RelationshipData data = SocialService.relationship(player, record);
        Component name = name(source, record);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_REL_INFO, player.getDisplayName(), name,
                data.level().component(), data.friendship(), data.romance()), false);
        return data.friendship();
    }

    private static int setFriendship(CommandContext<CommandSourceStack> ctx, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int value = IntegerArgumentType.getInteger(ctx, "value");
        SocialService.relationship(player, record).setFriendship(value);
        Component name = name(ctx.getSource(), record);
        ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_REL_SET, player.getDisplayName(), name, value), true);
        return value;
    }

    private static int setRomance(CommandContext<CommandSourceStack> ctx, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int value = IntegerArgumentType.getInteger(ctx, "value");
        RelationshipData data = SocialService.relationship(player, record);
        data.addRomance(value - data.romance());
        Component name = name(ctx.getSource(), record);
        ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_REL_ROMANCE, player.getDisplayName(), name, value), true);
        return value;
    }

    private static int makePartner(CommandSourceStack source, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RelationshipData data = SocialService.relationship(player, record);
        if (data.bond() == null && (SocialService.partnerOf(source.getServer(), player.getUUID()).isPresent()
                || SocialService.partnerOf(source.getServer(), record.id()).isPresent())) {
            source.sendFailure(Component.translatable(LCLang.CMD_REL_PARTNER_TAKEN));
            return 0;
        }
        data.setFriendship(Math.max(data.friendship(), 70));
        data.setBond(Relationship.PARTNER);
        Component name = name(source, record);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_REL_PARTNER, name, player.getDisplayName()), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RelationshipData data = SocialService.relationship(player, record);
        data.setBond(null);
        data.setFriendship(0);
        data.addRomance(-RelationshipData.MAX_ROMANCE);
        data.calmDown();
        Component name = name(source, record);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_REL_RESET, name, player.getDisplayName()), true);
        return 1;
    }

    // ------------------------------------------------------------------------------------------------ reputation

    private static int reputationInfo(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CityRef city = CityLookup.cityAt(player.serverLevel(), player.blockPosition());
        int value = SocialService.reputation(player, city);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_REP_INFO, player.getDisplayName(),
                CityLookup.name(source.getServer(), city, CitizenNames.languageOf(player)), value, ReputationLevel.of(value).component()), false);
        return value;
    }

    private static int setReputation(CommandSourceStack source, int value, boolean add) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CityRef city = CityLookup.cityAt(player.serverLevel(), player.blockPosition());
        if (add) {
            SocialService.addReputation(source.getServer(), player.getUUID(), city, value);
        } else {
            SocialService.setReputation(source.getServer(), player.getUUID(), city, value);
        }
        int result = SocialService.reputation(player, city);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_REP_SET, player.getDisplayName(),
                CityLookup.name(source.getServer(), city, CitizenNames.languageOf(player)), result), true);
        return result;
    }

    // ------------------------------------------------------------------------------------------------ quests

    private static int listQuests(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<QuestInstance> quests = QuestService.data(source.getServer()).of(player.getUUID());
        if (quests.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_LIST_EMPTY, player.getDisplayName()), false);
            return 0;
        }
        long day = GameCalendar.day(source.getServer());
        for (QuestInstance quest : quests) {
            QuestDefinition definition = QuestService.definition(source.getServer(), quest.quest());
            Component title = definition == null ? Component.literal("?") : definition.title();
            long days = Math.max(0L, quest.deadlineDay() - day);
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_LIST_ENTRY, quest.quest().toString(), title,
                    quest.stage().getSerializedName(), days), false);
        }
        return quests.size();
    }

    private static int listIds(CommandSourceStack source) {
        String ids = QuestService.definitions(source.getServer())
                .map(registry -> registry.keySet().stream().map(ResourceLocation::toString).sorted().collect(Collectors.joining(", ")))
                .orElse("");
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_IDS, ids), false);
        return 1;
    }

    private static int startQuest(CommandContext<CommandSourceStack> ctx, CitizenRecord record) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ResourceLocation id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(ctx, "quest");
        if (QuestService.definition(ctx.getSource().getServer(), id) == null) {
            throw UNKNOWN_QUEST.create(id.toString());
        }
        CitizenEntity citizen = CitizenManager.entity(ctx.getSource().getServer(), record.id()).orElseThrow(NOT_LOADED::create);
        QuestService.AcceptResult result = QuestService.forceStart(player, citizen, record, id);
        if (result.error() != null) {
            ctx.getSource().sendFailure(Component.translatable(LCLang.CMD_QUEST_START_FAILED, id.toString(), result.error()));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_QUEST_STARTED, result.title(), player.getDisplayName()), true);
        return 1;
    }

    // ------------------------------------------------------------------------------------------------ police

    private static int spawnOfficer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        if (!CitizenManager.canCreate(source.getServer())) {
            source.sendFailure(Component.translatable(LCLang.CITIZEN_LIMIT, CitizenManager.cap()));
            return 0;
        }
        BlockPos post = player.blockPosition();
        GlobalPos workplace = GlobalPos.of(level.dimension(), post);
        CitizenRecord record = CitizenFactory.createOfficer(source.getServer(), level.getRandom(), workplace, workplace);
        CitizenManager.register(source.getServer(), record);
        CitizenEntity officer = LCEntities.CITIZEN.get().create(level);
        if (officer == null) {
            CitizenManager.remove(source.getServer(), record.id());
            return 0;
        }
        officer.assignRecord(record.id());
        officer.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        if (!level.addFreshEntity(officer)) {
            CitizenManager.remove(source.getServer(), record.id());
            return 0;
        }
        Component name = name(source, record);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_POLICE_SPAWNED, name, CitizenInfo.pos(workplace)), true);
        return 1;
    }
}
