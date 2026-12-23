package dev.livingcities.furniture;

import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.Money;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import dev.livingcities.property.PropertyService;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** Kvartal models open a live, filtered view. A printed sheet is only a snapshot, never a property key. */
final class EstateEquipment {
    private EstateEquipment() {}

    @Nullable
    static PropertyKind category(String id) {
        return switch (id) {
            case "house_model" -> PropertyKind.HOUSE;
            case "apartment_model" -> PropertyKind.APARTMENT;
            case "shop_model" -> PropertyKind.BUSINESS;
            default -> null;
        };
    }

    static boolean handles(String id) {
        return category(id) != null || id.equals("plan_easel") || id.equals("key_display");
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("message.livingcities.estate_" + key, args);
    }

    private static boolean light(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(LIT)) return false;
        BlockState active = state.setValue(LIT, true);
        if (state.hasProperty(FurnitureBlock.HALF)) {
            if (!level.getBlockState(pos.above()).equals(FurnitureBlock.partnerState(state))) return false;
            level.setBlock(pos.above(), FurnitureBlock.partnerState(active), Block.UPDATE_ALL);
        }
        level.setBlock(pos, active, Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), 48);
        return true;
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id) {
        BlockPos at = FurnitureBlock.mainPos(state, pos);
        if (player.isSpectator() || !level.mayInteract(player, at)) return;
        var main = level.getBlockState(at);
        if (!main.is(state.getBlock()) || !FurnitureBlock.isMain(main)) return;
        if (light(level, at, main)) {
            var sound = switch (id) {
                case "key_display" -> LCSounds.KEY_HOOK;
                case "plan_easel" -> LCSounds.PLAN_FLIP;
                default -> LCSounds.MODEL_LIGHT;
            };
            sound.play(level, at, .38F);
        }
        if (id.equals("key_display")) {
            PropertyService.openAgency(player, null, 1);
        } else {
            PropertyService.openShowroom(player, at, category(id));
        }
    }

    static Optional<PropertyInfo> nearest(List<PropertyInfo> catalog, PropertyKind kind, BlockPos origin,
                                          Predicate<PropertyInfo> available) {
        return catalog.stream().filter(p -> p.kind() == kind && !p.occupied() && available.test(p))
                .min(Comparator.<PropertyInfo>comparingDouble(p -> p.entrance().distSqr(origin))
                        .thenComparing(p -> p.id().toString()));
    }

    static ItemStack brochure(PropertyInfo info, ServerPlayer reader) {
        BlockPos door = info.entrance();
        var copy = new ItemStack(Items.PAPER);
        copy.set(DataComponents.CUSTOM_NAME, message("sheet", info.kind().component()));
        copy.set(DataComponents.LORE, new ItemLore(List.of(
                info.labelWithCity(CitizenNames.languageOf(reader)),
                message("area", info.size(), info.district().component()),
                message("cost", Money.text(PropertyCatalog.price(info), reader), Money.text(PropertyCatalog.dailyRent(info), reader)),
                Component.literal("X " + door.getX() + "   Y " + door.getY() + "   Z " + door.getZ()))));
        return copy;
    }

    static void print(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                      InteractionHand hand, PropertyKind kind) {
        if (player.isSpectator() || !level.mayInteract(player, pos)) return;
        ItemStack paper = player.getItemInHand(hand);
        if (!ItemStack.isSameItemSameComponents(paper, new ItemStack(Items.PAPER))) {
            player.displayClientMessage(message("plain"), true);
            return;
        }
        var city = CityRegistry.cityAt(level, pos);
        if (city.isEmpty()) {
            player.displayClientMessage(message("outside"), true);
            return;
        }
        var available = nearest(PropertyCatalog.of(city.get()).all(), kind, pos,
                p -> PropertyService.available(player.server, p));
        if (available.isEmpty()) {
            player.displayClientMessage(message("empty"), true);
            return;
        }
        var info = available.get();
        var card = brochure(info, player);
        paper.consume(1, player);
        if (paper.isEmpty()) player.setItemInHand(hand, card);
        else if (!player.getInventory().add(card)) player.drop(card, false);
        light(level, pos, state);
        LCSounds.BROCHURE.play(level, pos, .4F);
        LCNetwork.sendToPlayer(player, new WaypointPayload(info.entrance(),
                info.labelWithCity(CitizenNames.languageOf(player)), LCGameplayConfig.SOCIAL.waypointTicks.get()));
    }
}

