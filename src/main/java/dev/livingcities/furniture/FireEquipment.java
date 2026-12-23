package dev.livingcities.furniture;

import dev.livingcities.property.PropertyProtection;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.function.Predicate;

import static dev.livingcities.furniture.FurnitureBlock.LIT;

/** Station signals use block states. Only manual interactions query nearby loaded blocks. */
public final class FireEquipment {
    private static final int LINK = 10;
    private static final int SUPPLY = 6;
    private FireEquipment() {}

    static boolean handles(String id) {
        return switch (id) {
            case "fire_alarm", "fire_dispatch", "air_pack", "fire_extinguisher", "fire_hose" -> true;
            default -> false;
        };
    }

    private static void message(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.livingcities.fire." + key, args), true);
    }

    private static boolean allowed(Player player, BlockPos pos) {
        return player instanceof ServerPlayer server && !player.isSpectator()
                && server.serverLevel().mayInteract(player, pos)
                && PropertyProtection.denial(server, pos, PropertyProtection.Use.CONTAINER).isEmpty();
    }

    static void use(String id, ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (!allowed(player, pos)) {
            message(player, "locked");
            return;
        }
        switch (id) {
            case "fire_alarm" -> {
                boolean on = !state.getValue(LIT);
                set(level, pos, on);
                syncConsoles(level, pos);
                (on ? LCSounds.STATION_CALL : LCSounds.STATION_RESET).play(level, pos, on ? .67F : .38F);
                message(player, on ? "signal" : "silenced");
            }
            case "fire_dispatch" -> dispatch(level, pos, player);
            case "air_pack" -> {
                if (state.getValue(LIT)) {
                    message(player, "recharge");
                    return;
                }
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0));
                LCSounds.AIR_VALVE.play(level, pos, .46F);
                message(player, "air");
                cooldown(level, pos, 1200);
            }
            case "fire_hose", "fire_extinguisher" -> {
                if (state.getValue(LIT)) {
                    message(player, "recharge");
                    return;
                }
                suppress(level, pos, state, player, id.equals("fire_hose"));
            }
        }
    }

    static boolean momentary(String id) {
        return id.equals("air_pack") || id.equals("fire_hose") || id.equals("fire_extinguisher");
    }

    private static void cooldown(ServerLevel level, BlockPos pos, int ticks) {
        set(level, pos, true);
        level.scheduleTick(pos, level.getBlockState(pos).getBlock(), ticks);
    }

    static void set(ServerLevel level, BlockPos pos, boolean on) {
        var state = level.getBlockState(pos);
        if (state.hasProperty(LIT) && state.getValue(LIT) != on) {
            level.setBlock(pos, state.setValue(LIT, on), Block.UPDATE_ALL);
        }
    }

    private static List<BlockPos> nearby(ServerLevel level, BlockPos pos, Block target, int radius, boolean litOnly) {
        return nearby(level, pos, radius, state -> state.is(target) && (!litOnly || state.getValue(LIT)));
    }

    private static List<BlockPos> nearby(ServerLevel level, BlockPos pos, int radius, Predicate<BlockState> matches) {
        List<BlockPos> result = new ArrayList<>();
        for (var p : BlockPos.betweenClosed(pos.offset(-radius, -4, -radius), pos.offset(radius, 4, radius))) {
            if (p.distSqr(pos) > radius * radius || !level.isLoaded(p)) continue;
            if (matches.test(level.getBlockState(p))) result.add(p.immutable());
        }
        return result;
    }

    private static List<BlockPos> calls(ServerLevel level, BlockPos pos) {
        return nearby(level, pos, FurnitureCatalog.of("fire_alarm", "").getBlock(), LINK, true);
    }

    static void syncConsoles(ServerLevel level, BlockPos alarm) {
        for (var console : nearby(level, alarm, FurnitureCatalog.of("fire_dispatch", "").getBlock(), LINK, false)) {
            set(level, console, !calls(level, console).isEmpty());
        }
    }

    static void refresh(ServerLevel level, BlockPos pos) {
        set(level, pos, !calls(level, pos).isEmpty());
    }

    private static void dispatch(ServerLevel level, BlockPos pos, Player player) {
        var active = calls(level, pos);
        if (player.isShiftKeyDown()) {
            int count = 0;
            // Each display is refreshed once, even if several of its alarms were reset together.
            var changed = new HashSet<BlockPos>();
            changed.add(pos);
            var display = FurnitureCatalog.of("fire_dispatch", "").getBlock();
            for (var alarm : active) {
                if (!allowed(player, alarm)) continue;
                set(level, alarm, false);
                changed.addAll(nearby(level, alarm, display, LINK, true));
                count++;
            }
            for (var console : changed) refresh(level, console);
            LCSounds.STATION_RESET.play(level, pos, .38F);
            message(player, "reset", count, active.size() - count);
            return;
        }
        set(level, pos, !active.isEmpty());
        LCSounds.STATION_POLL.play(level, pos, .4F);
        var fires = fires(level, pos, LINK);
        if (fires.isEmpty()) {
            message(player, "clear", active.size());
        } else {
            var p = fires.getFirst();
            message(player, "report", active.size(), fires.size(), p.getX(), p.getY(), p.getZ());
        }
    }

    private static List<BlockPos> fires(ServerLevel level, BlockPos pos, int range) {
        var targets = nearby(level, pos, range, state -> state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE));
        targets.sort(Comparator.comparingDouble(p -> p.distSqr(pos)));
        return targets;
    }

    public static void hydrant(ServerLevel level, BlockPos pos, Player player) {
        int reels = nearby(level, pos, FurnitureCatalog.of("fire_hose", "").getBlock(), SUPPLY, false).size();
        message(player, "hydrant", reels);
        LCSounds.HYDRANT_TEST.play(level, pos, .43F);
    }

    private static boolean clearLine(ServerLevel level, Vec3 from, BlockPos to) {
        var start = BlockPos.containing(from);
        if (!level.isLoaded(start) || !level.isLoaded(new BlockPos(start.getX(), start.getY(), to.getZ()))
                || !level.isLoaded(new BlockPos(to.getX(), start.getY(), start.getZ()))) return false;
        return level.clip(new ClipContext(from, Vec3.atCenterOf(to), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    private static void spray(ServerLevel level, Vec3 from, Vec3 to, boolean hose) {
        int steps = Math.max(2, (int) Math.ceil(from.distanceTo(to) * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(to, (double) i / steps);
            level.sendParticles(hose ? ParticleTypes.SPLASH : ParticleTypes.CLOUD,
                    point.x, point.y, point.z, hose ? 4 : 2, .055, .055, .055, .015);
        }
    }

    private static void suppress(ServerLevel level, BlockPos pos, BlockState state, Player player, boolean hose) {
        if (hose && nearby(level, pos, LCBlocks.FIRE_HYDRANT.get(), SUPPLY, false).isEmpty()) {
            LCSounds.HOSE_DRY.play(level, pos, .43F);
            message(player, "dry");
            return;
        }
        Direction facing = state.getValue(FurnitureBlock.FACING);
        Vec3 nozzle = Vec3.atCenterOf(pos).add(facing.getStepX() * .32, hose ? .0 : .21, facing.getStepZ() * .32);
        boolean burning = player.isOnFire();
        if (burning) {
            player.clearFire();
            spray(level, nozzle, player.position().add(0, .85, 0), hose);
        }
        int count = 0;
        for (var p : fires(level, pos, hose ? 8 : 4)) {
            // Leave all sources and surrounding blocks intact. Only suppress vanilla flame blocks.
            var current = level.getBlockState(p);
            if (!(current.is(Blocks.FIRE) || current.is(Blocks.SOUL_FIRE))) continue;
            if (!clearLine(level, nozzle, p) || !allowed(player, p)) continue;
            if (level.removeBlock(p, false)) {
                spray(level, nozzle, Vec3.atCenterOf(p), hose);
                if (++count == (hose ? 5 : 1)) break;
            }
        }
        if (!burning && count == 0) {
            message(player, "none");
            return;
        }
        (hose ? LCSounds.HOSE_STREAM : LCSounds.POWDER_BURST).play(level, pos, .54F);
        message(player, burning && count == 0 ? "safe" : "out", count);
        cooldown(level, pos, hose ? 24 : 50);
    }
}

