package dev.livingcities.furniture;

import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.CashHelper;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.furniture.FurnitureType.Form;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FurnitureActionPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.FurnitureEditStatePayload;
import dev.livingcities.network.s2c.FurnitureStorePayload;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyId;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.livingcities.registry.LCSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server side of Stage 8: the home edit mode (placing pieces from a home's furniture storage, picking them up,
 * turning them, changing their variant, renovating walls, floors and ceilings), the furniture store with deliveries
 * and the furniture storage of homes. Several players with access to the same home can edit it together.
 */
public final class FurnitureService {
    private static final int SESSION_CHECK_INTERVAL = 10;
    private static final int DELIVERY_CHECK_INTERVAL = 20;
    private static final double STORE_REACH = 8.0D;
    private static final int MAX_BUY = 64;

    /** Players in edit mode → the home they edit. */
    private static final Map<UUID, PropertyId> SESSIONS = new HashMap<>();
    /** Players with the store screen open → the catalog stand they use ({@code null}: opened by command). */
    private static final Map<UUID, Optional<BlockPos>> STORE_SESSIONS = new HashMap<>();

    private FurnitureService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(FurnitureService::onServerTick);
        bus.addListener(ClothesRack::onLoad);
        bus.addListener(FurnitureService::onLogout);
        bus.addListener(FurnitureService::onServerStopped);
    }

    public static FurnitureSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FurnitureSavedData.FACTORY, FurnitureSavedData.NAME);
    }

    // ------------------------------------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer player, FurnitureActionPayload payload) {
        switch (payload.action()) {
            case TOGGLE_EDIT -> toggleEdit(player);
            case BUY -> buy(player, payload);
            case REFRESH -> {
                PropertyId home = SESSIONS.get(player.getUUID());
                LCNetwork.sendToPlayer(player, home == null ? FurnitureEditStatePayload.inactive() : state(player.server, home));
            }
            default -> {
                Session session = session(player);
                if (session == null) {
                    return;
                }
                switch (payload.action()) {
                    case PLACE -> place(player, session, payload.pos(), Direction.from2DDataValue(payload.arg()), payload.id());
                    case PICK_UP -> pickUp(player, session, payload.pos());
                    case ROTATE -> rotate(player, session, payload.pos());
                    case VARIANT -> variant(player, session, payload.pos(), payload.arg() < 0 ? -1 : 1);
                    case TAKE -> take(player, session, payload.id(), payload.arg());
                    case STORE_ALL -> storeAll(player, session);
                    case MATERIAL -> material(player, session, payload.pos(), Direction.from3DDataValue(payload.arg()), payload.id());
                    default -> {
                    }
                }
            }
        }
    }

    /** The edit session of a player, checked again (still inside, still allowed); ends it if not. */
    private record Session(PropertyInfo info, PropertyRecord record) {
        PropertyId id() {
            return info.id();
        }
    }

    @Nullable
    private static Session session(ServerPlayer player) {
        PropertyId home = SESSIONS.get(player.getUUID());
        if (home == null) {
            return null;
        }
        PropertyInfo info = PropertyCatalog.get(player.server, home);
        PropertyRecord record = PropertyService.data(player.server).get(home);
        if (info == null || record == null || !mayEdit(player, record)) {
            endSession(player, Component.translatable(LCLang.FURNITURE_EDIT_LOST));
            return null;
        }
        return new Session(info, record);
    }

    private static boolean mayEdit(ServerPlayer player, PropertyRecord record) {
        return PropertyService.access(player, record).allowed();
    }

    public static boolean isEditing(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** Turns the edit mode on (inside a home the player may use) or off. */
    public static void toggleEdit(ServerPlayer player) {
        if (SESSIONS.containsKey(player.getUUID())) {
            endSession(player, Component.translatable(LCLang.FURNITURE_EDIT_OFF));
            return;
        }
        Optional<PropertyInfo> info = player.level() == player.server.overworld()
                ? PropertyCatalog.at(player.serverLevel(), player.blockPosition()) : Optional.empty();
        if (info.isEmpty()) {
            feedback(player, Component.translatable(LCLang.FURNITURE_EDIT_NO_HOME), false);
            return;
        }
        PropertyRecord record = PropertyService.data(player.server).get(info.get().id());
        if (record == null || !mayEdit(player, record)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_EDIT_NOT_ALLOWED), false);
            return;
        }
        SESSIONS.put(player.getUUID(), info.get().id());
        LCNetwork.sendToPlayer(player, state(player.server, info.get().id()));
        feedback(player, Component.translatable(LCLang.FURNITURE_EDIT_ON, info.get().label()), true);
    }

    private static void endSession(ServerPlayer player, Component message) {
        if (SESSIONS.remove(player.getUUID()) != null) {
            LCNetwork.sendToPlayer(player, FurnitureEditStatePayload.inactive());
            feedback(player, message, true);
        }
    }

    private static boolean checkTarget(ServerPlayer player, Session session, BlockPos pos) {
        if (!session.info().area().isInside(pos)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_OUTSIDE), false);
            return false;
        }
        double reach = LCGameplayConfig.FURNITURE.editReach.get() + 1.0D;
        if (player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) > reach * reach) {
            feedback(player, Component.translatable(LCLang.FURNITURE_TOO_FAR), false);
            return false;
        }
        return true;
    }

    private static void place(ServerPlayer player, Session session, BlockPos pos, Direction facing, String id) {
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byId(id);
        if (entry.isEmpty() || entry.get().type().form() == Form.MATERIAL || !checkTarget(player, session, pos)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Block block = entry.get().getBlock();
        BlockState state = FurnitureBlock.placementState(block, facing);
        BlockPos partner = FurnitureBlock.partner(state, pos);
        if (!FurnitureBlock.fits(level, pos, state) || (partner != null && !session.info().area().isInside(partner))
                || !level.isUnobstructed(state, pos, CollisionContext.empty())) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NO_ROOM, block.getName()), false);
            return;
        }
        FurnitureSavedData data = data(player.server);
        if (!player.isCreative() && !data.take(session.id(), id, 1)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NOT_STORED, block.getName()), false);
            return;
        }
        FurnitureBlock.placeFull(level, pos, state);
        if (level.getBlockEntity(pos) instanceof RailInventory rack) rack.restore(List.of());
        BlockState placed = level.getBlockState(pos);
        level.playSound(null, pos, placed.getSoundType(level, pos, player).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.9F);
        feedback(player, Component.translatable(LCLang.FURNITURE_PLACED, block.getName()), true);
        syncHome(player.server, session.id());
    }

    private static void pickUp(ServerPlayer player, Session session, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byState(state);
        if (entry.isEmpty() || entry.get().type().form() == Form.MATERIAL) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NOT_FURNITURE), false);
            return;
        }
        BlockPos main = FurnitureBlock.mainPos(state, pos);
        if (!checkTarget(player, session, pos) || !session.info().area().isInside(main)) {
            return;
        }
        List<ItemStack> contents = takeContents(level, main);
        FurnitureBlock.removeFull(level, main);
        level.playSound(null, pos, state.getSoundType(level, pos, player).getBreakSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        data(player.server).add(session.id(), entry.get().id(), 1);
        int returned = giveAll(player, contents);
        feedback(player, returned > 0
                ? Component.translatable(LCLang.FURNITURE_PICKED_CONTENTS, state.getBlock().getName(), returned)
                : Component.translatable(LCLang.FURNITURE_PICKED, state.getBlock().getName()), true);
        syncHome(player.server, session.id());
    }

    private static void rotate(ServerPlayer player, Session session, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byState(state);
        if (entry.isEmpty() || entry.get().type().form() == Form.MATERIAL) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NOT_FURNITURE), false);
            return;
        }
        if (!checkTarget(player, session, pos)) {
            return;
        }
        BlockPos partner = FurnitureBlock.partner(state, pos);
        if (partner == null) {
            BlockState turned = state.setValue(FurnitureBlock.FACING, state.getValue(FurnitureBlock.FACING).getClockWise());
            if (turned.hasProperty(FurnitureBlock.SHAPE)) {
                turned = turned.setValue(FurnitureBlock.SHAPE, FurnitureBlock.connect(level, pos, turned.getValue(FurnitureBlock.FACING)));
            }
            if (!FurnitureBlock.supported(level, pos, turned)) {
                feedback(player, Component.translatable(LCLang.FURNITURE_ROTATE_BLOCKED), false);
                return;
            }
            level.setBlock(pos, turned, Block.UPDATE_ALL);
        } else {
            // Two-block pieces turn around the block the player placed them by (lower half, foot).
            BlockPos anchor = anchor(state, pos);
            BlockState anchorState = level.getBlockState(anchor);
            // Rotation removes both halves. Preserve the active stay and its entrance side.
            if (anchorState.getBlock() instanceof HotelDoorBlock && HotelStays.get(level).guest(anchor) != null) {
                feedback(player, Component.translatable(LCLang.FURNITURE_ROTATE_BLOCKED), false);
                return;
            }
            Direction front = front(anchorState);
            BlockState turned = copyProperties(anchorState, FurnitureBlock.placementState(anchorState.getBlock(), front.getClockWise()));
            BlockPos main = FurnitureBlock.mainPos(state, pos);
            List<ItemStack> contents = takeContents(level, main);
            FurnitureBlock.removeFull(level, main);
            BlockPos newPartner = FurnitureBlock.partner(turned, anchor);
            if (!FurnitureBlock.fits(level, anchor, turned) || newPartner == null || !session.info().area().isInside(newPartner)) {
                FurnitureBlock.placeFull(level, anchor, anchorState);
                putContents(level, FurnitureBlock.mainPos(anchorState, anchor), contents);
                feedback(player, Component.translatable(LCLang.FURNITURE_ROTATE_BLOCKED), false);
                return;
            }
            FurnitureBlock.placeFull(level, anchor, turned);
            putContents(level, FurnitureBlock.mainPos(turned, anchor), contents);
        }
        if (state.getBlock() instanceof FurnitureBlock piece && piece.type().id().equals("shopping_cart")) {
            LCSounds.CART_WHEELS.play(level, pos, 0.44F);
        } else {
            LCSounds.FURNITURE_MOVE.play(level, pos, 0.4F);
        }
    }

    /** The block a two-block piece is placed by: the lower half, the foot of a bathtub or bed. */
    private static BlockPos anchor(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof FurnitureBedBlock) {
            return state.getValue(FurnitureBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT
                    ? pos : FurnitureBlock.partner(state, pos);
        }
        return FurnitureBlock.mainPos(state, pos);
    }

    /** The direction the front of a piece looks to (beds: from the head towards the foot). */
    public static Direction front(BlockState state) {
        if (state.getBlock() instanceof FurnitureBedBlock) {
            return state.getValue(FurnitureBedBlock.FACING).getOpposite();
        }
        return state.hasProperty(FurnitureBlock.FACING) ? state.getValue(FurnitureBlock.FACING) : Direction.NORTH;
    }

    private static void variant(ServerPlayer player, Session session, BlockPos pos, int step) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byState(state);
        if (entry.isEmpty() || entry.get().type().form() == Form.MATERIAL) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NOT_FURNITURE), false);
            return;
        }
        if (!checkTarget(player, session, pos)) {
            return;
        }
        List<FurnitureCatalog.Entry> variants = FurnitureCatalog.entries(entry.get().type());
        if (variants.size() < 2) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NO_VARIANTS, state.getBlock().getName()), false);
            return;
        }
        int index = variants.indexOf(entry.get());
        FurnitureCatalog.Entry next = variants.get(Math.floorMod(index + step, variants.size()));
        long cost = variantCost(entry.get().type());
        if (!player.isCreative() && cost > 0 && !pay(player, cost, TransactionType.RENOVATION, "", true)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_INSUFFICIENT, Money.text(cost, player)), false);
            return;
        }
        Block block = next.getBlock();
        BlockPos main = FurnitureBlock.mainPos(state, pos);
        BlockState mainState = level.getBlockState(main);
        List<ItemStack> contents = takeContents(level, main);
        BlockPos partner = FurnitureBlock.partner(mainState, main);
        if (partner != null) {
            level.setBlock(partner, copyProperties(level.getBlockState(partner), block.defaultBlockState()),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(main, copyProperties(mainState, block.defaultBlockState()), Block.UPDATE_ALL);
        putContents(level, main, contents);
        var effect = switch (next.type().material()) {
            case FABRIC -> LCSounds.FABRIC_RUSTLE;
            case WOOD -> LCSounds.WOOD_TAP;
            case METAL -> LCSounds.METAL_TAP;
            case GLASS -> LCSounds.GLASS_TAP;
            default -> LCSounds.FURNITURE_MOVE;
        };
        effect.play(level, pos, 0.33F);
        feedback(player, cost > 0 && !player.isCreative()
                ? Component.translatable(LCLang.FURNITURE_VARIANT_PAID, block.getName(), Money.text(cost, player))
                : Component.translatable(LCLang.FURNITURE_VARIANT, block.getName()), true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copyProperties(BlockState from, BlockState to) {
        BlockState result = to;
        for (Property property : from.getProperties()) {
            if (result.hasProperty(property)) {
                result = result.setValue(property, from.getValue(property));
            }
        }
        return result;
    }

    private static void take(ServerPlayer player, Session session, String id, int count) {
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byId(id);
        FurnitureSavedData data = data(player.server);
        int amount = Math.max(1, Math.min(count, data.count(session.id(), id)));
        if (entry.isEmpty() || !data.take(session.id(), id, amount)) {
            return;
        }
        giveAll(player, List.of(new ItemStack(entry.get().getItem(), amount)));
        feedback(player, Component.translatable(LCLang.FURNITURE_TAKEN, amount, entry.get().getBlock().getName()), true);
        syncHome(player.server, session.id());
    }

    private static void storeAll(ServerPlayer player, Session session) {
        Inventory inventory = player.getInventory();
        FurnitureSavedData data = data(player.server);
        int stored = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byItem(stack.getItem());
            if (!stack.isEmpty() && entry.isPresent() && entry.get().type().form() != Form.MATERIAL) {
                data.add(session.id(), entry.get().id(), stack.getCount());
                stored += stack.getCount();
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        feedback(player, stored > 0 ? Component.translatable(LCLang.FURNITURE_STORED_ALL, stored)
                : Component.translatable(LCLang.FURNITURE_NOTHING_TO_STORE), stored > 0);
        if (stored > 0) {
            syncHome(player.server, session.id());
        }
    }

    // ------------------------------------------------------------------------------------------------ renovation

    private static void material(ServerPlayer player, Session session, BlockPos pos, Direction face, String materialId) {
        Block material = FurnitureMaterials.byId(materialId);
        if (material == null || !checkTarget(player, session, pos)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockState target = level.getBlockState(pos);
        if (!renovatable(level, pos, target, face)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_MATERIAL_INVALID), false);
            return;
        }
        if (target.is(material)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_MATERIAL_SAME), false);
            return;
        }
        List<BlockPos> surface = surface(level, pos, target, face, session.info());
        long cost = (long) Math.ceil(surface.size() * LCGameplayConfig.FURNITURE.materialCostPerBlock.get()
                * LCGameplayConfig.FURNITURE.priceMultiplier.get());
        if (!player.isCreative() && cost > 0 && !pay(player, cost, TransactionType.RENOVATION, "", true)) {
            feedback(player, Component.translatable(LCLang.FURNITURE_INSUFFICIENT, Money.text(cost, player)), false);
            return;
        }
        BlockState replacement = material.defaultBlockState();
        for (BlockPos cell : surface) {
            level.setBlock(cell, replacement, Block.UPDATE_ALL);
        }
        level.playSound(null, pos, replacement.getSoundType(level, pos, player).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        feedback(player, Component.translatable(LCLang.FURNITURE_MATERIAL_DONE, surface.size(), material.getName(),
                Money.text(player.isCreative() ? 0L : cost, player)), true);
    }

    /** A full, plain block whose clicked side is open to the room. */
    private static boolean renovatable(ServerLevel level, BlockPos pos, BlockState state, Direction face) {
        if (state.isAir() || state.hasBlockEntity() || !state.isCollisionShapeFullBlock(level, pos)
                || FurnitureCatalog.byState(state).filter(entry -> entry.type().form() != Form.MATERIAL).isPresent()
                || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        BlockPos front = pos.relative(face);
        return !level.getBlockState(front).isCollisionShapeFullBlock(level, front);
    }

    /** The connected blocks of the same kind in the clicked plane whose clicked side is open, inside the home. */
    private static List<BlockPos> surface(ServerLevel level, BlockPos start, BlockState kind, Direction face, PropertyInfo info) {
        int max = LCGameplayConfig.FURNITURE.maxSurfaceBlocks.get();
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        List<Direction> spread = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (direction.getAxis() != face.getAxis()) {
                spread.add(direction);
            }
        }
        while (!queue.isEmpty() && result.size() < max) {
            BlockPos pos = queue.poll();
            result.add(pos);
            for (Direction direction : spread) {
                BlockPos next = pos.relative(direction);
                if (seen.add(next) && info.area().isInside(next) && level.getBlockState(next) == kind
                        && renovatable(level, next, kind, face)) {
                    queue.add(next);
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------------------------------------------ store

    /** Opens the furniture store (at a catalog stand, or anywhere for {@code stand == null}). */
    public static void openStore(ServerPlayer player, @Nullable BlockPos stand) {
        STORE_SESSIONS.put(player.getUUID(), Optional.ofNullable(stand).map(BlockPos::immutable));
        List<FurnitureStorePayload.Home> homes = new ArrayList<>();
        String language = CitizenNames.languageOf(player);
        for (PropertyRecord record : PropertyService.data(player.server).of(player.getUUID())) {
            PropertyInfo info = PropertyCatalog.get(player.server, record.id());
            if (info != null && homes.size() < 64) {
                homes.add(new FurnitureStorePayload.Home(record.id().toString(), info.labelWithCity(language)));
            }
        }
        int minutes = (int) Math.ceil(LCGameplayConfig.FURNITURE.deliveryDelayTicks.get() / 1200.0D);
        LCNetwork.sendToPlayer(player, new FurnitureStorePayload(homes, LCGameplayConfig.FURNITURE.priceMultiplier.get(), minutes));
    }

    public static long price(FurnitureType type) {
        return Math.round(type.price() * LCGameplayConfig.FURNITURE.priceMultiplier.get());
    }

    public static long variantCost(FurnitureType type) {
        return price(type) * LCGameplayConfig.FURNITURE.variantChangePercent.get() / 100L;
    }

    private static void buy(ServerPlayer player, FurnitureActionPayload payload) {
        Optional<BlockPos> stand = STORE_SESSIONS.get(player.getUUID());
        if (stand == null) {
            return;
        }
        if (stand.isPresent() && player.distanceToSqr(Vec3.atCenterOf(stand.get())) > STORE_REACH * STORE_REACH) {
            feedback(player, Component.translatable(LCLang.FURNITURE_STORE_TOO_FAR), false);
            return;
        }
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byId(payload.id());
        if (entry.isEmpty()) {
            return;
        }
        int count = Math.max(1, Math.min(MAX_BUY, payload.arg() & 0xFFFF));
        boolean card = (payload.arg() & FurnitureActionPayload.PAY_BY_CARD) != 0;
        PropertyId home = payload.home().isEmpty() ? null : PropertyId.parse(payload.home());
        PropertyRecord record = home == null ? null : PropertyService.data(player.server).get(home);
        PropertyInfo info = home == null ? null : PropertyCatalog.get(player.server, home);
        if (home != null && (record == null || info == null || !record.isMember(player.getUUID()))) {
            feedback(player, Component.translatable(LCLang.FURNITURE_NOT_MEMBER), false);
            return;
        }
        long total = price(entry.get().type()) * count;
        if (total > Money.MAX_AMOUNT) {
            return;
        }
        if (total > 0 && !pay(player, total, TransactionType.FURNITURE, entry.get().id(), card)) {
            player.playNotifySound(LCSounds.PAYMENT_DECLINED.get(), SoundSource.PLAYERS, 0.36F, 1.0F);
            feedback(player, Component.translatable(card ? LCLang.BANK_INSUFFICIENT : LCLang.BANK_INSUFFICIENT_CASH), false);
            return;
        }
        Component name = entry.get().getBlock().getName();
        if (home == null) {
            giveAll(player, List.of(new ItemStack(entry.get().getItem(), count)));
            feedback(player, Component.translatable(LCLang.FURNITURE_BOUGHT_CARRY, count, name, Money.text(total, player)), true);
        } else {
            int delay = LCGameplayConfig.FURNITURE.deliveryDelayTicks.get();
            data(player.server).addDelivery(new FurnitureSavedData.Delivery(home, entry.get().id(), count,
                    player.server.overworld().getGameTime() + delay, player.getUUID()));
            feedback(player, Component.translatable(LCLang.FURNITURE_BOUGHT_DELIVERY, count, name, Money.text(total, player),
                    info.label(), Math.max(0, (int) Math.ceil(delay / 1200.0D))), true);
            if (delay == 0) {
                deliver(player.server);
            }
            syncHome(player.server, home);
        }
        player.playNotifySound((card ? LCSounds.CARD_ACCEPT : LCSounds.CASH_DRAWER).get(), SoundSource.PLAYERS, 0.48F, 1.0F);
    }

    /** Takes money: from the checking account (card) or cash; when paying by card fails, cash is tried too. */
    private static boolean pay(ServerPlayer player, long amount, TransactionType type, String detail, boolean card) {
        boolean paid;
        if (card) {
            paid = BankService.charge(player, amount, type, detail) || (CashHelper.countCash(player) >= amount && CashHelper.take(player, amount));
        } else {
            paid = CashHelper.countCash(player) >= amount && CashHelper.take(player, amount);
        }
        if (paid) {
            BankService.sync(player);
        }
        return paid;
    }

    // ------------------------------------------------------------------------------------------------ deliveries

    private static void deliver(MinecraftServer server) {
        FurnitureSavedData data = data(server);
        for (FurnitureSavedData.Delivery delivery : data.takeDue(server.overworld().getGameTime())) {
            Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byId(delivery.item());
            if (entry.isEmpty()) {
                continue;
            }
            PropertyRecord record = PropertyService.data(server).get(delivery.home());
            PropertyInfo info = PropertyCatalog.get(server, delivery.home());
            Component name = entry.get().getBlock().getName();
            if (record == null || info == null) {
                PropertyService.returnItems(server, delivery.buyer(), List.of(new ItemStack(entry.get().getItem(), delivery.count())),
                        Component.translatable(LCLang.FURNITURE_DELIVERY_RETURNED, delivery.count(), name));
                continue;
            }
            data.add(delivery.home(), delivery.item(), delivery.count());
            Component message = Component.translatable(LCLang.FURNITURE_DELIVERED, delivery.count(), name, info.label());
            Set<UUID> told = new HashSet<>(record.members());
            told.add(delivery.buyer());
            for (UUID member : told) {
                PropertyService.notifyPlayer(server, member, message);
            }
            syncHome(server, delivery.home());
        }
    }

    /**
     * A home was given up: its furniture storage and orders on their way go back to the former owner or tenant as
     * items (placed furniture stays in the home).
     */
    public static void onVacate(MinecraftServer server, PropertyRecord record, PropertyInfo info) {
        FurnitureSavedData data = data(server);
        List<ItemStack> items = new ArrayList<>();
        data.clear(record.id()).forEach((id, count) -> FurnitureCatalog.byId(id).ifPresent(entry -> addStacks(items, entry, count)));
        for (FurnitureSavedData.Delivery delivery : data.takeDeliveries(record.id())) {
            FurnitureCatalog.byId(delivery.item()).ifPresent(entry -> addStacks(items, entry, delivery.count()));
        }
        if (!items.isEmpty()) {
            int count = items.stream().mapToInt(ItemStack::getCount).sum();
            PropertyService.returnItems(server, record.owner(), items,
                    Component.translatable(LCLang.FURNITURE_STORAGE_RETURNED, info.label(), count));
        }
        for (Iterator<Map.Entry<UUID, PropertyId>> it = SESSIONS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, PropertyId> session = it.next();
            if (session.getValue().equals(record.id())) {
                it.remove();
                ServerPlayer online = server.getPlayerList().getPlayer(session.getKey());
                if (online != null) {
                    LCNetwork.sendToPlayer(online, FurnitureEditStatePayload.inactive());
                }
            }
        }
    }

    private static void addStacks(List<ItemStack> items, FurnitureCatalog.Entry entry, int count) {
        int max = new ItemStack(entry.getItem()).getMaxStackSize();
        int left = count;
        while (left > 0) {
            int size = Math.min(max, left);
            items.add(new ItemStack(entry.getItem(), size));
            left -= size;
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static List<ItemStack> takeContents(ServerLevel level, BlockPos main) {
        if (level.getBlockEntity(main) instanceof RailInventory rack) return rack.drain();
        List<ItemStack> items = new ArrayList<>();
        if (level.getBlockEntity(main) instanceof Container container) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.removeItemNoUpdate(i);
                if (!stack.isEmpty()) {
                    items.add(stack);
                }
            }
            container.setChanged();
        }
        return items;
    }

    private static void putContents(ServerLevel level, BlockPos main, List<ItemStack> items) {
        if (level.getBlockEntity(main) instanceof RailInventory rack) {
            rack.restore(items);
            return;
        }
        if (items.isEmpty()) {
            return;
        }
        if (level.getBlockEntity(main) instanceof Container container) {
            for (int i = 0; i < items.size() && i < container.getContainerSize(); i++) {
                container.setItem(i, items.get(i));
            }
            container.setChanged();
            if (items.size() > container.getContainerSize()) {
                items.subList(container.getContainerSize(), items.size()).forEach(stack ->
                        net.minecraft.world.Containers.dropItemStack(level, main.getX(), main.getY() + 1, main.getZ(), stack));
            }
        } else {
            items.forEach(stack -> net.minecraft.world.Containers.dropItemStack(level, main.getX(), main.getY() + 1, main.getZ(), stack));
        }
    }

    private static int giveAll(ServerPlayer player, List<ItemStack> items) {
        int count = 0;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) continue;
            count += stack.getCount();
            player.getInventory().placeItemBackInInventory(stack);
        }
        return count;
    }

    public static FurnitureEditStatePayload state(MinecraftServer server, PropertyId home) {
        PropertyInfo info = PropertyCatalog.get(server, home);
        List<FurnitureEditStatePayload.Stored> stored = new ArrayList<>();
        data(server).storage(home).forEach((id, count) -> {
            if (stored.size() < 1024) {
                stored.add(new FurnitureEditStatePayload.Stored(id, count));
            }
        });
        long materialCost = Math.round(LCGameplayConfig.FURNITURE.materialCostPerBlock.get() * LCGameplayConfig.FURNITURE.priceMultiplier.get());
        BlockPos min = info == null ? BlockPos.ZERO : new BlockPos(info.area().minX(), info.area().minY(), info.area().minZ());
        BlockPos max = info == null ? BlockPos.ZERO : new BlockPos(info.area().maxX(), info.area().maxY(), info.area().maxZ());
        return new FurnitureEditStatePayload(true, home.toString(), info == null ? Component.literal(home.toString()) : info.label(),
                min, max, stored, materialCost, LCGameplayConfig.FURNITURE.variantChangePercent.get(), data(server).deliveriesTo(home).size());
    }

    /** Sends the home's edit state to everyone editing it. */
    public static void syncHome(MinecraftServer server, PropertyId home) {
        FurnitureEditStatePayload state = null;
        for (Map.Entry<UUID, PropertyId> session : SESSIONS.entrySet()) {
            if (session.getValue().equals(home)) {
                ServerPlayer online = server.getPlayerList().getPlayer(session.getKey());
                if (online != null) {
                    if (state == null) {
                        state = state(server, home);
                    }
                    LCNetwork.sendToPlayer(online, state);
                }
            }
        }
    }

    private static void feedback(ServerPlayer player, Component message, boolean success) {
        LCNetwork.sendToPlayer(player, new FeedbackPayload(message, success));
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long time = server.overworld().getGameTime();
        if (time % 10 == 0) {
            ShopliftingService.tick(server);
        }
        if (time % DELIVERY_CHECK_INTERVAL == 0) {
            deliver(server);
        }
        if (time % SESSION_CHECK_INTERVAL == 0 && !SESSIONS.isEmpty()) {
            for (UUID id : new ArrayList<>(SESSIONS.keySet())) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player == null) {
                    SESSIONS.remove(id);
                    continue;
                }
                PropertyInfo info = PropertyCatalog.get(server, SESSIONS.get(id));
                if (info == null || player.level() != server.overworld() || !info.area().isInside(player.blockPosition())) {
                    endSession(player, Component.translatable(LCLang.FURNITURE_EDIT_LEFT));
                } else {
                    session(player);
                }
            }
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
        STORE_SESSIONS.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) {
            ShopliftingService.onLogout(player);
        }
        FurnitureUses.onLogout(event.getEntity().getUUID());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        STORE_SESSIONS.clear();
        ShopliftingService.clear();
        FurnitureUses.clearAll();
    }
}
