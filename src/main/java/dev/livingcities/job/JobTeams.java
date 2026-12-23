package dev.livingcities.job;

import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Team tasks: delivery routes, patrols, building sites and cleaning rounds. One task exists per job and workplace
 * while anyone is on shift there; everyone on that shift works on it together. Each finished part is paid to the
 * worker who did it, and every contributor gets the team bonus when the whole batch is done.
 */
final class JobTeams {
    private static final int BATCH_PAUSE_TICKS = 100;
    private static final double ROUTE_REACH = 3.5D;
    private static final double MARKER_RANGE = 64.0D;

    private static final Map<String, Team> TEAMS = new LinkedHashMap<>();

    private JobTeams() {
    }

    static final class Team {
        final String key;
        final ResourceLocation job;
        final JobDefinition definition;
        final Workplace workplace;
        final Set<UUID> members = new LinkedHashSet<>();
        final List<BlockPos> spots = new ArrayList<>();
        boolean[] done = new boolean[0];
        /** Parts finished by each worker in the current batch. */
        final Map<UUID, Integer> parts = new HashMap<>();
        long nextBatchAt;
        int batches;

        Team(String key, ResourceLocation job, JobDefinition definition, Workplace workplace) {
            this.key = key;
            this.job = job;
            this.definition = definition;
            this.workplace = workplace;
        }

        TaskType type() {
            return definition.task().type();
        }

        int doneCount() {
            int count = 0;
            for (boolean d : done) {
                if (d) {
                    count++;
                }
            }
            return count;
        }

        boolean active() {
            return !spots.isEmpty();
        }
    }

    static String keyOf(ResourceLocation job, Workplace workplace) {
        return job + "|" + workplace.key();
    }

    @Nullable
    static Team teamOf(ActiveShift shift) {
        return TEAMS.get(keyOf(shift.job, shift.workplace));
    }

    /** Names of the other players on the same team. */
    static List<String> coworkers(MinecraftServer server, ServerPlayer player, ActiveShift shift) {
        Team team = teamOf(shift);
        List<String> names = new ArrayList<>();
        if (team != null) {
            for (UUID member : team.members) {
                ServerPlayer other = server.getPlayerList().getPlayer(member);
                if (other != null && !member.equals(player.getUUID())) {
                    names.add(other.getGameProfile().getName());
                }
            }
        }
        return names;
    }

    // ------------------------------------------------------------------------------------------------ membership

    static void join(ServerPlayer player, ActiveShift shift) {
        String key = keyOf(shift.job, shift.workplace);
        Team team = TEAMS.computeIfAbsent(key, k -> new Team(k, shift.job, shift.definition, shift.workplace));
        team.members.add(player.getUUID());
        for (UUID member : team.members) {
            ServerPlayer other = player.server.getPlayerList().getPlayer(member);
            if (other != null && other != player) {
                other.displayClientMessage(Component.translatable(LCLang.JOB_TEAM_JOINED, player.getDisplayName()), false);
            }
        }
        if (team.type() == TaskType.CONSTRUCTION) {
            handOutMaterial(player, shift);
        }
    }

    static void leave(ServerPlayer player, ActiveShift shift) {
        String key = keyOf(shift.job, shift.workplace);
        Team team = TEAMS.get(key);
        if (team == null) {
            return;
        }
        team.members.remove(player.getUUID());
        team.parts.remove(player.getUUID());
        if (team.type() == TaskType.CONSTRUCTION) {
            takeBackMaterial(player, shift);
        }
        if (team.members.isEmpty()) {
            disband(player.server, team);
            TEAMS.remove(key);
        } else {
            for (UUID member : team.members) {
                ServerPlayer other = player.server.getPlayerList().getPlayer(member);
                if (other != null) {
                    other.displayClientMessage(Component.translatable(LCLang.JOB_TEAM_LEFT, player.getDisplayName()), false);
                }
            }
        }
    }

    /** Removes what the team left in the world: unfinished building sites and remaining litter. */
    private static void disband(MinecraftServer server, Team team) {
        JobVisitors.releaseTeam(server, team.key);
        ServerLevel level = server.getLevel(team.workplace.dimension());
        if (level == null) {
            return;
        }
        clearSpots(level, team);
        team.spots.clear();
        team.done = new boolean[0];
    }

