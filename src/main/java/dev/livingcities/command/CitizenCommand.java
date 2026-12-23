package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.OutfitSamples;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.CitizenInfo;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.StreetChat;
import dev.livingcities.city.CityPedestrians;
import net.minecraft.core.Direction;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** {@code /lc citizen spawn|list|info|remove|chat|preview}. */
public final class CitizenCommand {
    private static final int PAGE_SIZE = 10;
    private static final double INFO_RANGE = 8.0D;

    private static final DynamicCommandExceptionType BAD_AGE =
            new DynamicCommandExceptionType(name -> Component.translatable(LCLang.CMD_CITIZEN_BAD_AGE, name));
    private static final DynamicCommandExceptionType NOT_FOUND =
            new DynamicCommandExceptionType(id -> Component.translatable(LCLang.CMD_CITIZEN_NOT_FOUND, id));
    private static final DynamicCommandExceptionType AMBIGUOUS =
            new DynamicCommandExceptionType(id -> Component.translatable(LCLang.CMD_CITIZEN_AMBIGUOUS, id));
    private static final SimpleCommandExceptionType NONE_NEARBY =
            new SimpleCommandExceptionType(Component.translatable(LCLang.CMD_CITIZEN_NONE_NEARBY));

    static final SuggestionProvider<CommandSourceStack> IDS = (ctx, builder) -> SharedSuggestionProvider.suggest(
            CitizenManager.all(ctx.getSource().getServer()).stream().map(record -> record.id().shortId()), builder);
    private static final SuggestionProvider<CommandSourceStack> AGES = (ctx, builder) -> SharedSuggestionProvider.suggest(
            Arrays.stream(AgeGroup.values()).map(AgeGroup::getSerializedName), builder);

