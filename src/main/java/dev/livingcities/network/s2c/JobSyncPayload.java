package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.job.TaskType;
import dev.livingcities.network.ClientPacketBridge;
import dev.livingcities.util.LCStreamCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;

/**
 * The player's jobs and the current shift, for the work screen and the job HUD. Sent when anything changes and
 * every second while on shift.
 *
 * @param strikesToFire the server's dismissal threshold, shown as "strikes 1/3"
 */
public record JobSyncPayload(List<JobView> jobs, Optional<ShiftView> shift, int strikesToFire) implements CustomPacketPayload {
    public static final Type<JobSyncPayload> TYPE = new Type<>(LivingCities.id("job_sync"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> TEXTS = TEXT.apply(ByteBufCodecs.list(16));

    /** A held job. */
    public record JobView(ResourceLocation job, Component workplace, BlockPos anchor, int level, int xp, int shifts,
                          int strikes, boolean workedToday, boolean absentToday, long earned) {
        static final StreamCodec<RegistryFriendlyByteBuf, JobView> STREAM_CODEC = StreamCodec.of(
                (buf, v) -> {
                    ResourceLocation.STREAM_CODEC.encode(buf, v.job);
                    TEXT.encode(buf, v.workplace);
                    BlockPos.STREAM_CODEC.encode(buf, v.anchor);
                    buf.writeVarInt(v.level);
                    buf.writeVarInt(v.xp);
                    buf.writeVarInt(v.shifts);
                    buf.writeVarInt(v.strikes);
                    buf.writeBoolean(v.workedToday);
                    buf.writeBoolean(v.absentToday);
                    buf.writeVarLong(v.earned);
                },
                buf -> new JobView(ResourceLocation.STREAM_CODEC.decode(buf), TEXT.decode(buf), BlockPos.STREAM_CODEC.decode(buf),
                        buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                        buf.readBoolean(), buf.readVarLong()));
    }

    /**
     * A desk task waiting in the work screen.
     *
     * @param lines    details (receipt, cash bundle, recipe…)
     * @param choices  answer buttons; empty for amount input
     * @param progress ingredients already added (cooking)
     */
    public record DeskView(TaskType type, Component prompt, List<Component> lines, List<Component> choices, int progress) {
        static final StreamCodec<RegistryFriendlyByteBuf, DeskView> STREAM_CODEC = StreamCodec.composite(
                LCStreamCodecs.ofEnum(TaskType.values()), DeskView::type,
                TEXT, DeskView::prompt,
                TEXTS, DeskView::lines,
                TEXTS, DeskView::choices,
                ByteBufCodecs.VAR_INT, DeskView::progress,
                DeskView::new);
    }

    /**
     * The shift the player is clocked in for.
     *
     * @param workedTicks time worked inside the workplace so far
     * @param earned      task payments earned so far (the hourly wage is added when the shift ends)
     * @param status      progress line of the task ("Parcels delivered: 2/5")
     * @param target      next place to go, if the task has one
     * @param atWork      whether the player is inside the workplace
     */
    public record ShiftView(ResourceLocation job, long workedTicks, long earned, Component status, Optional<BlockPos> target,
                            boolean atWork, Optional<DeskView> desk, List<String> coworkers) {
        static final StreamCodec<RegistryFriendlyByteBuf, ShiftView> STREAM_CODEC = StreamCodec.of(
                (buf, v) -> {
                    ResourceLocation.STREAM_CODEC.encode(buf, v.job);
                    buf.writeVarLong(v.workedTicks);
                    buf.writeVarLong(v.earned);
                    TEXT.encode(buf, v.status);
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, v.target);
                    buf.writeBoolean(v.atWork);
                    ByteBufCodecs.optional(DeskView.STREAM_CODEC).encode(buf, v.desk);
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)).encode(buf, v.coworkers);
                },
                buf -> new ShiftView(ResourceLocation.STREAM_CODEC.decode(buf), buf.readVarLong(), buf.readVarLong(),
                        TEXT.decode(buf), ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf), buf.readBoolean(),
                        ByteBufCodecs.optional(DeskView.STREAM_CODEC).decode(buf),
                        ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)).decode(buf)));
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, JobSyncPayload> STREAM_CODEC = StreamCodec.composite(
            JobView.STREAM_CODEC.apply(ByteBufCodecs.list(8)), JobSyncPayload::jobs,
            ByteBufCodecs.optional(ShiftView.STREAM_CODEC), JobSyncPayload::shift,
            ByteBufCodecs.VAR_INT, JobSyncPayload::strikesToFire,
            JobSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JobSyncPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleJobSync(payload);
    }
}
