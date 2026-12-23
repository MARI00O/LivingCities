package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Opens (or refreshes) the Job Center screen with the vacancies prepared for the receiving player. Job names,
 * wages and shifts come from the synchronized job registry; this payload adds what depends on the player and the
 * place: workplaces with coworkers and the checked requirements.
 */
public record JobCenterPayload(Component title, List<Listing> listings) implements CustomPacketPayload {
    public static final Type<JobCenterPayload> TYPE = new Type<>(LivingCities.id("job_center"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;

    /** A workplace the job can be taken at; {@code distance} in blocks from the board. */
    public record Spot(Component label, int distance, List<String> coworkers) {
        static final StreamCodec<RegistryFriendlyByteBuf, Spot> STREAM_CODEC = StreamCodec.composite(
                TEXT, Spot::label,
                ByteBufCodecs.VAR_INT, Spot::distance,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16)), Spot::coworkers,
                Spot::new);
    }

    public record Requirement(Component text, boolean met) {
        static final StreamCodec<RegistryFriendlyByteBuf, Requirement> STREAM_CODEC = StreamCodec.composite(
                TEXT, Requirement::text,
                ByteBufCodecs.BOOL, Requirement::met,
                Requirement::new);
    }

    /**
     * @param blocker why the player cannot apply right now (empty if they can)
     * @param hired   the player already holds this job
     */
    public record Listing(ResourceLocation job, List<Spot> spots, List<Requirement> requirements, Component blocker,
                          boolean hired) {
        static final StreamCodec<RegistryFriendlyByteBuf, Listing> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Listing::job,
                Spot.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Listing::spots,
                Requirement.STREAM_CODEC.apply(ByteBufCodecs.list(8)), Listing::requirements,
                TEXT, Listing::blocker,
                ByteBufCodecs.BOOL, Listing::hired,
                Listing::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, JobCenterPayload> STREAM_CODEC = StreamCodec.composite(
            TEXT, JobCenterPayload::title,
            Listing.STREAM_CODEC.apply(ByteBufCodecs.list(64)), JobCenterPayload::listings,
            JobCenterPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JobCenterPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleJobCenter(payload);
    }
}
