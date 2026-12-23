package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.job.JobService;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A job action from the Job Center or work screen. The server checks every request (the Job Center is still in
 * reach, the player holds the job, a desk task is open…).
 *
 * @param job    the job concerned (ignored by actions that work on the current shift)
 * @param arg    workplace index for {@link Action#APPLY}, choice index for {@link Action#ANSWER}
 * @param amount money amount in cents for {@link Action#SUBMIT_AMOUNT}
 */
public record JobActionPayload(Action action, ResourceLocation job, int arg, long amount) implements CustomPacketPayload {
    public static final Type<JobActionPayload> TYPE = new Type<>(LivingCities.id("job_action"));

    public enum Action {
        APPLY,
        CLOCK_IN,
        CLOCK_OUT,
        QUIT,
        ANSWER,
        SUBMIT_AMOUNT,
        WAYPOINT;

        public static final StreamCodec<ByteBuf, Action> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
    }

    public static final StreamCodec<ByteBuf, JobActionPayload> STREAM_CODEC = StreamCodec.composite(
            Action.STREAM_CODEC, JobActionPayload::action,
            ResourceLocation.STREAM_CODEC, JobActionPayload::job,
            ByteBufCodecs.VAR_INT, JobActionPayload::arg,
            ByteBufCodecs.VAR_LONG, JobActionPayload::amount,
            JobActionPayload::new);

    public static JobActionPayload of(Action action, ResourceLocation job) {
        return new JobActionPayload(action, job, 0, 0L);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JobActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            JobService.handleAction(player, payload);
        }
    }
}
