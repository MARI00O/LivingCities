package dev.livingcities.furniture;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.economy.card.DebitCardItem;
import dev.livingcities.furniture.FurnitureType.Form;
import dev.livingcities.furniture.FurnitureType.Use;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.JobService;
import dev.livingcities.job.Workplace;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.phone.PhoneCalls;
import dev.livingcities.shop.ShopBlockEntity;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.livingcities.registry.LCSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * What working furniture does (Stage 13): crafting stations, cooking, water, drinks, vending, music, instruments,
 * clocks, games, sports equipment, bins and the warmth of fireplaces. Called by {@link FurnitureBlock}; every piece
 * keeps working without a block entity (state lives in the block state or in scheduled ticks).
 */
public final class FurnitureUses {
    /**
     * Ticks between two warmth pulses of a lit fireplace.
     */
    public static final int WARMTH_INTERVAL = 40;
    /**
     * Silence between two radio songs, in ticks.
     */
    private static final int MUSIC_GAP = 60;
    private static final List<net.minecraft.world.item.Item> SNACKS = List.of(Items.COOKIE, Items.BREAD, Items.APPLE,
            Items.BAKED_POTATO, Items.HONEY_BOTTLE, Items.PUMPKIN_PIE, Items.MELON_SLICE);

    private static final long TRAINING_COOLDOWN = 100L;
    private static final long TRAINING_TIMER = 2400L;
    private static final long WATER_COOLER_COOLDOWN = 200L;
    private static final Map<UUID, Long> COOLER_LAST_USE = new HashMap<>();

    public static void onLogout (UUID playerId) {
        TRAINING_STATS.remove(playerId);
        COOLER_LAST_USE.remove(playerId);
    }
    public static void  clearAll() {
        TRAINING_STATS.clear();
        COOLER_LAST_USE.clear();
    }

    private record TrainingStats(long lastTrainingTick, int sets) {
    }

    private static final Map<UUID, TrainingStats> TRAINING_STATS = new HashMap<>();

    private FurnitureUses() {
    }

    // ------------------------------------------------------------------------------------------------ with an item

    /**
     * Uses of the held item on a piece (cooking, filling); anything else falls through to {@link #use}.
     */
    public static ItemInteractionResult useItem(FurnitureType type, ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                Player player, InteractionHand hand) {
        return switch (type.use()) {
            case COOK -> cook(type, stack, state, level, pos, player);
            case WATER -> fill(type, stack, level, pos, player, hand);
            default -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        };
    }

