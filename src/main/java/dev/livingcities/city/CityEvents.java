package dev.livingcities.city;

import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.gen.CityGenSettings;
import dev.livingcities.city.gen.CityGeometry;
import dev.livingcities.city.gen.CityPlanner;
import dev.livingcities.city.gen.CityRegistration;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCWorldgen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-side city hooks: installs the generation settings when the overworld loads, populates cities near players,
 * shows the city name when a player enters, keeps monsters from spawning in streets and registers cities whose
 * registration was lost (e.g. after a crash).
 */
public final class CityEvents {
    private static final Map<UUID, ResourceLocation> CURRENT = new HashMap<>();

    private CityEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(CityEvents::onLevelLoad);
        bus.addListener(CityEvents::onServerStopped);
        bus.addListener(CityEvents::onServerTick);
        bus.addListener(CityEvents::onSpawnCheck);
        bus.addListener(CityEvents::onLogout);
        CityPedestrians.register(bus);
        dev.livingcities.shop.ShopCustomers.register(bus);
    }

    private static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            CityGenSettings.install(CityRegistry.data(level.getServer()), level.getSeed());
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        CityGenSettings.clear();
        CityRegistration.clear();
        CURRENT.clear();
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CURRENT.remove(event.getEntity().getUUID());
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        CityPopulation.tick(server);
        CityPedestrians.tick(server);
        dev.livingcities.shop.ShopCustomers.tick(server);
        if (server.getTickCount() % 10 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = player.serverLevel();
            Optional<CityRecord> city = CityRegistry.cityAt(level, player.blockPosition());
            ResourceLocation now = city.map(CityRecord::id).orElse(null);
            ResourceLocation before = CURRENT.get(player.getUUID());
            if (now == null && server.getTickCount() % 100 == 0) {
                recoverRegistration(level, player);
            }
            if (now == null ? before == null : now.equals(before)) {
                continue;
            }
            if (now == null) {
                CURRENT.remove(player.getUUID());
            } else {
                CURRENT.put(player.getUUID(), now);
            }
            if (!LCGameplayConfig.CITY.entryTitle.get()) {
                continue;
            }
            String language = CitizenNames.languageOf(player);
            if (city.isPresent()) {
                CityRecord record = city.get();
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
                player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(LCLang.CITY_TITLE_SUBTITLE,
                        Component.translatable(record.style().translationKey()), record.residents().size()).withStyle(ChatFormatting.GRAY)));
                player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(record.name(language)).withStyle(ChatFormatting.GOLD)));
            } else {
                CityRecord left = CityRegistry.get(server, before);
                if (left != null) {
                    player.displayClientMessage(Component.translatable(LCLang.CITY_LEAVE, left.name(language)), true);
                }
            }
        }
    }

    /** A player stands in a generated city that is missing from the world data: register it now. */
    private static void recoverRegistration(ServerLevel level, ServerPlayer player) {
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        CityGenSettings settings = CityGenSettings.get();
        CityGeometry geometry = CityGeometry.forChunk(level.getSeed(), player.chunkPosition().x, player.chunkPosition().z, settings);
        if (geometry == null || !geometry.contains(player.getBlockX(), player.getBlockZ())
                || settings.knownAt(geometry.regionX(), geometry.regionZ()) != null) {
            return;
        }
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(LCWorldgen.CITY);
        if (structure == null || !level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid()) {
            return;
        }
        CityPlanner.plan(level, geometry.regionX(), geometry.regionZ())
                .ifPresent(plan -> CityRegistration.ensure(level.getServer(), plan));
    }

    private static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (!LCGameplayConfig.CITY.preventMonsterSpawns.get()) {
            return;
        }
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.PATROL) {
            return;
        }
        if (event.getEntity().getType().getCategory() != MobCategory.MONSTER) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
                && CityRegistry.cityAt(level, (int) Math.floor(event.getX()), (int) Math.floor(event.getZ())).isPresent()) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }
}
