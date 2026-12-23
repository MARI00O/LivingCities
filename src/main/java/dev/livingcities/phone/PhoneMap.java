package dev.livingcities.phone;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.family.FamilyService;
import dev.livingcities.job.Employment;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.JobService;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.property.PropertyInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Map app (Stage 11): the plots of the city around the player, their homes, jobs, saved places, meetings and
 * friends who share their location. Tapping the map starts a GPS route (the waypoint marker and the navigation line
 * on the ground).
 */
public final class PhoneMap {
    public static final int MARKER_HOME = 0;
    public static final int MARKER_JOB = 1;
    public static final int MARKER_PIN = 2;
    public static final int MARKER_FRIEND = 3;
    public static final int MARKER_MEETUP = 4;

    private PhoneMap() {
    }

    /** Everything the map shows. Plots come from the city the player is in, or the nearest one. */
    public static CompoundTag state(ServerPlayer player) {
        MinecraftServer server = player.server;
        String language = CitizenNames.languageOf(player);
        PhoneProfile profile = PhoneService.profile(player);
        CompoundTag tag = new CompoundTag();
        BlockPos here = player.blockPosition();
        tag.putInt("x", here.getX());
        tag.putInt("y", here.getY());
        tag.putInt("z", here.getZ());
        tag.putFloat("yaw", player.getYRot());
        tag.putBoolean("overworld", player.level().dimension() == Level.OVERWORLD);

        ListTag cities = new ListTag();
        CityRecord nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (CityRecord city : CityRegistry.data(server).cities()) {
            BoundingBox box = city.bounds();
            CompoundTag entry = new CompoundTag();
            entry.putString("name", city.name(language));
            putBox(entry, box);
            entry.putInt("baseY", city.baseY());
            cities.add(entry);
            double distance = city.contains(here.getX(), here.getZ()) ? -1.0D : box.getCenter().distSqr(here);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = city;
            }
        }
        tag.put("cities", cities);
        if (nearest != null) {
            tag.putString("city", nearest.name(language));
            ListTag plots = new ListTag();
            for (PlotRecord plot : nearest.plots()) {
                CompoundTag entry = new CompoundTag();
                putBox(entry, plot.bounds());
                entry.putInt("type", plot.type().ordinal());
                PhoneNbt.put(entry, "label", plot.type().component(), server);
                plots.add(entry);
            }
            tag.put("plots", plots);
        }

        ListTag markers = new ListTag();
        for (PropertyInfo home : FamilyService.homesOf(server, player.getUUID())) {
            markers.add(marker(server, MARKER_HOME, home.labelWithCity(language), home.entrance(), -1));
        }
        for (Employment employment : JobService.data(server).of(player.getUUID()).jobs) {
            JobDefinition definition = JobService.definition(server, employment.job);
            if (definition != null && employment.workplace.dimension() == Level.OVERWORLD) {
                markers.add(marker(server, MARKER_JOB, definition.name(), employment.workplace.anchor(), -1));
            }
        }
        for (int i = 0; i < profile.pins.size(); i++) {
            PhoneProfile.Pin pin = profile.pins.get(i);
            markers.add(marker(server, MARKER_PIN, Component.literal(pin.name()), pin.pos(), i));
        }
        for (PhoneProfile.Pin friend : friendsSharing(player)) {
            markers.add(marker(server, MARKER_FRIEND, Component.literal(friend.name()), friend.pos(), -1));
        }
        for (PhoneProfile.Meetup meetup : profile.meetups) {
            Component name = CitizenManager.get(server, meetup.citizen())
                    .map(record -> DialogueService.nameOf(server, record, player)).orElse(Component.empty());
            markers.add(marker(server, MARKER_MEETUP, Component.translatable(LCPhoneLang.MAP_MEETUP, name), meetup.pos(), -1));
        }
        tag.put("markers", markers);

