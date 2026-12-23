package dev.livingcities.economy;

import dev.livingcities.command.MoneyCommand;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Game-bus listeners for the economy: account opening, daily interest and command registration. */
public final class EconomyEvents {
    /** How often (ticks) online accounts are checked for a new in-game day. */
    private static final int DAY_CHECK_INTERVAL = 100;

    private EconomyEvents() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EconomyEvents::onLogin);
        gameBus.addListener(EconomyEvents::onRespawn);
        gameBus.addListener(EconomyEvents::onServerTick);
        gameBus.addListener(EconomyEvents::onRegisterCommands);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BankService.account(player);
            BankService.processDays(player, true);
            BankService.sync(player);
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BankService.sync(player);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % DAY_CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (BankService.processDays(player, false)) {
                BankService.sync(player);
            }
        }
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        MoneyCommand.register(event.getDispatcher());
    }
}