    private CitizenCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("citizen")
                .then(Commands.literal("preview")
                        .executes(ctx -> outfits(ctx.getSource(), false, 0))
                        .then(Commands.argument("pair", IntegerArgumentType.integer(1, OutfitSamples.PAIRS))
                                .executes(ctx -> outfits(ctx.getSource(), false, IntegerArgumentType.getInteger(ctx, "pair"))))
                        .then(Commands.literal("clear").executes(ctx -> outfits(ctx.getSource(), true, 0))))
                .then(Commands.literal("chat").executes(ctx -> chat(ctx.getSource())))
                .then(Commands.literal("spawn")
                        .executes(ctx -> spawn(ctx.getSource(), 1, null))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 20))
                                .executes(ctx -> spawn(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "count"), null))
                                .then(Commands.argument("age", StringArgumentType.word())
                                        .suggests(AGES)
                                        .executes(ctx -> spawn(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "count"),
                                                age(StringArgumentType.getString(ctx, "age")))))))
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx.getSource(), 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> list(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource(), nearest(ctx.getSource())))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(IDS)
                                .executes(ctx -> info(ctx.getSource(), find(ctx, "id")))))
                .then(Commands.literal("remove")
                        .then(Commands.literal("all")
                                .executes(ctx -> removeAll(ctx.getSource())))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(IDS)
                                .executes(ctx -> remove(ctx.getSource(), find(ctx, "id")))));
    }

    /** Show exactly one pair per player without using a slot in the population. */
    private static int outfits(CommandSourceStack source, boolean clear, int pair) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        var owner = player.getUUID();
        var prior = new ArrayList<CitizenEntity>();
        for (ServerLevel world : level.getServer().getAllLevels()) {
            for (Entity entity : world.getAllEntities()) {
                if (entity instanceof CitizenEntity sample && sample.previewOf(owner)) prior.add(sample);
            }
        }
        if (clear) {
            prior.forEach(Entity::discard);
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_OUTFIT_CLEAR), false);
            return prior.size();
        }
        Direction forward = player.getDirection();
        BlockPos center = player.blockPosition().relative(forward, 3);
        List<BlockPos> places = List.of(center.relative(forward.getCounterClockWise()), center.relative(forward.getClockWise()));
        if (places.stream().anyMatch(pos -> !previewSpace(level, pos, prior)
                || !level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty())) {
            source.sendFailure(Component.translatable(LCLang.CMD_STREET_SPACE));
            return 0;
        }
        var fresh = new ArrayList<CitizenEntity>(2);
        for (BlockPos pos : places) {
            CitizenEntity sample = LCEntities.CITIZEN.get().create(level);
            if (sample == null) break;
            if (pair == 0) sample.prepareOutfitPreview(owner, fresh.isEmpty() ? Gender.MALE : Gender.FEMALE);
            else sample.prepareOutfitPreview(owner, OutfitSamples.get(2 * (pair - 1) + fresh.size()));
            float yaw = forward.getOpposite().toYRot();
            sample.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
            sample.setYBodyRot(yaw);
            sample.setYHeadRot(yaw);
            if (!level.addFreshEntity(sample) || sample.isRemoved()) break;
            fresh.add(sample);
        }
        if (fresh.size() != 2) {
            fresh.forEach(Entity::discard);
            source.sendFailure(Component.translatable(LCLang.CMD_STREET_SPACE));
            return 0;
        }
        prior.forEach(Entity::discard);
        source.sendSuccess(() -> pair == 0 ? Component.translatable(LCLang.CMD_OUTFIT_SHOW)
                : Component.translatable(LCLang.CMD_OUTFIT_PAIR, pair, OutfitSamples.PAIRS), false);
        return 2;
    }

    /** Preview a conversation in front of the player without changing any permanent citizen. */
    private static int chat(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        Direction forward = player.getDirection();
        BlockPos center = player.blockPosition().relative(forward, 3);
        BlockPos left = center.relative(forward.getCounterClockWise());
        BlockPos right = center.relative(forward.getClockWise());
        if (previewSpace(level, left) && previewSpace(level, center) && previewSpace(level, right)) {
            CitizenEntity a = CityPedestrians.spawn(level.getServer(), level, left, AgeGroup.ADULT);
            CitizenEntity b = CityPedestrians.spawn(level.getServer(), level, right, AgeGroup.ADULT);
            if (a != null && b != null && player.hasLineOfSight(a) && player.hasLineOfSight(b)
                    && StreetChat.startDemo(a, b)) {
                source.sendSuccess(() -> Component.translatable(LCLang.CMD_STREET_PREVIEW), false);
                return 1;
            }
            if (a != null) CitizenManager.remove(level.getServer(), a.citizenId());
            if (b != null) CitizenManager.remove(level.getServer(), b.citizenId());
        }
        source.sendFailure(Component.translatable(LCLang.CMD_STREET_SPACE));
        return 0;
    }

    private static boolean previewSpace(ServerLevel level, BlockPos pos) {
        return previewSpace(level, pos, List.of());
    }

    private static boolean previewSpace(ServerLevel level, BlockPos pos, List<CitizenEntity> ignored) {
        return level.isLoaded(pos) && level.isPositionEntityTicking(pos) && CitizenPlaces.isStandable(level, pos)
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new AABB(pos).expandTowards(0, 1, 0), e -> !ignored.contains(e)).isEmpty();
    }

    private static AgeGroup age(String name) throws CommandSyntaxException {
        AgeGroup group = AgeGroup.byName(name.toLowerCase(java.util.Locale.ROOT));
        if (group == null) {
            throw BAD_AGE.create(name);
        }
        return group;
    }

    static CitizenRecord find(CommandContext<CommandSourceStack> ctx, String argument) throws CommandSyntaxException {
        String id = StringArgumentType.getString(ctx, argument);
        List<CitizenRecord> matches = CitizenManager.findByPrefix(ctx.getSource().getServer(), id);
        if (matches.isEmpty()) {
            throw NOT_FOUND.create(id);
        }
        if (matches.size() > 1) {
            throw AMBIGUOUS.create(id);
        }
        return matches.get(0);
    }

    /** The citizen the player looks at within range, otherwise the closest one. */
    static CitizenRecord nearest(CommandSourceStack source) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        Vec3 origin = source.getEntity() != null ? source.getEntity().getEyePosition() : source.getPosition();
        Vec3 look = source.getEntity() != null ? source.getEntity().getViewVector(1.0F) : null;
        List<CitizenEntity> around = level.getEntitiesOfClass(CitizenEntity.class, new AABB(origin, origin).inflate(INFO_RANGE),
                entity -> entity.isAlive() && entity.record() != null);
        CitizenEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (CitizenEntity citizen : around) {
            Vec3 toCitizen = citizen.getBoundingBox().getCenter().subtract(origin);
            double distance = toCitizen.length();
            if (distance > INFO_RANGE) {
                continue;
            }
            double score = distance;
            if (look != null && distance > 1.0E-4D && look.dot(toCitizen.scale(1.0D / distance)) > 0.97D) {
                score -= 100.0D; // looked at
            }
            if (score < bestScore) {
                bestScore = score;
                best = citizen;
            }
        }
        if (best == null) {
            throw NONE_NEARBY.create();
        }
        return best.record();
    }

    // ------------------------------------------------------------------------------------------------ spawn

    private static int spawn(CommandSourceStack source, int count, AgeGroup group) {
        ServerLevel level = source.getLevel();
        MinecraftServer server = source.getServer();
        RandomSource random = level.getRandom();
        Vec3 center = source.getPosition();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (!CitizenManager.canCreate(server)) {
                break;
            }
            CitizenEntity citizen = LCEntities.CITIZEN.get().create(level);
            if (citizen == null) {
                break;
            }
            Vec3 pos = spawnPos(level, center, count == 1 ? 0 : 3, random);
            citizen.moveTo(pos.x, pos.y, pos.z, random.nextFloat() * 360.0F, 0.0F);
            citizen.requestAgeGroup(group);
            EventHooks.finalizeMobSpawn(citizen, level, level.getCurrentDifficultyAt(BlockPos.containing(pos)), MobSpawnType.COMMAND, null);
            if (level.addFreshEntity(citizen) && !citizen.isRemoved() && citizen.citizenId() != null) {
                spawned++;
            }
        }
        int result = spawned;
        if (result > 0) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITIZEN_SPAWNED, result), true);
        }
        if (result < count) {
            source.sendFailure(Component.translatable(LCLang.CITIZEN_LIMIT, CitizenManager.cap()));
        }
        return result;
    }

    private static Vec3 spawnPos(ServerLevel level, Vec3 center, int spread, RandomSource random) {
        if (spread == 0) {
            return center;
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = Mth.floor(center.x) + random.nextInt(spread * 2 + 1) - spread;
            int z = Mth.floor(center.z) + random.nextInt(spread * 2 + 1) - spread;
            BlockPos ground = CitizenPlaces.groundNear(level, x, z, Mth.floor(center.y));
            if (ground != null) {
                return Vec3.atBottomCenterOf(ground);
            }
        }
        return center;
    }

    // ------------------------------------------------------------------------------------------------ list / info

    private static int list(CommandSourceStack source, int page) {
        MinecraftServer server = source.getServer();
        String language = CitizenNames.languageOf(source);
        List<CitizenRecord> records = new ArrayList<>(CitizenManager.all(server));
        if (records.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITIZEN_LIST_EMPTY), false);
            return 0;
        }
        records.sort(Comparator.comparing(record -> record.displayName(server.registryAccess(), language)));
        int pages = (records.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int shown = Math.min(page, pages);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITIZEN_LIST_HEADER, records.size(), CitizenManager.cap(),
                shown, pages).withStyle(ChatFormatting.YELLOW), false);
        for (int i = (shown - 1) * PAGE_SIZE; i < Math.min(records.size(), shown * PAGE_SIZE); i++) {
            CitizenRecord record = records.get(i);
            boolean loaded = CitizenManager.entity(server, record.id()).isPresent();
            String id = record.id().shortId();
            MutableComponent idText = Component.literal("[" + id + "]").withStyle(style -> style
                    .withColor(loaded ? ChatFormatting.GREEN : ChatFormatting.GRAY)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/lc citizen info " + id))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(LCLang.CMD_CITIZEN_LIST_HOVER))));
            Component line = Component.translatable(LCLang.CMD_CITIZEN_LIST_ENTRY, idText,
                    Component.literal(record.displayName(server.registryAccess(), language)).withStyle(ChatFormatting.GOLD),
                    record.occupation().component(), CitizenInfo.activity(server, record).component());
            source.sendSuccess(() -> line, false);
        }
        return records.size();
    }

    private static int info(CommandSourceStack source, CitizenRecord record) {
        for (Component line : CitizenInfo.describe(source.getServer(), record, CitizenNames.languageOf(source))) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    // ------------------------------------------------------------------------------------------------ remove

    private static int remove(CommandSourceStack source, CitizenRecord record) {
        MinecraftServer server = source.getServer();
        Component name = Component.literal(record.displayName(server.registryAccess(), CitizenNames.languageOf(source)));
        CitizenManager.remove(server, record.id());
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITIZEN_REMOVED, name, record.id().shortId()), true);
        return 1;
    }

    private static int removeAll(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        List<CitizenRecord> records = new ArrayList<>(CitizenManager.all(server));
        for (CitizenRecord record : records) {
            CitizenManager.remove(server, record.id());
        }
        // Remove leftover entities whose records were already gone (e.g. copied in from another world).
        for (ServerLevel level : server.getAllLevels()) {
            List<CitizenEntity> leftovers = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof CitizenEntity citizen && citizen.record() == null) {
                    leftovers.add(citizen);
                }
            }
            leftovers.forEach(Entity::discard);
        }
        int removed = records.size();
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITIZEN_REMOVED_ALL, removed), true);
        return removed;
    }
}