    private static void clearSpots(ServerLevel level, Team team) {
        Block material = material(team.definition);
        for (BlockPos pos : team.spots) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (team.type() == TaskType.CLEANING && state.is(LCBlocks.LITTER.get())
                    || team.type() == TaskType.CONSTRUCTION && material != null && state.is(material)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    static void onServerStopping(MinecraftServer server) {
        for (Team team : TEAMS.values()) {
            disband(server, team);
        }
        TEAMS.clear();
    }

    static void clear() {
        TEAMS.clear();
    }

    // ------------------------------------------------------------------------------------------------ material

    @Nullable
    static Block material(JobDefinition definition) {
        return definition.task().material().map(item -> item instanceof BlockItem blockItem ? blockItem.getBlock() : null).orElse(null);
    }

    private static int materialStack(JobDefinition definition) {
        return Math.min(64, definition.task().size());
    }

    private static void handOutMaterial(ServerPlayer player, ActiveShift shift) {
        Item item = shift.definition.task().material().orElse(null);
        if (item == null) {
            return;
        }
        int count = materialStack(shift.definition);
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        shift.materialOut += count;
        player.displayClientMessage(Component.translatable(LCLang.JOB_MATERIAL_GIVEN, count, new ItemStack(item).getHoverName()), false);
    }

    /** Takes back the building material that was handed out and not used. */
    private static void takeBackMaterial(ServerPlayer player, ActiveShift shift) {
        Item item = shift.definition.task().material().orElse(null);
        if (item == null || shift.materialOut <= 0) {
            return;
        }
        int remaining = shift.materialOut;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        shift.materialOut = 0;
        inventory.setChanged();
    }

    // ------------------------------------------------------------------------------------------------ ticking

    /** Runs every 10 ticks: starts batches, checks route stops, validates sites and draws markers. */
    static void tick(MinecraftServer server, boolean drawMarkers) {
        long now = server.overworld().getGameTime();
        for (Iterator<Team> it = TEAMS.values().iterator(); it.hasNext(); ) {
            Team team = it.next();
            team.members.removeIf(member -> server.getPlayerList().getPlayer(member) == null || JobService.shift(member) == null);
            if (team.members.isEmpty()) {
                disband(server, team);
                it.remove();
                continue;
            }
            ServerLevel level = server.getLevel(team.workplace.dimension());
            if (level == null) {
                continue;
            }
            if (!team.active()) {
                if (now >= team.nextBatchAt) {
                    startBatch(server, level, team);
                }
                continue;
            }
            switch (team.type()) {
                case DELIVERY, PATROL -> checkRoute(server, team);
                case CONSTRUCTION, CLEANING -> validateSpots(level, team);
                default -> {
                }
            }
            if (team.doneCount() >= team.spots.size()) {
                finishBatch(server, level, team, now);
            } else if (drawMarkers) {
                drawMarkers(server, level, team);
            }
        }
    }

    private static void startBatch(MinecraftServer server, ServerLevel level, Team team) {
        RandomSource random = level.getRandom();
        List<BlockPos> spots = switch (team.type()) {
            case DELIVERY, PATROL -> route(server, level, team, random);
            case CONSTRUCTION -> site(level, team, random);
            case CLEANING -> litter(level, team, random);
            default -> List.of();
        };
        if (spots.isEmpty()) {
            team.nextBatchAt = level.getGameTime() + BATCH_PAUSE_TICKS * 4L;
            return;
        }
        team.spots.clear();
        team.spots.addAll(spots);
        team.done = new boolean[spots.size()];
        team.parts.clear();
        team.batches++;
        String key = switch (team.type()) {
            case DELIVERY -> LCLang.JOB_BATCH_DELIVERY;
            case PATROL -> LCLang.JOB_BATCH_PATROL;
            case CONSTRUCTION -> LCLang.JOB_BATCH_CONSTRUCTION;
            default -> LCLang.JOB_BATCH_CLEANING;
        };
        for (UUID member : team.members) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player != null) {
                player.displayClientMessage(Component.translatable(key, spots.size()), false);
                ActiveShift shift = JobService.shift(member);
                if (team.type() == TaskType.CONSTRUCTION && shift != null && team.batches > 1) {
                    int needed = spots.size() / Math.max(1, team.members.size()) + 1;
                    // A supplier brings the material; if nobody can come, it is handed out right away.
                    if (!JobVisitors.requestSupply(player, shift, needed)) {
                        topUpMaterial(player, shift, needed);
                    }
                }
            }
        }
    }

