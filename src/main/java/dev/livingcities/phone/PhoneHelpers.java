package dev.livingcities.phone;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.ai.CitizenVisit;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityPedestrians;
import dev.livingcities.registry.LCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * People the phone calls to the player (Stage 11): a police officer, a paramedic or a courier with an online order.
 * They appear as passers-by a short walk away, come to the player and do their job on arrival; if they cannot get
 * through in time they step up next to the player. They walk off and disappear like any passer-by afterwards.
 */
public final class PhoneHelpers {
    public enum Kind {
        OFFICER,
        PARAMEDIC,
        COURIER
    }

    /** What happens when the helper reaches the player ({@code helper} is {@code null} if they could not appear). */
    @FunctionalInterface
    public interface Arrival {
        void arrived(ServerPlayer player, @Nullable CitizenEntity helper);
    }

    private static final int TIMEOUT_TICKS = 600;
    private static final double ARRIVE_DISTANCE = 3.0D;
    private static final int LEAVE_AFTER = 100;

    private static final class Helper {
        final UUID player;
        final CitizenId citizen;
        final Kind kind;
        final long deadline;
        final Arrival arrival;
        boolean done;

        Helper(UUID player, CitizenId citizen, Kind kind, long deadline, Arrival arrival) {
            this.player = player;
            this.citizen = citizen;
            this.kind = kind;
            this.deadline = deadline;
            this.arrival = arrival;
        }
    }

    private static final List<Helper> HELPERS = new ArrayList<>();

    private PhoneHelpers() {
    }

    /** Whether a helper of this kind is on the way to the player. */
    public static boolean coming(UUID player, Kind kind) {
        for (Helper helper : HELPERS) {
            if (helper.player.equals(player) && helper.kind == kind && !helper.done) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sends a helper to the player. If nobody can appear (no room around the player), {@code arrival} runs right away
     * with a {@code null} helper.
     */
    public static void send(ServerPlayer player, Kind kind, Arrival arrival) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        CitizenEntity entity = spawn(server, level, player, kind);
        if (entity == null || entity.record() == null) {
            arrival.arrived(player, null);
            return;
        }
        entity.setVisit(new CitizenVisit(player.blockPosition()).setReach(2.0D).setLookAt(player.getUUID())
                .setStayUntil(CitizenVisit.FOREVER));
        HELPERS.add(new Helper(player.getUUID(), entity.record().id(), kind, level.getGameTime() + TIMEOUT_TICKS, arrival));
    }

    @Nullable
    private static CitizenEntity spawn(MinecraftServer server, ServerLevel level, ServerPlayer player, Kind kind) {
        RandomSource random = level.getRandom();
        BlockPos from = player.blockPosition();
        BlockPos spot = null;
        for (int attempt = 0; attempt < 16 && spot == null; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            int distance = 12 + random.nextInt(7);
            spot = CitizenPlaces.groundNear(level, from.getX() + Mth.floor(Math.cos(angle) * distance),
                    from.getZ() + Mth.floor(Math.sin(angle) * distance), from.getY());
            if (spot != null && Math.abs(spot.getY() - from.getY()) > 8) {
                spot = null;
            }
        }
        if (spot == null) {
            spot = CitizenPlaces.standableNear(level, from, 4);
        }
        if (spot == null) {
            return null;
        }
        CitizenEntity entity = LCEntities.CITIZEN.get().create(level);
        if (entity == null) {
            return null;
        }
        CitizenRecord record = CitizenFactory.createPasserby(server, random, AgeGroup.ADULT, GlobalPos.of(level.dimension(), spot));
        if (kind == Kind.OFFICER) {
            record.setUniform(CitizenAppearance.UNIFORM_POLICE);
        }
        CitizenManager.register(server, record);
        entity.assignRecord(record.id());
        entity.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        if (!level.addFreshEntity(entity) || entity.isRemoved()) {
            CitizenManager.remove(server, record.id());
            return null;
        }
        CityPedestrians.adopt(server, record.id());
        entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (kind) {
            case OFFICER -> Items.PAPER;
            case PARAMEDIC -> Items.GOLDEN_APPLE;
            case COURIER -> Items.BARREL;
        }));
        return entity;
    }

    public static void tick(MinecraftServer server, long now) {
        if (HELPERS.isEmpty() || now % 10L != 0L) {
            return;
        }
        Iterator<Helper> iterator = HELPERS.iterator();
        List<Runnable> arrivals = new ArrayList<>();
        while (iterator.hasNext()) {
            Helper helper = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(helper.player);
            CitizenEntity entity = CitizenManager.entity(server, helper.citizen).orElse(null);
            if (player == null) {
                release(entity);
                iterator.remove();
                continue;
            }
            if (entity == null || !entity.isAlive() || entity.level() != player.level()) {
                iterator.remove();
                arrivals.add(() -> helper.arrival.arrived(player, null));
                continue;
            }
            boolean close = entity.distanceToSqr(player) <= ARRIVE_DISTANCE * ARRIVE_DISTANCE;
            if (!close && now >= helper.deadline) {
                // Could not get through: step up next to the player.
                BlockPos stand = CitizenPlaces.standableNear(player.serverLevel(), player.blockPosition(), 2);
                if (stand != null) {
                    entity.teleportTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
                }
                close = true;
            }
            if (close) {
                iterator.remove();
                entity.getLookControl().setLookAt(player);
                entity.setVisit(new CitizenVisit(entity.blockPosition()).setLookAt(player.getUUID()).setStayUntil(now + LEAVE_AFTER));
                arrivals.add(() -> helper.arrival.arrived(player, entity));
            } else {
                CitizenVisit visit = entity.visit();
                if (visit != null && visit.target().distSqr(player.blockPosition()) > 9.0D) {
                    visit.setTarget(player.blockPosition());
                }
            }
        }
        arrivals.forEach(Runnable::run);
    }

    private static void release(@Nullable CitizenEntity entity) {
        if (entity != null) {
            entity.setVisit(null);
        }
    }

    /** Test helper: forgets the player's helpers and removes them from the world. */
    static void cancelForTest(MinecraftServer server, UUID player) {
        Iterator<Helper> iterator = HELPERS.iterator();
        while (iterator.hasNext()) {
            Helper helper = iterator.next();
            if (helper.player.equals(player)) {
                iterator.remove();
                CitizenManager.entity(server, helper.citizen).ifPresent(CitizenEntity::discard);
                CitizenManager.remove(server, helper.citizen);
            }
        }
    }

    public static void onServerStopped() {
        HELPERS.clear();
    }
}
