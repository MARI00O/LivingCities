package dev.livingcities.citizen;

import java.util.ArrayList;
import java.util.List;
import dev.livingcities.citizen.ai.CitizenSchedule;
import dev.livingcities.command.LCCommand;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Game-bus hooks for citizens: the cheap background simulation of citizens whose chunks are not loaded and the
 * {@code /lc} command.
 */
public final class CitizenEvents {
    private CitizenEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(CitizenEvents::onServerTick);
        bus.addListener(CitizenEvents::onRegisterCommands);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int interval = LCGameplayConfig.CITIZENS.simulationIntervalTicks.get();
        if (server.getTickCount() % interval != 0) {
            return;
        }
        CitizenSavedData data = CitizenManager.data(server);
        if (data.size() == 0) {
            return;
        }
        boolean routines = LCGameplayConfig.CITIZENS.dailyRoutines.get();
        long dayTime = server.overworld().getDayTime();
        boolean changed = false;
        List<CitizenId> strayOfficers = new ArrayList<>();
        for (CitizenRecord record : data.records()) {
            if (data.isLoaded(record.id())) {
                continue;
            }
            if (record.temporary()) {
                // An on-call officer whose chunk unloaded is not coming back.
                strayOfficers.add(record.id());
                continue;
            }
            // Unloaded citizens only drift towards their usual mood and follow their timetable on paper.
            int mood = record.mood();
            CitizenActivity before = record.activity();
            record.driftMood();
            record.setActivity(routines ? CitizenSchedule.predictedActivity(record, dayTime) : CitizenActivity.IDLE);
            changed |= mood != record.mood() || before != record.activity();
        }
        if (changed) {
            data.setDirty();
        }
        for (CitizenId id : strayOfficers) {
            CitizenManager.remove(server, id);
        }
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        LCCommand.register(event.getDispatcher(), event.getBuildContext());
    }
}