    private static void topUpMaterial(ServerPlayer player, ActiveShift shift, int needed) {
        Item item = shift.definition.task().material().orElse(null);
        if (item == null) {
            return;
        }
        int have = player.getInventory().countItem(item);
        if (have >= needed) {
            return;
        }
        giveMaterial(player, shift, Math.min(64, needed - have));
    }

    /** Gives the worker building material (taken back at the end of the shift if unused). */
    static void giveMaterial(ServerPlayer player, ActiveShift shift, int count) {
        Item item = shift.definition.task().material().orElse(null);
        if (item == null || count <= 0) {
            return;
        }
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        shift.materialOut += count;
    }

    private static void finishBatch(MinecraftServer server, ServerLevel level, Team team, long now) {
        long batchValue = team.definition.task().pay() * team.spots.size();
        int bonusPercent = LCGameplayConfig.JOBS.teamBonusPercent.get();
        for (UUID member : team.members) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            ActiveShift shift = JobService.shift(member);
            if (player == null || shift == null) {
                continue;
            }
            int own = team.parts.getOrDefault(member, 0);
            if (own > 0 && bonusPercent > 0) {
                long bonus = JobService.scaled(player, shift, batchValue * bonusPercent / 100L);
                shift.earned += bonus;
                player.displayClientMessage(Component.translatable(LCLang.JOB_BATCH_DONE_BONUS, own, team.spots.size(),
                        dev.livingcities.economy.Money.text(bonus, player)), false);
            } else {
                player.displayClientMessage(Component.translatable(LCLang.JOB_BATCH_DONE, own, team.spots.size()), false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        }
        if (team.type() == TaskType.CONSTRUCTION) {
            // The finished section is taken away so the site can be built again.
            for (BlockPos pos : team.spots) {
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 3, 0.3D, 0.3D, 0.3D, 0.01D);
            }
            clearSpots(level, team);
        }
        team.spots.clear();
        team.done = new boolean[0];
        team.parts.clear();
        team.nextBatchAt = now + BATCH_PAUSE_TICKS;
        JobVisitors.releaseTeam(server, team.key);
    }

    // ------------------------------------------------------------------------------------------------ routes

    private static List<BlockPos> route(MinecraftServer server, ServerLevel level, Team team, RandomSource random) {
        int count = Math.max(2, team.definition.task().size());
        int range = team.definition.task().range();
        BlockPos anchor = team.workplace.anchor();
        List<BlockPos> stops = new ArrayList<>();
        if (team.workplace.city().isPresent()) {
            CityRecord city = CityRegistry.get(server, team.workplace.city().get());
            if (city != null) {
                List<BlockPos> candidates = new ArrayList<>();
                for (PlotRecord plot : city.plots()) {
                    if (plot.id() == team.workplace.plot() || plot.entrances().isEmpty()) {
                        continue;
                    }
                    BlockPos entrance = plot.entrances().getFirst();
                    if (entrance.distSqr(anchor) <= (double) range * range) {
                        candidates.add(entrance);
                    }
                }
                java.util.Collections.shuffle(candidates, new java.util.Random(random.nextLong()));
                for (BlockPos candidate : candidates) {
                    if (stops.size() >= count) {
                        break;
                    }
                    if (stops.stream().allMatch(s -> s.distSqr(candidate) >= 64.0D)) {
                        stops.add(candidate);
                    }
                }
            }
        }
        for (int attempt = 0; attempt < 60 && stops.size() < count; attempt++) {
            int radius = range / 4 + random.nextInt(Math.max(1, range - range / 4));
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int x = anchor.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = anchor.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos column = new BlockPos(x, anchor.getY(), z);
            if (!level.isLoaded(column)) {
                continue;
            }
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (Math.abs(ground.getY() - anchor.getY()) > 24 || !level.getFluidState(ground.below()).isEmpty()) {
                continue;
            }
            if (stops.stream().allMatch(s -> s.distSqr(ground) >= 64.0D)) {
                stops.add(ground);
            }
        }
        return stops;
    }

