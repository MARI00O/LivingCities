package dev.livingcities.furniture;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.job.JobService;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static dev.livingcities.furniture.FurnitureBlock.FACING;
import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** Address bureau. The original job board, map and paper remain the sources of truth. */
final class CivicEquipment {
    private CivicEquipment() {}

    static boolean handles(String id) {
        return id.equals("vacancy_kiosk") || id.equals("office_stamp") || id.equals("civic_directory");
    }

    private static Component message(String key, Object... args) {
        return Component.translatable("message.livingcities.civic_" + key, args);
    }

    private static boolean pulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, int duration) {
        if (state.getValue(LIT) || player.isSpectator() || !level.mayInteract(player, pos)) return false;
        BlockState active = state.setValue(LIT, true);
        if (state.hasProperty(FurnitureBlock.HALF)) {
            if (!level.getBlockState(pos.above()).equals(FurnitureBlock.partnerState(state))) return false;
            level.setBlock(pos.above(), FurnitureBlock.partnerState(active), Block.UPDATE_ALL);
        }
        level.setBlock(pos, active, Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), duration);
        return true;
    }

    static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, String id, BlockHitResult hit) {
        if (player.isSpectator()) return;
        if (id.equals("vacancy_kiosk")) {
            BlockPos base = FurnitureBlock.mainPos(state, pos);
            var main = level.getBlockState(base);
            if (!main.is(state.getBlock()) || !FurnitureBlock.isMain(main)) return;
            if (pulse(level, base, main, player, 18)) LCSounds.VACANCY_START.play(level, base, .38F);
            JobService.openCenter(player, base);
        } else if (id.equals("civic_directory")) {
            var choice = button(state.getValue(FACING), pos, hit);
            if (choice.isEmpty()) {
                player.displayClientMessage(message("map"), true);
                return;
            }
            if (pulse(level, pos, state, player, 12)) LCSounds.MAP_SELECT.play(level, pos, .34F);
            var city = CityRegistry.cityAt(level, pos);
            if (city.isEmpty()) {
                player.displayClientMessage(message("outside"), true);
                return;
            }
            var type = choice.get();
            nearest(city.get().plots(), type, pos).ifPresentOrElse(target -> {
                LCNetwork.sendToPlayer(player, new WaypointPayload(target, type.component(),
                        LCGameplayConfig.SOCIAL.waypointTicks.get()));
                player.displayClientMessage(message("target", type.component(), target.getX(), target.getZ()), true);
            }, () -> player.displayClientMessage(message("missing"), true));
        } else {
            player.displayClientMessage(message("paper"), true);
        }
    }

    static Optional<BlockPos> nearest(List<PlotRecord> plots, PlotType type, BlockPos origin) {
        return plots.stream().filter(p -> p.type() == type)
                .flatMap(p -> p.entrances().isEmpty() ? java.util.stream.Stream.of(p.bounds().getCenter()) : p.entrances().stream())
                .min(Comparator.comparingDouble(p -> p.distSqr(origin)));
    }

    // Project the click onto the actual LCD surface. North-facing displays have +X on the viewer's left.
    static Optional<PlotType> button(Direction front, BlockPos pos, BlockHitResult hit) {
        if (hit.getDirection() != front) return Optional.empty();
        var cursor = hit.getLocation().subtract(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        Direction left = front.getClockWise();
        double x = 16 * (cursor.x * left.getStepX() + cursor.z * left.getStepZ());
        double y = cursor.y * 16;
        if (Math.abs(x) > 6.75 || y < 3 || y > 14) return Optional.empty();
        return Optional.of(y >= 8.5 ? (x > 0 ? PlotType.CITY_HALL : PlotType.JOB_CENTER)
                : (x > 0 ? PlotType.BANK : PlotType.HOSPITAL));
    }

    static void print(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, InteractionHand hand) {
        ItemStack paper = player.getItemInHand(hand);
        if (!ItemStack.isSameItemSameComponents(paper, new ItemStack(Items.PAPER))) {
            player.displayClientMessage(message("paper"), true);
            return;
        }
        if (!pulse(level, pos, state, player, 10)) return;
        var card = new ItemStack(Items.PAPER);
        card.set(DataComponents.CUSTOM_NAME, message("address"));
        card.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(level.dimension().location().toString()),
                Component.literal("X " + pos.getX() + "   Y " + pos.getY() + "   Z " + pos.getZ()))));
        paper.consume(1, player);
        if (paper.isEmpty()) player.setItemInHand(hand, card);
        else if (!player.getInventory().add(card)) player.drop(card, false);
        LCSounds.STAMP_PRESS.play(level, pos, .49F);
    }
}

