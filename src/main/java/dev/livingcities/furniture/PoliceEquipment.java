package dev.livingcities.furniture;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.economy.Money;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.HashSet;
import java.util.UUID;

/** A terminal polls local cameras on demand. No persistent tracking or per-tick world scans. */
final class PoliceEquipment {
    private PoliceEquipment() {}

    static void dispatch(ServerPlayer player) {
        long fine = CrimeService.fine(player.server, player.getUUID());
        player.displayClientMessage(fine > 0
                ? Component.translatable("message.livingcities.radio_fine", Money.text(fine, player))
                : Component.translatable("message.livingcities.radio_clear"), true);
    }

    static void check(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (player.isShiftKeyDown()) {
            if (state.getValue(FurnitureBlock.LIT)) {
                level.setBlock(pos, state.setValue(FurnitureBlock.LIT, false), Block.UPDATE_ALL);
                LCSounds.TERMINAL_SLEEP.play(level, pos, 0.42F);
            }
            return;
        }
        if (!state.getValue(FurnitureBlock.LIT)) {
            level.setBlock(pos, state.setValue(FurnitureBlock.LIT, true), Block.UPDATE_ALL);
            LCSounds.TERMINAL_BOOT.play(level, pos, 0.42F);
        }
        var status = survey(level, pos);
        player.displayClientMessage(Component.translatable("message.livingcities.police_terminal",
                status.cameras(), status.citizens()), true);
    }

    record Status(int cameras, int citizens) {}

    static Status survey(ServerLevel level, BlockPos terminal) {
        var camera = FurnitureCatalog.of("police_camera", "").getBlock();
        var seen = new HashSet<UUID>();
        int cameras = 0;
        for (var pos : BlockPos.withinManhattan(terminal, 6, 2, 6)) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(camera) || !state.getValue(FurnitureBlock.LIT)) {
                continue;
            }
            Direction facing = state.getValue(FurnitureBlock.FACING);
            Vec3 lens = Vec3.atBottomCenterOf(pos).add(0, 0.68, 0);
            for (var npc : level.getEntitiesOfClass(CitizenEntity.class, new AABB(pos).inflate(8))) {
                if (npc.isAlive() && !npc.isInvisible() && !seen.contains(npc.getUUID())
                        && visible(level, lens, facing, npc.getEyePosition())) {
                    seen.add(npc.getUUID());
                }
            }
            if (++cameras == 4) {
                break;
            }
        }
        return new Status(cameras, seen.size());
    }

    static boolean visible(ServerLevel level, Vec3 lens, Direction facing, Vec3 target) {
        Vec3 delta = target.subtract(lens);
        double forward = delta.x * facing.getStepX() + delta.z * facing.getStepZ();
        if (forward <= 0 || delta.lengthSqr() > 64 || 2 * forward * forward < delta.horizontalDistanceSqr()
                || Math.abs(delta.y) > forward + 1) {
            return false;
        }
        // An eight-block ray can cross at most one chunk boundary on each horizontal axis.
        var start = BlockPos.containing(lens);
        var end = BlockPos.containing(target);
        if (!level.isLoaded(start) || !level.isLoaded(end)
                || !level.isLoaded(new BlockPos(start.getX(), start.getY(), end.getZ()))
                || !level.isLoaded(new BlockPos(end.getX(), start.getY(), start.getZ()))) {
            return false;
        }
        return level.clip(new ClipContext(lens, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }
}