    private static void checkRoute(MinecraftServer server, Team team) {
        for (UUID member : team.members) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            ActiveShift shift = JobService.shift(member);
            if (player == null || shift == null || player.level().dimension() != team.workplace.dimension()) {
                continue;
            }
            for (int i = 0; i < team.spots.size(); i++) {
                if (team.done[i]) {
                    continue;
                }
                BlockPos stop = team.spots.get(i);
                double dx = player.getX() - (stop.getX() + 0.5D);
                double dz = player.getZ() - (stop.getZ() + 0.5D);
                double dy = player.getY() - stop.getY();
                if (team.type() == TaskType.DELIVERY) {
                    // The recipient comes to the door; the parcel is handed over by right-clicking them.
                    JobVisitors.nearStop(player, team, i, stop, Math.sqrt(dx * dx + dz * dz));
                    if (JobVisitors.hasRecipient(server, team, i)) {
                        continue;
                    }
                }
                if (dx * dx + dz * dz <= ROUTE_REACH * ROUTE_REACH && Math.abs(dy) <= 4.0D) {
                    team.done[i] = true;
                    credit(player, shift, team);
                    player.serverLevel().playSound(null, stop, team.type() == TaskType.DELIVERY
                            ? SoundEvents.BUNDLE_DROP_CONTENTS : SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ sites

    /** A wall section of material blocks at an open spot of the workplace, listed bottom row first. */
    private static List<BlockPos> site(ServerLevel level, Team team, RandomSource random) {
        if (material(team.definition) == null) {
            return List.of();
        }
        int size = Math.max(4, team.definition.task().size());
        int height = size >= 9 ? 3 : 2;
        int length = Math.max(2, Math.min(6, (size + height - 1) / height));
        BoundingBox area = team.workplace.area();
        BlockPos anchor = team.workplace.anchor();
        for (int attempt = 0; attempt < 80; attempt++) {
            int x = area.minX() + random.nextInt(Math.max(1, area.getXSpan()));
            int z = area.minZ() + random.nextInt(Math.max(1, area.getZSpan()));
            Direction along = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
            BlockPos column = new BlockPos(x, anchor.getY(), z);
            if (!level.isLoaded(column) || !level.isLoaded(column.relative(along, length))) {
                continue;
            }
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (Math.abs(ground.getY() - anchor.getY()) > 3) {
                continue;
            }
            List<BlockPos> spots = new ArrayList<>();
            boolean ok = true;
            for (int row = 0; row < height && ok; row++) {
                for (int i = 0; i < length; i++) {
                    BlockPos pos = ground.relative(along, i).above(row);
                    if (!area.isInside(pos) || !level.getBlockState(pos).isAir()
                            || row == 0 && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                            || occupiedByOtherTeam(team, pos)) {
                        ok = false;
                        break;
                    }
                    spots.add(pos.immutable());
                }
            }
            if (ok && level.getBlockState(ground.relative(along.getOpposite())).isAir()) {
                return spots;
            }
        }
        return List.of();
    }

    private static boolean occupiedByOtherTeam(Team team, BlockPos pos) {
        for (Team other : TEAMS.values()) {
            if (other != team && other.spots.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /** Litter on free floor spots inside the workplace. */
    private static List<BlockPos> litter(ServerLevel level, Team team, RandomSource random) {
        int count = Math.max(1, team.definition.task().size());
        BoundingBox area = team.workplace.area();
        BlockState litter = LCBlocks.LITTER.get().defaultBlockState();
        List<BlockPos> spots = new ArrayList<>();
        for (int attempt = 0; attempt < 400 && spots.size() < count; attempt++) {
            BlockPos pos = new BlockPos(area.minX() + random.nextInt(Math.max(1, area.getXSpan())),
                    area.minY() + random.nextInt(Math.max(1, area.getYSpan())),
                    area.minZ() + random.nextInt(Math.max(1, area.getZSpan())));
            if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || !litter.canSurvive(level, pos) || occupiedByOtherTeam(team, pos) || spots.contains(pos)) {
                continue;
            }
            // Prefer floors under a roof (inside the building); accept open ground in the yard half of the time.
            if (level.canSeeSky(pos) && random.nextBoolean()) {
                continue;
            }
            level.setBlock(pos, litter.setValue(LitterBlock.VARIANT, random.nextInt(LitterBlock.VARIANTS)), Block.UPDATE_ALL);
            spots.add(pos.immutable());
        }
        return spots;
    }

    private static void validateSpots(ServerLevel level, Team team) {
        Block material = material(team.definition);
        for (int i = 0; i < team.spots.size(); i++) {
            BlockPos pos = team.spots.get(i);
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (team.type() == TaskType.CLEANING) {
                if (!state.is(LCBlocks.LITTER.get())) {
                    team.done[i] = true;
                }
            } else if (material != null) {
                team.done[i] = state.is(material);
            }
        }
    }

    /** A worker placed a block; returns whether it was a site spot (and pays for it). */
    static void onPlaced(ServerPlayer player, BlockPos pos, BlockState state) {
        ActiveShift shift = JobService.shift(player.getUUID());
        if (shift == null || shift.definition.task().type() != TaskType.CONSTRUCTION) {
            return;
        }
        Team team = teamOf(shift);
        Block material = material(shift.definition);
        if (team == null || material == null || !state.is(material)) {
            return;
        }
        int index = team.spots.indexOf(pos);
        if (index < 0 || team.done[index]) {
            return;
        }
        team.done[index] = true;
        shift.materialOut = Math.max(0, shift.materialOut - 1);
        credit(player, shift, team);
    }

    /** A worker broke a block: picking up litter pays; breaking a placed site block undoes that spot. */
    static void onBroken(ServerPlayer player, BlockPos pos, BlockState state) {
        ActiveShift shift = JobService.shift(player.getUUID());
        if (shift == null) {
            return;
        }
        Team team = teamOf(shift);
        if (team == null) {
            return;
        }
        int index = team.spots.indexOf(pos);
        if (index < 0) {
            return;
        }
        if (team.type() == TaskType.CLEANING && state.is(LCBlocks.LITTER.get()) && !team.done[index]) {
            team.done[index] = true;
            credit(player, shift, team);
        } else if (team.type() == TaskType.CONSTRUCTION && team.done[index]) {
            team.done[index] = false;
        }
    }

    private static void credit(ServerPlayer player, ActiveShift shift, Team team) {
        team.parts.merge(player.getUUID(), 1, Integer::sum);
        JobService.payUnits(player, shift, 1);
    }

    /** A courier handed the parcel of route stop {@code stop} to its recipient; returns whether it counted. */
    static boolean deliverTo(ServerPlayer player, ActiveShift shift, Team team, int stop) {
        if (!team.active() || stop < 0 || stop >= team.spots.size() || team.done[stop]) {
            return false;
        }
        team.done[stop] = true;
        credit(player, shift, team);
        player.serverLevel().playSound(null, team.spots.get(stop), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 1.2F);
        return true;
    }

    /**
     * Drops up to {@code count} piles of litter around {@code center} for a cleaning team (a citizen showed the
     * janitor a mess). Returns how many were placed.
     */
    static int addLitter(ServerLevel level, Team team, BlockPos center, int count) {
        if (team.type() != TaskType.CLEANING) {
            return 0;
        }
        RandomSource random = level.getRandom();
        BlockState litter = LCBlocks.LITTER.get().defaultBlockState();
        List<BlockPos> added = new ArrayList<>();
        for (int attempt = 0; attempt < 40 && added.size() < count; attempt++) {
            BlockPos pos = center.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            if (pos.equals(center) || !level.isLoaded(pos) || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || !litter.canSurvive(level, pos) || occupiedByOtherTeam(team, pos) || team.spots.contains(pos) || added.contains(pos)) {
                continue;
            }
            level.setBlock(pos, litter.setValue(LitterBlock.VARIANT, random.nextInt(LitterBlock.VARIANTS)), Block.UPDATE_ALL);
            added.add(pos.immutable());
        }
        if (!added.isEmpty()) {
            int old = team.spots.size();
            team.spots.addAll(added);
            team.done = java.util.Arrays.copyOf(team.done, team.spots.size());
            for (int i = old; i < team.done.length; i++) {
                team.done[i] = false;
            }
        }
        return added.size();
    }

    // ------------------------------------------------------------------------------------------------ display

    private static void drawMarkers(MinecraftServer server, ServerLevel level, Team team) {
        ParticleOptions particle = switch (team.type()) {
            case DELIVERY -> ParticleTypes.HAPPY_VILLAGER;
            case PATROL -> ParticleTypes.END_ROD;
            case CONSTRUCTION -> ParticleTypes.COMPOSTER;
            default -> ParticleTypes.WAX_ON;
        };
        boolean column = team.type() == TaskType.DELIVERY || team.type() == TaskType.PATROL;
        for (UUID member : team.members) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player == null || player.level() != level) {
                continue;
            }
            for (int i = 0; i < team.spots.size(); i++) {
                if (team.done[i]) {
                    continue;
                }
                BlockPos pos = team.spots.get(i);
                if (pos.distToCenterSqr(player.position()) > MARKER_RANGE * MARKER_RANGE) {
                    continue;
                }
                if (column) {
                    for (int dy = 0; dy < 4; dy++) {
                        level.sendParticles(player, particle, true, pos.getX() + 0.5D, pos.getY() + 0.5D + dy, pos.getZ() + 0.5D,
                                2, 0.15D, 0.25D, 0.15D, 0.0D);
                    }
                } else {
                    level.sendParticles(player, particle, true, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                            3, 0.25D, 0.25D, 0.25D, 0.0D);
                }
            }
        }
    }

    /** Status line and nearest target of a worker's team task. */
    static void describe(ServerPlayer player, ActiveShift shift) {
        Team team = teamOf(shift);
        if (team == null) {
            shift.status = Component.empty();
            shift.target = null;
            return;
        }
        if (!team.active()) {
            long seconds = Math.max(1L, (team.nextBatchAt - player.serverLevel().getGameTime()) / 20L);
            shift.status = Component.translatable(LCLang.JOB_STATUS_NEXT_BATCH, seconds);
            shift.target = null;
            return;
        }
        String key = switch (team.type()) {
            case DELIVERY -> LCLang.JOB_STATUS_DELIVERY;
            case PATROL -> LCLang.JOB_STATUS_PATROL;
            case CONSTRUCTION -> LCLang.JOB_STATUS_CONSTRUCTION;
            default -> LCLang.JOB_STATUS_CLEANING;
        };
        shift.status = Component.translatable(key, team.doneCount(), team.spots.size(), team.parts.getOrDefault(player.getUUID(), 0));
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < team.spots.size(); i++) {
            if (!team.done[i]) {
                double distance = team.spots.get(i).distToCenterSqr(player.position());
                if (distance < best) {
                    best = distance;
                    nearest = team.spots.get(i);
                }
            }
        }
        shift.target = nearest;
    }

    /** Completes the current batch at once (debug command). */
    static boolean completeBatch(ServerPlayer player, ActiveShift shift) {
        Team team = teamOf(shift);
        if (team == null || !team.active()) {
            return false;
        }
        ServerLevel level = player.server.getLevel(team.workplace.dimension());
        if (level == null) {
            return false;
        }
        int missing = 0;
        Block material = material(team.definition);
        for (int i = 0; i < team.spots.size(); i++) {
            if (!team.done[i]) {
                team.done[i] = true;
                missing++;
                BlockPos pos = team.spots.get(i);
                if (team.type() == TaskType.CLEANING) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                } else if (team.type() == TaskType.CONSTRUCTION && material != null) {
                    level.setBlock(pos, material.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        team.parts.merge(player.getUUID(), missing, Integer::sum);
        JobService.payUnits(player, shift, missing);
        finishBatch(player.server, level, team, level.getGameTime());
        return true;
    }
}
