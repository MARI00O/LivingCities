package dev.livingcities.furniture;

import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class ShopliftingService {
    private static final Map<UUID, Fitting> FITTINGS = new HashMap<>();

    private record Fitting(BlockPos rackPos, Garment style, long price) {
    }

    public static boolean isTryingOn(ServerPlayer player) {
        return FITTINGS.containsKey(player.getUUID());
    }

    public static void startFitting(ServerPlayer player, BlockPos rackPos, Garment style) {
        FITTINGS.put(player.getUUID(), new Fitting(rackPos, style, style.cents));
    }

    public static void clear() {
        FITTINGS.clear();
    }

    public static boolean tryReturn(ServerPlayer player, ItemStack stack) {
        Fitting fitting = FITTINGS.get(player.getUUID());
        if (fitting == null) {
            return false;
        }
        if (stack.getItem() instanceof Garment.Clothing c && c.style == fitting.style()) {
            FITTINGS.remove(player.getUUID());
            return true;
        }
        return false;
    }

    public static void tick(MinecraftServer server) {
        if (FITTINGS.isEmpty()) {
            return;
        }
        for (UUID id : new ArrayList<>(FITTINGS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            Fitting fitting = FITTINGS.get(id);
            if (player == null || fitting == null) {
                FITTINGS.remove(id);
                continue;
            }
            boolean leftShop = player.level() != server.overworld() || player.blockPosition().distSqr(fitting.rackPos()) > 100.0;
            if (leftShop) {
                FITTINGS.remove(id);
                punishEscape(player, fitting);
            }
        }
    }

    public static void onLogout(ServerPlayer player) {
        Fitting fitting = FITTINGS.remove(player.getUUID());
        if (fitting != null) {
            BankService.chargeFine(player, fitting.price() * 2L);
        }
    }

    private static void punishEscape(ServerPlayer player, Fitting fitting) {
        long price = fitting.price();
        boolean witnessed = GarmentRailBlock.hasWitness(player.level(), fitting.rackPos(), player);
        if (witnessed) {
            boolean takenBack = takeBack(player, fitting.style());
            long fine = takenBack ? price : price * 2L;
            BankService.chargeFine(player, fine);
            String msg = takenBack ? "Продавец остановил вас на выходе! Вещь изъята, штраф: " : "Вас заметили с неоплаченной вещью! Штраф 2x: ";
            player.displayClientMessage(Component.literal(msg + Money.text(fine, player).getString()).withStyle(ChatFormatting.RED), false);
            return;
        }
        if (player.level().random.nextFloat() < 0.60F) {
            long fine = price * 2L;
            BankService.chargeFine(player, fine);
            player.displayClientMessage(Component.literal("Камеры в ателье вычислили кражу! Штраф 2x: " + Money.text(fine, player).getString()).withStyle(ChatFormatting.GOLD), false);
        } else {
            player.displayClientMessage(Component.literal("Чистая кража! Вы скрылись с вещью.").withStyle(ChatFormatting.GREEN), false);
        }
    }

    private static boolean takeBack(ServerPlayer player, Garment style) {
        for (var list : List.of(player.getInventory().items, player.getInventory().armor, player.getInventory().offhand)) {
            for (ItemStack stack : list) {
                if (stack.getItem() instanceof Garment.Clothing c && c.style == style) {
                    stack.shrink(1);
                    player.getInventory().setChanged();
                    return true;
                }
            }
        }
        return false;
    }
}