        long now = server.overworld().getGameTime();
        ListTag sharing = new ListTag();
        for (Map.Entry<UUID, Long> entry : profile.sharingWith.entrySet()) {
            if (entry.getValue() > now) {
                CompoundTag share = new CompoundTag();
                PhoneNbt.put(share, "name", PhoneContacts.name(player, PhoneContacts.playerKey(entry.getKey())), server);
                share.putInt("seconds", (int) ((entry.getValue() - now) / 20L));
                sharing.add(share);
            }
        }
        tag.put("sharing", sharing);
        ListTag friends = new ListTag();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                CompoundTag friend = new CompoundTag();
                friend.putString("key", PhoneContacts.playerKey(other.getUUID()));
                friend.putString("name", other.getGameProfile().getName());
                friends.add(friend);
            }
        }
        tag.put("players", friends);
        tag.putInt("shareMinutes", LCGameplayConfig.PHONE.locationShareMinutes.get());
        return tag;
    }

    private static void putBox(CompoundTag tag, BoundingBox box) {
        tag.putInt("x0", box.minX());
        tag.putInt("z0", box.minZ());
        tag.putInt("x1", box.maxX());
        tag.putInt("z1", box.maxZ());
    }

    private static CompoundTag marker(MinecraftServer server, int type, Component label, BlockPos pos, int index) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("type", type);
        PhoneNbt.put(tag, "label", label, server);
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        tag.putInt("index", index);
        return tag;
    }

    /** Players who share their live position with this player right now (as name + position). */
    public static List<PhoneProfile.Pin> friendsSharing(ServerPlayer player) {
        MinecraftServer server = player.server;
        long now = server.overworld().getGameTime();
        List<PhoneProfile.Pin> list = new ArrayList<>();
        for (PhoneProfile other : PhoneService.data(server).profiles()) {
            Long until = other.sharingWith.get(player.getUUID());
            if (until == null || until <= now) {
                continue;
            }
            ServerPlayer friend = server.getPlayerList().getPlayer(other.owner);
            if (friend != null && friend.level().dimension() == Level.OVERWORLD) {
                list.add(new PhoneProfile.Pin(friend.getGameProfile().getName(), friend.blockPosition()));
            }
        }
        list.sort(Comparator.comparing(PhoneProfile.Pin::name));
        return list;
    }

    // ------------------------------------------------------------------------------------------------ routes

    /** Parses {@code "x z"} or {@code "x y z"}; a missing Y is found on the ground. */
    @Nullable
    static BlockPos parse(ServerPlayer player, String text) {
        String[] parts = text.trim().split("[ ,]+");
        try {
            if (parts.length == 2) {
                int x = Integer.parseInt(parts[0]);
                int z = Integer.parseInt(parts[1]);
                return new BlockPos(x, groundY(player.serverLevel(), x, z, player.getBlockY()), z);
            }
            if (parts.length == 3) {
                return new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return null;
    }

    /** Ground height at x/z without loading far chunks: the city street level, the loaded terrain or the player's Y. */
    private static int groundY(ServerLevel level, int x, int z, int fallback) {
        CityRecord city = CityRegistry.cityAt(level, x, z).orElse(null);
        if (level.hasChunk(x >> 4, z >> 4)) {
            return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        return city != null ? city.baseY() + 1 : fallback;
    }

    public static void route(ServerPlayer player, String coordinates, String label) {
        BlockPos pos = parse(player, coordinates);
        if (pos == null) {
            return;
        }
        String clean = label.strip();
        routeTo(player, pos, clean.isEmpty() ? Component.translatable(LCPhoneLang.MAP_ROUTE_LABEL)
                : Component.literal(clean.length() > 48 ? clean.substring(0, 48) : clean));
    }

    /** Starts (or, for the same place, stops) a GPS route. */
    public static void routeTo(ServerPlayer player, BlockPos pos, Component label) {
        int ticks = LCGameplayConfig.PHONE.routeMinutes.get() * 1200;
        LCNetwork.sendToPlayer(player, new WaypointPayload(pos, label, ticks));
        player.displayClientMessage(Component.translatable(LCPhoneLang.MAP_ROUTE_STARTED, label,
                (int) Math.round(Math.sqrt(pos.distSqr(player.blockPosition())))), true);
    }

    public static void addPin(ServerPlayer player, String coordinates, String name) {
        PhoneProfile profile = PhoneService.profile(player);
        if (profile.pins.size() >= PhoneProfile.MAX_PINS) {
            PhoneService.feedback(player, Component.translatable(LCPhoneLang.MAP_PIN_LIMIT, PhoneProfile.MAX_PINS), false);
            return;
        }
        BlockPos pos = coordinates.isBlank() ? player.blockPosition() : parse(player, coordinates);
        if (pos == null) {
            return;
        }
        String clean = name.strip();
        if (clean.isEmpty()) {
            clean = Component.translatable(LCPhoneLang.MAP_PIN_DEFAULT, profile.pins.size() + 1).getString();
        }
        if (clean.length() > 32) {
            clean = clean.substring(0, 32);
        }
        profile.pins.add(new PhoneProfile.Pin(clean, pos.immutable()));
        PhoneService.data(player.server).setDirty();
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.MAP_PIN_ADDED, clean), true);
        PhoneService.send(player, "map", state(player));
    }

    public static void removePin(ServerPlayer player, int index) {
        PhoneProfile profile = PhoneService.profile(player);
        if (index >= 0 && index < profile.pins.size()) {
            profile.pins.remove(index);
            PhoneService.data(player.server).setDirty();
            PhoneService.send(player, "map", state(player));
        }
    }

    // ------------------------------------------------------------------------------------------------ sharing

    /** Shares the player's live position with another player for some minutes (0 stops sharing). */
    public static void share(ServerPlayer player, String key, int minutes) {
        UUID other = PhoneContacts.playerOf(key);
        if (other == null || other.equals(player.getUUID())) {
            return;
        }
        PhoneProfile profile = PhoneService.profile(player);
        if (minutes <= 0) {
            profile.sharingWith.remove(other);
            PhoneService.send(player, "map", state(player));
            return;
        }
        int clamped = Math.min(240, minutes);
        profile.sharingWith.put(other, player.server.overworld().getGameTime() + clamped * 1200L);
        PhoneService.data(player.server).setDirty();
        PhoneMessages.shareLocation(player, other, player.blockPosition());
        PhoneService.notify(player.server, other, Component.translatable(LCPhoneLang.NOTIFY_SHARING, player.getGameProfile().getName()),
                Component.translatable(LCPhoneLang.NOTIFY_SHARING_TEXT, clamped), PhoneApp.MAP, "");
        PhoneService.feedback(player, Component.translatable(LCPhoneLang.MAP_SHARED, PhoneContacts.name(player, key), clamped), true);
        if (PhoneService.viewing(player.getUUID()) == PhoneApp.MAP) {
            PhoneService.send(player, "map", state(player));
        }
    }

    /** "Share location" in a player conversation. */
    public static void shareFromThread(ServerPlayer player, String key) {
        share(player, key, LCGameplayConfig.PHONE.locationShareMinutes.get());
    }

    /** Drops expired location shares (once a second). */
    public static void tick(MinecraftServer server, long now) {
        if (now % 200L != 0L) {
            return;
        }
        for (PhoneProfile profile : PhoneService.data(server).profiles()) {
            profile.sharingWith.values().removeIf(until -> until <= now);
        }
    }
}