    private static ItemInteractionResult cook(FurnitureType type, ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<ItemStack> result = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess()))
                .or(() -> level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level)
                        .map(holder -> holder.value().assemble(input, level.registryAccess())))
                .filter(cooked -> !cooked.isEmpty());
        if (result.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (type.form() == Form.TOGGLE && !state.getValue(FurnitureBlock.LIT)) {
            if (!level.isClientSide()) {
                actionBar(player, Component.translatable(LCLang.FURNITURE_USE_SWITCH_ON));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            ItemStack cooked = result.get().copy();
            player.getCooldowns().addCooldown(stack.getItem(), LCGameplayConfig.FURNITURE.cookCooldownTicks.get());
            stack.consume(1, player);
            Component name = cooked.getHoverName();
            if (!player.getInventory().add(cooked)) {
                player.drop(cooked, false);
            }
            FurnitureSounds.cooking(type.id()).play(level, pos, 0.48F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 6, 0.2D, 0.05D, 0.2D, 0.01D);
            }
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_COOKED, name));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemInteractionResult fill(FurnitureType type, ItemStack stack, Level level, BlockPos pos, Player player,
                                              InteractionHand hand) {
        ItemStack filled;
        LCSounds.Effect sound;
        if (stack.is(Items.BUCKET) && !type.id().equals("water_cooler")) {
            filled = new ItemStack(Items.WATER_BUCKET);
            sound = LCSounds.WATER_FLOW;
        } else if (stack.is(Items.GLASS_BOTTLE)) {
            filled = PotionContents.createItemStack(Items.POTION, Potions.WATER);
            sound = LCSounds.WATER_BOTTLE;
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, filled));
            sound.play(level, pos, 0.47F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    // ------------------------------------------------------------------------------------------------ empty hand

    /**
     * The use of a piece clicked without a special item; {@code PASS} if it has none.
     */
    public static InteractionResult use(FurnitureType type, Block block, BlockState state, Level level, BlockPos pos, Player player,
                                        BlockHitResult hit) {
        Use use = type.use();
        if (use == Use.REGISTER) {
            // The counter remains the only source of offers, stock, ownership and opening hours.
            if (player.isShiftKeyDown() || !(level.getBlockEntity(pos.below()) instanceof ShopBlockEntity counter)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                counter.open(serverPlayer);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (use == Use.NONE || use == Use.COOK || (use == Use.WATER && !type.id().equals("water_cooler")) || use == Use.MUSIC) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel server)) {
            return InteractionResult.PASS;
        }
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        switch (use) {
            case CRAFT ->
                    player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new Crafting(id, inventory, access, block),
                            Component.translatable("container.crafting")));
            case LOOM -> {
                if (player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new Loom(id, inventory, access, block),
                        Component.translatable("container.loom"))).isPresent()) {
                    LCSounds.STITCH.play(server, pos, .35F);
                }
            }
            case CARTOGRAPHY ->
                    player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new Cartography(id, inventory, access, block),
                            Component.translatable("container.cartography_table")));
            case TRASH ->
                    player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new Trash(id, inventory, access, block),
                            Component.translatable(LCLang.FURNITURE_USE_TRASH_TITLE)));
            case COFFEE -> drink(serverPlayer, pos, true);
            case TEA -> drink(serverPlayer, pos, false);
            case WATER -> drinkWater(serverPlayer, server, pos);
            case SNACK -> vend(serverPlayer, pos, LCGameplayConfig.FURNITURE.snackPrice.get(),
                    new ItemStack(SNACKS.get(server.random.nextInt(SNACKS.size()))), type);
            case GUMBALL ->
                    vend(serverPlayer, pos, LCGameplayConfig.FURNITURE.gumballPrice.get(), new ItemStack(Items.SWEET_BERRIES), type);
            case INSTRUMENT -> play(type, state, server, pos, hit);
            case CLOCK -> clock(serverPlayer, server, pos, type);
            case CALENDAR -> calendar(serverPlayer, server, pos);
            case NOTICE -> noticeBoard(serverPlayer, server, pos, state);
            case ARCADE -> arcade(serverPlayer, server, pos);
            case DARTS -> darts(serverPlayer, server, pos);
            case CARDIO, STRENGTH -> workout(serverPlayer, server, pos, type);
            default -> {
                return InteractionResult.PASS;
            }
        }
        return InteractionResult.CONSUME;
    }

    private static void drink(ServerPlayer player, BlockPos pos, boolean coffee) {
        if (coffee) {
            int ticks = LCGameplayConfig.FURNITURE.coffeeSeconds.get() * 20;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, 0));
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, LCGameplayConfig.FURNITURE.teaSeconds.get() * 20, 0));
        }
        player.getFoodData().eat(1, 0.2F);
        (coffee ? LCSounds.ESPRESSO : LCSounds.KETTLE_POUR).play(player.level(), pos, 0.47F);
        actionBar(player, Component.translatable(coffee ? LCLang.FURNITURE_USE_COFFEE : LCLang.FURNITURE_USE_TEA));
    }

    private static void drinkWater(ServerPlayer player, ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        UUID playerId = player.getUUID();
        Long prev = COOLER_LAST_USE.get(playerId);
        if (prev != null && now - prev < WATER_COOLER_COOLDOWN) {
            long secondsLeft = (WATER_COOLER_COOLDOWN - (now - prev) + 19) / 20;
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_COOLER_COOLDOWN, secondsLeft).withStyle(ChatFormatting.YELLOW));
            return;
        }
        COOLER_LAST_USE.put(playerId, now);
        player.getFoodData().eat(1, 0.25F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.55F, 1.05F);
        level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5D, pos.getY() + 0.76D, pos.getZ() + 0.5D, 5, 0.14D, 0.08D, 0.14D, 0.02D);
        actionBar(player, Component.translatable(LCLang.FURNITURE_USE_COOLER_DRINK).withStyle(ChatFormatting.AQUA));
    }

    private static void vend(ServerPlayer player, BlockPos pos, long price, ItemStack goods, FurnitureType type) {
        if (!pay(player, price, type)) {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_NO_MONEY, Money.text(price, player)).withStyle(ChatFormatting.RED));
            player.playNotifySound(LCSounds.PAYMENT_DECLINED.get(), SoundSource.PLAYERS, 0.34F, 1.0F);
            return;
        }
        Component name = goods.getHoverName();
        if (!player.getInventory().add(goods)) {
            player.drop(goods, false);
        }
        (type.use() == Use.GUMBALL ? LCSounds.GUMBALL_ROLL : LCSounds.VENDING_DROP).play(player.level(), pos, 0.53F);
        actionBar(player, Component.translatable(LCLang.FURNITURE_USE_BOUGHT, name, Money.text(price, player)));
    }

    /**
     * Takes money: cash first, then the player's own debit card. Free uses (price 0) always succeed.
     */
    private static boolean pay(ServerPlayer player, long price, FurnitureType type) {
        if (price <= 0) {
            return true;
        }
        boolean paid = CashHelper.countCash(player) >= price && CashHelper.take(player, price);
        if (!paid && DebitCardItem.hasOwnCard(player)) {
            paid = BankService.charge(player, price, TransactionType.SHOP_PURCHASE, type.id());
        }
        if (paid) {
            BankService.sync(player);
        }
        return paid;
    }

    /**
     * Note from where the front was hit: left (low) to right (high); drums pick a sound by height instead.
     */
    private static void play(FurnitureType type, BlockState state, ServerLevel level, BlockPos pos, BlockHitResult hit) {
        Direction facing = state.getValue(FurnitureBlock.FACING);
        Vec3 local = hit.getLocation().subtract(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        Direction right = facing.getCounterClockWise();
        double across = local.x * right.getStepX() + local.z * right.getStepZ() + 0.5D;
        int note = Math.max(0, Math.min(24, (int) (across * 25.0D)));
        NoteBlockInstrument instrument = type.instrument();
        if (instrument == NoteBlockInstrument.BASEDRUM) {
            double height = local.y;
            instrument = height > 0.75D ? NoteBlockInstrument.HAT : height > 0.45D ? NoteBlockInstrument.SNARE : NoteBlockInstrument.BASEDRUM;
            note = 6 + Math.max(0, Math.min(12, (int) (across * 13.0D)));
        }
        float pitch = NoteBlock.getPitchFromNote(note);
        LCSounds.Effect sample = switch (instrument) {
            case GUITAR -> LCSounds.GUITAR;
            case BASEDRUM -> LCSounds.KICK;
            case SNARE -> LCSounds.SNARE;
            case HAT -> LCSounds.HAT;
            default -> LCSounds.PIANO;
        };
        level.playSound(null, pos, sample.get(), SoundSource.RECORDS, 0.85F, pitch);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 0, note / 24.0D, 0.0D, 0.0D, 1.0D);
        level.gameEvent(null, GameEvent.NOTE_BLOCK_PLAY, pos);
    }

    private static void clock(ServerPlayer player, ServerLevel level, BlockPos pos, FurnitureType type) {
        long dayTime = level.getServer().overworld().getDayTime();
        long day = GameCalendar.dayOf(dayTime);
        Component weekday = Component.translatable(LCLang.WEEKDAYS[GameCalendar.dayOfWeek(day)]);
        actionBar(player, Component.translatable(LCLang.FURNITURE_USE_CLOCK, GameCalendar.formatHour(GameCalendar.hourOf(dayTime)), weekday));
        boolean big = type.form() == Form.TALL;
        (big ? LCSounds.CLOCK_CHIME : LCSounds.CLOCK_TICK).play(level, pos, big ? 0.44F : 0.33F);
    }

    private static void calendar(ServerPlayer player, ServerLevel level, BlockPos pos) {
        long day = GameCalendar.day(level.getServer());
        int weekday = GameCalendar.dayOfWeek(day);
        Component name = Component.translatable(LCLang.WEEKDAYS[weekday]);
        if (GameCalendar.isWeekend(day)) {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_CALENDAR_WEEKEND, day + 1, name));
        } else {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_CALENDAR, day + 1, name, 5 - weekday));
        }
        LCSounds.PAPER_TURN.play(level, pos, 0.37F);
    }

    static int noticeWeather(ServerLevel level) {
        if (level.isThundering()) {
            return 2;
        }
        return level.isRaining() ? 1 : 0;
    }

    static void syncNoticeBoard(ServerLevel level, BlockPos pos, BlockState state) {
        syncNoticeBoard(level, pos, state, CityRegistry.cityAt(level, pos));
    }

    @Nullable
    private static NoticeJob syncNoticeBoard(ServerLevel level, BlockPos pos, BlockState state, Optional<CityRecord> city) {
        if (!state.hasProperty(FurnitureBlock.BOARD_WEATHER) || !state.hasProperty(FurnitureBlock.BOARD_FLYER)) {
            return null;
        }
        MinecraftServer server = level.getServer();
        NoticeJob offer = JobService.definitions(server).map(jobs -> NoticeJob.select(city.orElse(null), pos,
                GameCalendar.day(server), jobs::get, JobService.data(server).all())).orElse(null);
        int weather = noticeWeather(level);
        int flyer = offer == null ? state.getValue(FurnitureBlock.BOARD_FLYER) : offer.flyer();
        if (state.getValue(FurnitureBlock.BOARD_WEATHER) != weather || state.getValue(FurnitureBlock.BOARD_FLYER) != flyer) {
            level.setBlock(pos, state.setValue(FurnitureBlock.BOARD_WEATHER, weather).setValue(FurnitureBlock.BOARD_FLYER, flyer), Block.UPDATE_ALL);
        }
        return offer;
    }

    private static void noticeBoard(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        Optional<CityRecord> city = CityRegistry.cityAt(level, pos);
        NoticeJob offer = syncNoticeBoard(level, pos, state, city);
        LCSounds.PAPER_TURN.play(level, pos, 0.30F);
        MinecraftServer server = level.getServer();
        int weather = noticeWeather(level);
        Workplace workplace = offer != null && offer.plot() != null
                ? Workplace.ofPlot(city.orElseThrow(), offer.plot(), LCGameplayConfig.JOBS.workAreaMargin.get()) : null;
        if (offer != null) {
            // Outside cities the Job Center hires around the board, never around the caller.
            PhoneCalls.rememberVacancy(player, offer.jobId(), workplace != null ? workplace
                    : Workplace.open(level.dimension(), pos, LCGameplayConfig.JOBS.openWorkplaceRadius.get()));
        }

        if (player.isShiftKeyDown()) {
            if (workplace != null) {
                JobDefinition job = offer.job();
                Component label = job.name().copy().append(" — ").append(workplace.label(server, player.getLanguage()));
                LCNetwork.sendToPlayer(player, new WaypointPayload(workplace.anchor(), label, 20 * 120));
                actionBar(player, Component.translatable(LCLang.FURNITURE_NOTICE_WAYPOINT, job.name()).withStyle(ChatFormatting.GREEN));
            } else {
                JobService.openCenter(player, pos);
            }
            return;
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_HEADER).withStyle(ChatFormatting.GOLD));

        var cityName = CityLookup.name(server, city.map(CityRecord::ref).orElse(CityRef.DEFAULT), player.getLanguage()).copy();
        city.flatMap(c -> c.districtAt(pos.getX(), pos.getZ())).ifPresent(d -> cityName.append(" · ").append(d.component()));
        var building = city.flatMap(c -> c.plotAt(pos.getX(), pos.getZ()))
                .filter(plot -> plot.type() == PlotType.APARTMENT_BUILDING);
        var locLine = Component.translatable(LCLang.FURNITURE_NOTICE_DISTRICT, cityName.withStyle(ChatFormatting.WHITE))
                .withStyle(ChatFormatting.GRAY);
        building.ifPresent(plot -> locLine.append(
                Component.translatable(LCLang.FURNITURE_NOTICE_BUILDING, plot.floors(), plot.units().size()).withStyle(ChatFormatting.DARK_GRAY)));
        lines.add(locLine);

        long dayTime = server.overworld().getDayTime();
        long day = GameCalendar.dayOf(dayTime);
        Component weekday = Component.translatable(LCLang.WEEKDAYS[GameCalendar.dayOfWeek(day)]);
        lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_TIME,
                Component.literal(GameCalendar.formatHour(GameCalendar.hourOf(dayTime))).withStyle(ChatFormatting.YELLOW),
                weekday.copy().withStyle(ChatFormatting.WHITE),
                day + 1).withStyle(ChatFormatting.GRAY));

        Component weatherText = switch (weather) {
            case 2 -> Component.translatable(LCLang.FURNITURE_NOTICE_WEATHER_STORM).withStyle(ChatFormatting.RED);
            case 1 -> Component.translatable(LCLang.FURNITURE_NOTICE_WEATHER_RAIN).withStyle(ChatFormatting.AQUA);
            default -> Component.translatable(LCLang.FURNITURE_NOTICE_WEATHER_CLEAR).withStyle(ChatFormatting.GREEN);
        };
        lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_WEATHER, weatherText).withStyle(ChatFormatting.GRAY));

        if (offer != null) {
            JobDefinition job = offer.job();
            long wage = job.levels().isEmpty() ? 0L : job.levels().getFirst().wage();
            lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_JOB,
                    job.name().copy().withStyle(ChatFormatting.YELLOW),
                    Component.literal(offer.phone()).withStyle(ChatFormatting.GRAY)).withStyle(ChatFormatting.GOLD));
            String shiftStr = String.format("%02d:00–%02d:00", job.shift().start(), job.shift().end());
            lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_JOB_PAY,
                    Money.text(wage, player).copy().withStyle(ChatFormatting.GREEN),
                    shiftStr).withStyle(ChatFormatting.GRAY));
            if (workplace != null) {
                int dist = (int) Math.round(Math.sqrt(pos.distSqr(workplace.anchor())));
                lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_JOB_PLACE,
                        workplace.label(server, player.getLanguage()).copy().append(" · ").append(offer.plot().district().component())
                                .withStyle(ChatFormatting.WHITE),
                        dist).withStyle(ChatFormatting.GRAY));
            }
        } else {
            lines.add(Component.translatable(LCLang.CENTER_EMPTY).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(LCLang.FURNITURE_NOTICE_HINT).withStyle(ChatFormatting.DARK_GRAY));

        for (Component line : lines) {
            player.sendSystemMessage(line);
        }
    }

    private static void arcade(ServerPlayer player, ServerLevel level, BlockPos pos) {
        long price = LCGameplayConfig.FURNITURE.arcadePrice.get();
        if (!pay(player, price, FurnitureCatalog.type("arcade_machine"))) {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_NO_MONEY, Money.text(price, player)).withStyle(ChatFormatting.RED));
            player.playNotifySound(LCSounds.PAYMENT_DECLINED.get(), SoundSource.PLAYERS, 0.34F, 1.0F);
            return;
        }
        RandomSource random = level.random;
        boolean prize = random.nextDouble() < LCGameplayConfig.FURNITURE.arcadePrizeChance.get();
        int score = prize ? 90_000 + random.nextInt(10_000) : 100 * (1 + random.nextInt(880));
        if (prize) {
            int xp = LCGameplayConfig.FURNITURE.arcadePrizeXp.get();
            if (xp > 0) {
                ExperienceOrb.award(level, Vec3.atCenterOf(pos).add(0.0D, 0.5D, 0.0D), xp);
            }
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_ARCADE_PRIZE, score, xp).withStyle(ChatFormatting.GOLD));
            LCSounds.ARCADE_PRIZE.play(level, pos, 0.46F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.5D, pos.getZ() + 0.5D, 10, 0.4D, 0.4D, 0.4D, 0.0D);
        } else {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_ARCADE, score));
            LCSounds.ARCADE_SCORE.play(level, pos, 0.42F);
        }
    }

    private static void darts(ServerPlayer player, ServerLevel level, BlockPos pos) {
        RandomSource random = level.random;
        int[] darts = new int[3];
        for (int i = 0; i < 3; i++) {
            float roll = random.nextFloat();
            int sector = 1 + random.nextInt(20);
            darts[i] = roll < 0.05F ? 0 : roll < 0.09F ? 50 : roll < 0.17F ? 25 : roll < 0.25F ? sector * 3 : roll < 0.35F ? sector * 2 : sector;
        }
        int total = darts[0] + darts[1] + darts[2];
        actionBar(player, Component.translatable(LCLang.FURNITURE_USE_DARTS, darts[0], darts[1], darts[2], total)
                .withStyle(total >= 100 ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        LCSounds.DART.play(level, pos, 0.49F);
    }

    private static void workout(ServerPlayer player, ServerLevel level, BlockPos pos, FurnitureType type) {
        boolean strength = type.use() == Use.STRENGTH;
        if (!player.isCreative() && player.getFoodData().getFoodLevel() <= 6) {
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_TOO_HUNGRY).withStyle(ChatFormatting.RED));
            return;
        }
        long now = level.getGameTime();
        UUID playerId = player.getUUID();
        TrainingStats prev = TRAINING_STATS.get(playerId);
        if (prev != null && now - prev.lastTrainingTick() < TRAINING_COOLDOWN) {
            long elapsed = now - prev.lastTrainingTick();
            long ticksLeft = TRAINING_COOLDOWN - elapsed;
            long secondsLeft = (ticksLeft + 19) / 20;
            actionBar(player, Component.translatable(LCLang.FURNITURE_USE_WORKOUT_COOLDOWN, secondsLeft).withStyle(ChatFormatting.YELLOW));
            return;
        }

        boolean expired = prev == null || now - prev.lastTrainingTick() > TRAINING_TIMER;
        int sets = expired ? 1 : prev.sets() + 1;
        boolean combo = sets >= 3;
        int amplifier = combo ? 1 : 0;

        TRAINING_STATS.put(playerId, new TrainingStats(now, sets));
        int seconds = LCGameplayConfig.FURNITURE.workoutSeconds.get();
        player.causeFoodExhaustion(LCGameplayConfig.FURNITURE.workoutExhaustion.get().floatValue());
        player.addEffect(new MobEffectInstance(strength ? MobEffects.DAMAGE_BOOST : MobEffects.MOVEMENT_SPEED, seconds * 20, amplifier));
        ChatFormatting color = combo ? ChatFormatting.GOLD : ChatFormatting.GRAY;
        Component suffix = Component.translatable(combo ? LCLang.FURNITURE_USE_WORKOUT_COMBO : LCLang.FURNITURE_USE_WORKOUT_SET, sets).withStyle(color);
        actionBar(player, Component.translatable(strength ? LCLang.FURNITURE_USE_STRENGTH : LCLang.FURNITURE_USE_CARDIO, seconds).append(suffix));
        FurnitureSounds.exercise(type.id()).play(level, pos, 0.48F);
        level.sendParticles(combo ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0D, player.getZ(), 3, 0.3D, 0.3D, 0.3D, 0.01D);
    }

    // ------------------------------------------------------------------------------------------------ switching, ticks

    /**
     * A toggle piece was switched by a player (radios start or stop their music).
     */
    public static void switched(FurnitureType type, Block block, ServerLevel level, BlockPos pos, boolean lit) {
        if (type.use() == Use.MUSIC) {
            if (lit) {
                playSong(block, level, pos);
            } else {
                level.levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG, pos, 0);
            }
        }
    }

    /**
     * Scheduled tick of a lit piece: the next radio song or a warmth pulse.
     */
    public static void tick(FurnitureType type, Block block, BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.hasProperty(FurnitureBlock.LIT) || !state.getValue(FurnitureBlock.LIT)) {
            return;
        }
        if (type.use() == Use.MUSIC) {
            playSong(block, level, pos);
        }
        if (type.hasWarmth()) {
            warm(level, pos);
            level.scheduleTick(pos, block, WARMTH_INTERVAL);
        }
    }

    private static void playSong(Block block, ServerLevel level, BlockPos pos) {
        Registry<JukeboxSong> songs = level.registryAccess().registryOrThrow(Registries.JUKEBOX_SONG);
        Optional<Holder.Reference<JukeboxSong>> song = songs.getRandom(level.random);
        if (song.isEmpty()) {
            return;
        }
        level.levelEvent(LevelEvent.SOUND_PLAY_JUKEBOX_SONG, pos, songs.getId(song.get().value()));
        level.scheduleTick(pos, block, song.get().value().lengthInTicks() + MUSIC_GAP);
    }

    /**
     * Thaws freezing players nearby and, if enabled, heals them a little.
     */
    private static void warm(ServerLevel level, BlockPos pos) {
        int radius = LCGameplayConfig.FURNITURE.warmthRadius.get();
        boolean heal = LCGameplayConfig.FURNITURE.warmthHealing.get();
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(radius))) {
            if (player.getTicksFrozen() > 0) {
                player.setTicksFrozen(0);
            }
            if (heal && player.getHealth() < player.getMaxHealth() && !player.hasEffect(MobEffects.REGENERATION)) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, WARMTH_INTERVAL + 20, 0, true, false, true));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ client effects

    /**
     * Flames, smoke, bubbles and notes of lit pieces (client only).
     */
    public static void animate(FurnitureType type, BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.hasProperty(FurnitureBlock.LIT) || !state.getValue(FurnitureBlock.LIT)) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY();
        double z = pos.getZ() + 0.5D;
        Direction facing = state.getValue(FurnitureBlock.FACING);
        switch (type.id()) {
            case "fireplace" -> {
                double fx = x + facing.getStepX() * 0.2D + (random.nextDouble() - 0.5D) * 0.4D;
                double fz = z + facing.getStepZ() * 0.2D + (random.nextDouble() - 0.5D) * 0.4D;
                level.addParticle(ParticleTypes.FLAME, fx, y + 0.25D, fz, 0.0D, 0.01D, 0.0D);
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, fx, y + 0.5D, fz, 0.0D, 0.02D, 0.0D);
                }
                if (random.nextInt(10) == 0) {
                    level.playLocalSound(x, y + 0.5D, z, LCSounds.FIRE_CRACKLE.get(), SoundSource.BLOCKS, 0.29F, 1.0F, false);
                }
            }
            case "fire_pit" -> {
                level.addParticle(ParticleTypes.FLAME, x + (random.nextDouble() - 0.5D) * 0.5D, y + 0.35D,
                        z + (random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.02D, 0.0D);
                if (random.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.6D, z, 0.0D, 0.05D, 0.0D);
                }
                if (random.nextInt(10) == 0) {
                    level.playLocalSound(x, y + 0.5D, z, LCSounds.FIRE_CRACKLE.get(), SoundSource.BLOCKS, 0.29F, 1.0F, false);
                }
            }
            case "grill" -> {
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5D) * 0.4D, y + 0.8D, z, 0.0D, 0.03D, 0.0D);
                }
            }
            case "candle_holder" -> {
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMALL_FLAME, x, y + 0.82D, z, 0.0D, 0.0D, 0.0D);
                }
            }
            case "aquarium" -> {
                if (random.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.BUBBLE_POP, x + (random.nextDouble() - 0.5D) * 0.7D, y + 0.9D,
                            z + (random.nextDouble() - 0.5D) * 0.4D, 0.0D, 0.0D, 0.0D);
                }
            }
            case "radio" -> {
                if (random.nextInt(8) == 0) {
                    level.addParticle(ParticleTypes.NOTE, x, y + 1.1D, z, random.nextInt(25) / 24.0D, 0.0D, 0.0D);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ tooltips

    /**
     * Tooltip lines about the use of a type.
     */
    public static void tooltip(FurnitureType type, List<Component> tooltip, TooltipFlag flag) {
        LCGameplayConfig.Furniture config = LCGameplayConfig.FURNITURE;
        Component line = switch (type.use()) {
            case NONE -> null;
            case SCHOOL_BELL -> Component.translatable("tooltip.livingcities.school_bell");
            case CHALKBOARD -> Component.translatable("tooltip.livingcities.chalkboard");
            case REGISTER -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_REGISTER);
            case CRAFT -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_CRAFT);
            case LOOM -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_LOOM);
            case CARTOGRAPHY -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_CARTOGRAPHY);
            case COOK ->
                    Component.translatable(type.form() == Form.TOGGLE ? LCLang.FURNITURE_TOOLTIP_USE_COOK_LIT : LCLang.FURNITURE_TOOLTIP_USE_COOK);
            case WATER -> Component.translatable(type.id().equals("water_cooler") ? LCLang.FURNITURE_TOOLTIP_USE_COOLER : LCLang.FURNITURE_TOOLTIP_USE_WATER);
            case COFFEE -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_COFFEE, config.coffeeSeconds.get());
            case TEA -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_TEA, config.teaSeconds.get());
            case SNACK ->
                    Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_SNACK, Money.text(config.snackPrice.get(), Money.localStyle()));
            case GUMBALL ->
                    Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_GUMBALL, Money.text(config.gumballPrice.get(), Money.localStyle()));
            case MUSIC -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_MUSIC);
            case INSTRUMENT -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_INSTRUMENT);
            case CLOCK -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_CLOCK);
            case CALENDAR -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_CALENDAR);
            case ARCADE ->
                    Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_ARCADE, Money.text(config.arcadePrice.get(), Money.localStyle()));
            case DARTS -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_DARTS);
            case CARDIO -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_CARDIO, config.workoutSeconds.get());
            case STRENGTH -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_STRENGTH, config.workoutSeconds.get());
            case TRASH -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_TRASH);
            case NOTICE -> Component.translatable(LCLang.FURNITURE_TOOLTIP_USE_NOTICE);
        };
        if (line != null) {
            tooltip.add(line.copy().withStyle(ChatFormatting.GOLD));
        }
        if (type.hasWarmth()) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_WARMTH).withStyle(ChatFormatting.GOLD));
        }
        if (type.enchantPower() > 0) {
            tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_ENCHANT).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static void actionBar(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    // ------------------------------------------------------------------------------------------------ menus

    /**
     * A crafting grid that stays open while the furniture piece is there (vanilla checks for a crafting table).
     */
    private static final class Crafting extends CraftingMenu {
        private final ContainerLevelAccess access;
        private final Block block;

        Crafting(int id, Inventory inventory, ContainerLevelAccess access, Block block) {
            super(id, inventory, access);
            this.access = access;
            this.block = block;
        }

        @Override
        public boolean stillValid(Player player) {
            return AbstractContainerMenu.stillValid(access, player, block);
        }
    }

    private static final class Loom extends LoomMenu {
        private final ContainerLevelAccess access;
        private final Block block;

        Loom(int id, Inventory inventory, ContainerLevelAccess access, Block block) {
            super(id, inventory, access);
            this.access = access;
            this.block = block;
        }

        @Override
        public boolean stillValid(Player player) {
            return AbstractContainerMenu.stillValid(access, player, block);
        }
    }

    private static final class Cartography extends CartographyTableMenu {
        private final ContainerLevelAccess access;
        private final Block block;

        Cartography(int id, Inventory inventory, ContainerLevelAccess access, Block block) {
            super(id, inventory, access);
            this.access = access;
            this.block = block;
        }

        @Override
        public boolean stillValid(Player player) {
            return AbstractContainerMenu.stillValid(access, player, block);
        }
    }

    /**
     * One row of slots; whatever is inside when the bin is closed is destroyed.
     */
    private static final class Trash extends ChestMenu {
        private final ContainerLevelAccess access;
        private final Block block;
        private final Container bin;

        Trash(int id, Inventory inventory, ContainerLevelAccess access, Block block) {
            this(id, inventory, access, block, new SimpleContainer(9));
        }

        private Trash(int id, Inventory inventory, ContainerLevelAccess access, Block block, Container bin) {
            super(MenuType.GENERIC_9x1, id, inventory, bin, 1);
            this.access = access;
            this.block = block;
            this.bin = bin;
        }

        @Override
        public boolean stillValid(Player player) {
            return AbstractContainerMenu.stillValid(access, player, block);
        }

        @Override
        public void removed(Player player) {
            super.removed(player);
            int count = 0;
            for (int i = 0; i < bin.getContainerSize(); i++) {
                count += bin.getItem(i).getCount();
            }
            bin.clearContent();
            if (count > 0 && player instanceof ServerPlayer serverPlayer) {
                actionBar(serverPlayer, Component.translatable(LCLang.FURNITURE_USE_TRASHED, count));
                var effect = block instanceof FurnitureBlock piece && piece.type().id().equals("shredder")
                        ? LCSounds.SHREDDER : LCSounds.BIN_EMPTY;
                access.execute((level, pos) -> effect.play(level, pos, 0.46F));
            }
        }
    }
}
